package com.moments.app.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.webkit.MimeTypeMap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Local privacy vault for Private Albums.
 * - Uses PBKDF2-HMAC-SHA256 (from a 4–6 digit PIN) to wrap a random 256-bit master vault key.
 * - Encrypts imported photos/videos with streaming AES-256-GCM into filesDir/private_vault/
 *   so originals can be safely deleted or re-hidden in Google Photos / Gallery.
 * - Decrypts on-demand into cacheDir/private_playback/ while unlocked, and wipes the cache
 *   plus in-memory key immediately on lock.
 */
object PrivateVaultManager {
    private const val PREFS_NAME = "moments_vault"
    private const val KEY_SALT = "vault_salt"
    private const val KEY_IV = "vault_iv"
    private const val KEY_WRAPPED_MASTER = "vault_wrapped_key"

    private const val VAULT_SCHEME = "vault://"
    private const val VAULT_DIR_NAME = "private_vault"
    private const val REGULAR_MEDIA_DIR_NAME = "regular_media"
    private const val PLAYBACK_CACHE_DIR_NAME = "private_playback"

    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val IV_BYTES = 12
    private const val SALT_BYTES = 16

    @Volatile
    private var unlockedMasterKey: ByteArray? = null
    private val fileLock = Any()

    private fun setMasterKey(newKey: ByteArray) {
        synchronized(fileLock) {
            unlockedMasterKey?.fill(0)
            unlockedMasterKey = newKey
        }
    }

    private fun copyMasterKey(): ByteArray? = synchronized(fileLock) {
        unlockedMasterKey?.copyOf()
    }

    /** Zeroes and drops the in-memory master key immediately without touching disk. */
    fun clearMasterKeyInMemory() {
        synchronized(fileLock) {
            unlockedMasterKey?.fill(0)
            unlockedMasterKey = null
        }
    }

    /** Deletes decrypted playback cache and clears Coil memory cache (call off the main thread). */
    fun wipePlaybackCache(context: Context) {
        synchronized(fileLock) {
            getPlaybackCacheDir(context).deleteRecursively()
        }
        try {
            context.imageLoader.memoryCache?.clear()
        } catch (_: Exception) {
            // Safe ignore if ImageLoader isn't initialized yet
        }
    }

    fun isVaultUri(uri: String?): Boolean = uri?.startsWith(VAULT_SCHEME) == true

    fun isPinConfigured(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.contains(KEY_SALT) && prefs.contains(KEY_IV) && prefs.contains(KEY_WRAPPED_MASTER)
    }

    fun isUnlocked(): Boolean = synchronized(fileLock) { unlockedMasterKey != null }

    /** Sets up a brand-new 4–6 digit PIN and unlocks the vault immediately. */
    fun setupPin(context: Context, pin: String): Boolean {
        if (!isValidPin(pin)) return false
        val rng = SecureRandom()
        val master = ByteArray(32).also { rng.nextBytes(it) }
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }

        val pinKey = derivePinKey(pin, salt)
        val wrapped = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(pinKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(master)
        } finally {
            pinKey.fill(0)
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .putString(KEY_WRAPPED_MASTER, Base64.encodeToString(wrapped, Base64.NO_WRAP))
            .apply()

        setMasterKey(master)
        ensureVaultDir(context)
        return true
    }

    /** Attempts to unlock the vault using [pin]. Returns true on success. */
    fun unlock(context: Context, pin: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saltB64 = prefs.getString(KEY_SALT, null) ?: return false
        val ivB64 = prefs.getString(KEY_IV, null) ?: return false
        val wrappedB64 = prefs.getString(KEY_WRAPPED_MASTER, null) ?: return false

        val salt: ByteArray
        val iv: ByteArray
        val wrapped: ByteArray
        try {
            salt = Base64.decode(saltB64, Base64.NO_WRAP)
            iv = Base64.decode(ivB64, Base64.NO_WRAP)
            wrapped = Base64.decode(wrappedB64, Base64.NO_WRAP)
        } catch (_: IllegalArgumentException) {
            return false
        }
        val pinKey = derivePinKey(pin, salt)

        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(pinKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            val master = cipher.doFinal(wrapped)
            setMasterKey(master)
            ensureVaultDir(context)
            true
        } catch (_: Exception) {
            false
        } finally {
            pinKey.fill(0)
        }
    }

    /** Re-wraps the existing master key under [newPin] without re-encrypting media files. */
    fun changePin(context: Context, oldPin: String, newPin: String): Boolean {
        if (!isValidPin(newPin)) return false
        if (!unlock(context, oldPin)) return false
        val master = copyMasterKey() ?: return false

        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
        val pinKey = derivePinKey(newPin, salt)

        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(pinKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            val wrapped = cipher.doFinal(master)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_WRAPPED_MASTER, Base64.encodeToString(wrapped, Base64.NO_WRAP))
                .apply()
            true
        } catch (_: Exception) {
            false
        } finally {
            pinKey.fill(0)
            master.fill(0)
        }
    }

    /** Locks the vault, clears in-memory key, deletes temp decrypted cache, and clears Coil memory cache. */
    fun lock(context: Context) {
        clearMasterKeyInMemory()
        wipePlaybackCache(context)
    }

    /** Permanently wipes all encrypted vault files, temp cache, and stored PIN metadata. */
    fun resetVault(context: Context) {
        synchronized(fileLock) {
            unlockedMasterKey?.fill(0)
            unlockedMasterKey = null
            getVaultDir(context).deleteRecursively()
            getPlaybackCacheDir(context).deleteRecursively()
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        try {
            context.imageLoader.memoryCache?.clear()
        } catch (_: Exception) {
        }
    }

    /** Copies and AES-256-GCM encrypts [sourceUri] into filesDir/private_vault/. Returns a `vault://` URI. */
    fun encryptIntoVault(context: Context, sourceUri: Uri, isVideo: Boolean): String? {
        val master = copyMasterKey() ?: return null
        val ext = resolveExtension(context, sourceUri, isVideo)
        val fileName = "${UUID.randomUUID()}.$ext.mvault"
        val outFile = File(ensureVaultDir(context), fileName)
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }

        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(master, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(outFile).use { rawOut ->
                    rawOut.write(iv)
                    CipherOutputStream(rawOut, cipher).use { cipherOut ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            cipherOut.write(buffer, 0, read)
                        }
                        cipherOut.flush()
                    }
                }
            } ?: return null

            "$VAULT_SCHEME$fileName"
        } catch (_: Exception) {
            outFile.delete()
            null
        } finally {
            master.fill(0)
        }
    }

    /**
     * Decrypts a `vault://` file to cacheDir/private_playback/ for Coil/ExoPlayer playback.
     * Returns a `file://` URI string or null if locked/corrupt.
     */
    fun decryptToCache(context: Context, vaultUri: String): String? {
        if (!isVaultUri(vaultUri)) return vaultUri
        val master = copyMasterKey() ?: return null
        return try {
            val encryptedName = vaultUri.removePrefix(VAULT_SCHEME)
            val srcFile = File(getVaultDir(context), encryptedName)
            if (!srcFile.exists()) return null

            val plainName = encryptedName.removeSuffix(".mvault")
            val cacheDir = getPlaybackCacheDir(context).apply { mkdirs() }
            val dstFile = File(cacheDir, plainName)

            synchronized(fileLock) {
                if (dstFile.exists() && dstFile.length() > 0L) {
                    return Uri.fromFile(dstFile).toString()
                }
                val tmpFile = File(cacheDir, "$plainName.tmp")
                try {
                    val ok = decryptFileTo(master, srcFile, tmpFile)
                    if (!ok || !tmpFile.renameTo(dstFile)) {
                        tmpFile.delete()
                        null
                    } else {
                        Uri.fromFile(dstFile).toString()
                    }
                } catch (_: Exception) {
                    tmpFile.delete()
                    null
                }
            }
        } finally {
            master.fill(0)
        }
    }

    /** Returns an already-decrypted cached `file://` URI without doing disk crypto I/O. */
    fun peekDecryptedPath(context: Context, vaultUri: String): String? {
        if (!isVaultUri(vaultUri)) return vaultUri
        if (!isUnlocked()) return null
        val plainName = vaultUri.removePrefix(VAULT_SCHEME).removeSuffix(".mvault")
        val dstFile = File(getPlaybackCacheDir(context), plainName)
        return if (dstFile.exists() && dstFile.length() > 0L) {
            Uri.fromFile(dstFile).toString()
        } else {
            null
        }
    }

    /** Decrypts a `vault://` file permanently into filesDir/regular_media/ when moving an album back to Regular. */
    fun exportToRegularStorage(context: Context, vaultUri: String): String? {
        if (!isVaultUri(vaultUri)) return vaultUri
        val master = copyMasterKey() ?: return null
        return try {
            val encryptedName = vaultUri.removePrefix(VAULT_SCHEME)
            val srcFile = File(getVaultDir(context), encryptedName)
            if (!srcFile.exists()) return null

            val plainName = encryptedName.removeSuffix(".mvault")
            val regularDir = File(context.filesDir, REGULAR_MEDIA_DIR_NAME).apply { mkdirs() }
            val dstFile = File(regularDir, plainName)
            val ok = decryptFileTo(master, srcFile, dstFile)
            if (ok) {
                srcFile.delete()
                File(getPlaybackCacheDir(context), plainName).delete()
                Uri.fromFile(dstFile).toString()
            } else {
                dstFile.delete()
                null
            }
        } finally {
            master.fill(0)
        }
    }

    /** Deletes underlying local files when a moment or album is removed. */
    fun deleteStoredMedia(context: Context, uri: String?) {
        if (uri == null) return
        if (isVaultUri(uri)) {
            val encryptedName = uri.removePrefix(VAULT_SCHEME)
            File(getVaultDir(context), encryptedName).delete()
            File(getPlaybackCacheDir(context), encryptedName.removeSuffix(".mvault")).delete()
        } else if (uri.startsWith("file://")) {
            val path = Uri.parse(uri).path ?: return
            val file = File(path)
            val regularDir = File(context.filesDir, REGULAR_MEDIA_DIR_NAME)
            val regularPrefix = regularDir.canonicalPath + File.separator
            if (file.canonicalPath.startsWith(regularPrefix)) {
                file.delete()
            }
        }
    }

    private fun decryptFileTo(master: ByteArray, srcFile: File, dstFile: File): Boolean {
        return try {
            FileInputStream(srcFile).use { rawIn ->
                val iv = ByteArray(IV_BYTES)
                var totalRead = 0
                while (totalRead < IV_BYTES) {
                    val r = rawIn.read(iv, totalRead, IV_BYTES - totalRead)
                    if (r <= 0) return false
                    totalRead += r
                }
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(master, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))

                CipherInputStream(rawIn, cipher).use { cipherIn ->
                    FileOutputStream(dstFile).use { out ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = cipherIn.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                        }
                        out.flush()
                    }
                }
            }
            true
        } catch (_: Exception) {
            dstFile.delete()
            false
        }
    }

    private fun derivePinKey(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun isValidPin(pin: String): Boolean = pin.length in 4..6 && pin.all { it.isDigit() }

    private fun resolveExtension(context: Context, uri: Uri, isVideo: Boolean): String {
        val mime = try {
            context.contentResolver.getType(uri)
        } catch (_: Exception) {
            null
        }
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        if (!fromMime.isNullOrBlank()) return fromMime.lowercase()
        val pathExt = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase()
        if (!pathExt.isNullOrBlank() && pathExt.length <= 5 && pathExt.all { it.isLetterOrDigit() }) {
            return pathExt
        }
        return if (isVideo) "mp4" else "jpg"
    }

    private fun getVaultDir(context: Context): File = File(context.filesDir, VAULT_DIR_NAME)

    private fun ensureVaultDir(context: Context): File {
        val dir = getVaultDir(context)
        if (!dir.exists()) dir.mkdirs()
        val noMedia = File(dir, ".nomedia")
        if (!noMedia.exists()) {
            try {
                noMedia.createNewFile()
            } catch (_: Exception) {
            }
        }
        return dir
    }

    private fun getPlaybackCacheDir(context: Context): File = File(context.cacheDir, PLAYBACK_CACHE_DIR_NAME)
}

/**
 * Resolves a media URI for display:
 * - Regular `content://` / `file://` URIs return synchronously on the first frame.
 * - Private `vault://` URIs decrypt asynchronously on Dispatchers.IO to the playback cache.
 */
@Composable
fun rememberResolvedMedia(uri: String?): String? {
    if (uri == null || !PrivateVaultManager.isVaultUri(uri)) return uri
    val context = LocalContext.current
    val initial = remember(uri) { PrivateVaultManager.peekDecryptedPath(context, uri) }
    var resolved by remember(uri) { mutableStateOf(initial) }
    LaunchedEffect(uri) {
        if (resolved == null) {
            resolved = withContext(Dispatchers.IO) {
                PrivateVaultManager.decryptToCache(context, uri)
            }
        }
    }
    return resolved
}
