package com.moments.app.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import coil.size.Precision
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import com.moments.app.data.AlbumEntity
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.DriveMember
import com.moments.app.data.DriveSyncManager
import com.moments.app.data.MomentEntity
import com.moments.app.ui.components.AboutScreen
import com.moments.app.ui.components.AddMomentDialog
import com.moments.app.ui.components.AlbumsScreen
import com.moments.app.ui.components.CreeperVineSegment
import com.moments.app.ui.components.EditAlbumDialog
import com.moments.app.ui.components.EditBoxDialog
import com.moments.app.ui.components.EnableLiveShareDialog
import com.moments.app.ui.components.ExportAlbumDialog
import com.moments.app.ui.components.ForgotPinDialog
import com.moments.app.ui.components.GardenAtmosphereOverlay
import com.moments.app.ui.components.ImportAlbumDialog
import com.moments.app.ui.components.JoinSharedAlbumDialog
import com.moments.app.ui.components.LightboxOverlay
import com.moments.app.ui.components.MomentVideoPlayer
import com.moments.app.ui.components.NewAlbumDialog
import com.moments.app.ui.components.PinDialogMode
import com.moments.app.ui.components.PinPadDialog
import com.moments.app.ui.components.SettingsDialog
import com.moments.app.ui.components.SharedMembersDialog
import com.moments.app.ui.components.VineSeedAnchor
import com.moments.app.data.rememberResolvedMedia
import com.moments.app.ui.components.bounceClick
import com.moments.app.ui.components.formatDuration
import com.moments.app.ui.components.limitTitle
import com.moments.app.ui.theme.CaveatHand
import com.moments.app.ui.theme.MomentsPalette
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.abs

private const val CROPPED_ASPECT_RATIO = 1.48f

private sealed interface ActiveBoxEdit {
    data class Location(val album: AlbumEntity) : ActiveBoxEdit
    data class Season(val album: AlbumEntity) : ActiveBoxEdit
    data class Subtitle(val album: AlbumEntity) : ActiveBoxEdit
    data class MomentTitle(val moment: MomentEntity) : ActiveBoxEdit
}

private fun computeSegmentProgress(
    listState: LazyListState,
    momentIndex: Int,
    momentCount: Int
): Float {
    if (momentCount <= 0) return 0f
    val layoutInfo = listState.layoutInfo
    val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1)
    val scrubberY = layoutInfo.viewportStartOffset + viewportHeight * 0.42f

    val targetListIdx = momentIndex + 1
    val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetListIdx }
    if (itemInfo != null) {
        val itemTop = itemInfo.offset.toFloat()
        val itemHeight = itemInfo.size.toFloat().coerceAtLeast(1f)
        return ((scrubberY - itemTop) / itemHeight).coerceIn(0f, 1f)
    }

    val minVis = layoutInfo.visibleItemsInfo.minOfOrNull { it.index } ?: 0
    return if (targetListIdx < minVis) 1f else 0f
}

private fun computeClosestMomentIndex(
    listState: LazyListState,
    momentCount: Int
): Int {
    if (momentCount <= 0) return -1
    val layoutInfo = listState.layoutInfo
    val visibleMoments = layoutInfo.visibleItemsInfo.filter { it.index in 1..momentCount }
    if (visibleMoments.isEmpty()) return 0

    if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 32) {
        return 0
    }
    if (!listState.canScrollForward) {
        return momentCount - 1
    }

    val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1)
    val scrubberY = layoutInfo.viewportStartOffset + viewportHeight * 0.42f
    val closest = visibleMoments.minByOrNull { item ->
        abs((item.offset + item.size * 0.5f) - scrubberY)
    }
    return ((closest?.index ?: 1) - 1).coerceIn(0, momentCount - 1)
}

@Composable
fun MomentsScreen(
    uiState: MomentsUiState,
    pendingImportUri: Uri? = null,
    onConsumePendingImport: () -> Unit = {},
    pendingJoinFolderId: String? = null,
    onConsumePendingJoin: () -> Unit = {},
    onSelectAlbum: (String) -> Unit,
    onToggleNightGarden: () -> Unit,
    onToggleShowHiddenBoxes: () -> Unit,
    onToggleReverseVineOrder: () -> Unit,
    onToggleHideSystemNavBar: () -> Unit,
    onToggleHideAllMomentTitles: () -> Unit,
    onToggleDisableNavPill: () -> Unit,
    onToggleDisableAtmosphere: () -> Unit,
    onTogglePreviewVideosMuted: () -> Unit,
    onToggleAutoPlayVideos: () -> Unit,
    onToggleAlwaysExpandMedia: () -> Unit,
    onToggleEnablePrivateAlbums: () -> Unit,
    onSetupPrivatePin: (String, (Boolean) -> Unit) -> Unit,
    onUnlockPrivateVault: (String, (Boolean) -> Unit) -> Unit,
    onChangePrivatePin: (String, String, (Boolean) -> Unit) -> Unit,
    onLockPrivateVault: () -> Unit,
    onResetPrivateVault: (() -> Unit) -> Unit,
    onToggleAlbumPrivacy: (AlbumEntity, () -> Unit) -> Unit,
    onSuppressAutoLockForPicker: () -> Unit,
    onAddMoments: (String, String, String, String, List<Uri>) -> Unit,
    onCreateAlbum: (String, String, String, List<Uri>) -> Unit,
    onUpdateMoment: (MomentEntity, String, String, String, String) -> Unit,
    onUpdateAlbum: (AlbumEntity) -> Unit,
    onDeleteAlbum: (AlbumEntity) -> Unit,
    onReorderAlbums: (List<String>) -> Unit,
    onSetAlbumCoverFromDevice: (AlbumEntity, Uri) -> Unit,
    onUpdateAlbumCoverCrop: (AlbumEntity, Float, Float, Float) -> Unit,
    onToggleMomentTitleVisibility: (MomentEntity) -> Unit,
    onDeleteMoment: (MomentEntity) -> Unit,
    onExportAlbumToShareFile: (AlbumWithMoments, (File?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onExportAlbumToUri: (AlbumWithMoments, Uri, (Boolean) -> Unit) -> Unit = { _, _, cb -> cb(false) },
    onImportAlbumFromArchive: (Uri, Boolean, (Boolean, String?) -> Unit) -> Unit = { _, _, cb -> cb(false, null) },
    onRefreshDriveAccount: () -> Unit = {},
    onSignOutDrive: () -> Unit = {},
    onEnableLiveSharing: (AlbumWithMoments, (Boolean, String?) -> Unit) -> Unit = { _, cb -> cb(false, null) },
    onSyncSharedAlbum: (AlbumWithMoments, (Boolean, String?) -> Unit) -> Unit = { _, cb -> cb(false, null) },
    onLoadDriveMembers: (String) -> Unit = {},
    onAddDriveMember: (String, String, (Boolean, String?) -> Unit) -> Unit = { _, _, cb -> cb(false, null) },
    onKickDriveMember: (String, DriveMember, (Boolean, String?) -> Unit) -> Unit = { _, _, cb -> cb(false, null) },
    onJoinSharedAlbum: (String, Boolean, (Boolean, Boolean, String?, String?) -> Unit) -> Unit = { _, _, cb -> cb(false, false, null, null) }
) {
    val context = LocalContext.current
    val activeAlbum = uiState.activeAlbum
    val listState = rememberLazyListState()
    val hazeState = remember { HazeState() }
    val scope = rememberCoroutineScope()
    val displayedMoments = remember(activeAlbum?.moments, uiState.reverseVineOrder) {
        val raw = activeAlbum?.moments ?: emptyList()
        if (uiState.reverseVineOrder) raw.reversed() else raw
    }
    val momentCount = displayedMoments.size

    // Settled uncrop index: only triggers after scroll rests (~80ms) so fast scrolling has zero relayout lag
    var settledFocusedIndex by remember(activeAlbum?.album?.id, momentCount, uiState.reverseVineOrder) {
        mutableIntStateOf(if (momentCount > 0) 0 else -1)
    }

    LaunchedEffect(listState, momentCount, activeAlbum?.album?.id, uiState.reverseVineOrder) {
        if (momentCount <= 0) {
            settledFocusedIndex = -1
            return@LaunchedEffect
        }
        snapshotFlow {
            Triple(
                listState.isScrollInProgress,
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset
            )
        }
            .distinctUntilChanged()
            .collectLatest { (isScrolling, _, _) ->
                if (!isScrolling) {
                    delay(90)
                    settledFocusedIndex = computeClosestMomentIndex(listState, momentCount)
                }
            }
    }

    // Single shared pulse clock for the active scrubber tip (instead of 1 clock per row)
    val pulseTransition = rememberInfiniteTransition(label = "globalBudPulse")
    val sharedPulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sharedBudScale"
    )

    var showMoreAlbumsScreen by remember { mutableStateOf(false) }
    var showAboutScreen by remember { mutableStateOf(false) }
    var editingHerbariumAlbumId by remember { mutableStateOf<String?>(null) }
    var lightboxStartIndex by remember { mutableStateOf<Int?>(null) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showAddMomentDialog by remember { mutableStateOf(false) }
    var showNewAlbumDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var activeBoxEdit by remember { mutableStateOf<ActiveBoxEdit?>(null) }
    var activePinDialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
    var showForgotPinDialog by remember { mutableStateOf(false) }
    var pendingPrivacyAlbum by remember { mutableStateOf<AlbumEntity?>(null) }
    var exportingAlbumId by remember { mutableStateOf<String?>(null) }
    var activeImportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingPrivateImportUri by remember { mutableStateOf<Uri?>(null) }
    var enableLiveShareAlbumId by remember { mutableStateOf<String?>(null) }
    var membersAlbumId by remember { mutableStateOf<String?>(null) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var joinInitialInput by remember { mutableStateOf("") }
    var joinNoAccessFolderId by remember { mutableStateOf<String?>(null) }
    var pendingPrivateJoinFolderId by remember { mutableStateOf<String?>(null) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        try {
            GoogleSignIn.getSignedInAccountFromIntent(result.data)
                .getResult(ApiException::class.java)
            onRefreshDriveAccount()
            Toast.makeText(context, "Signed in with Google", Toast.LENGTH_SHORT).show()
        } catch (e: ApiException) {
            onRefreshDriveAccount()
            Toast.makeText(context, "Google sign-in canceled or failed (${e.statusCode})", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            onRefreshDriveAccount()
        }
    }

    val launchGoogleSignIn: () -> Unit = {
        onSuppressAutoLockForPicker()
        googleSignInLauncher.launch(DriveSyncManager.buildSignInIntent(context))
    }

    val importArchivePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            activeImportUri = uri
        }
    }

    LaunchedEffect(pendingImportUri) {
        if (pendingImportUri != null) {
            activeImportUri = pendingImportUri
            onConsumePendingImport()
        }
    }

    LaunchedEffect(pendingJoinFolderId) {
        if (!pendingJoinFolderId.isNullOrBlank()) {
            joinInitialInput = DriveSyncManager.buildMomentsJoinLink(pendingJoinFolderId)
            joinNoAccessFolderId = null
            showJoinDialog = true
            onConsumePendingJoin()
        }
    }

    // Quietly refresh a shared album when opened while signed into Google Drive
    LaunchedEffect(activeAlbum?.album?.id, uiState.driveAccount?.email) {
        val current = activeAlbum
        if (current != null && current.album.isSharedAlbum && uiState.driveAccount != null) {
            onSyncSharedAlbum(current) { _, _ -> }
        }
    }

    LaunchedEffect(uiState.isPrivateMode, uiState.isVaultUnlocked) {
        lightboxStartIndex = null
        activeBoxEdit = null
        exportingAlbumId = null
        enableLiveShareAlbumId = null
        membersAlbumId = null
    }

    val vineColor = if (uiState.isNightGarden) MomentsPalette.Sage else MomentsPalette.Forest
    val leafColor = if (uiState.isNightGarden) MomentsPalette.DeepMoss else MomentsPalette.Moss
    val budColor = if (uiState.isNightGarden) MomentsPalette.GoldLeaf else MomentsPalette.Terracotta
    val bgColor = MaterialTheme.colorScheme.background

    val micaTint = if (uiState.isNightGarden) MomentsPalette.NightMica else MomentsPalette.PaperMica
    val micaFallback = if (uiState.isNightGarden) MomentsPalette.NightMicaFallback else MomentsPalette.PaperMicaFallback
    val micaStyle = remember(uiState.isNightGarden) {
        HazeStyle(
            backgroundColor = micaFallback,
            tint = HazeTint(micaTint),
            blurRadius = 24.dp,
            noiseFactor = 0.08f
        )
    }
    val micaBorderBrush = if (uiState.isNightGarden) {
        Brush.verticalGradient(listOf(MomentsPalette.NightMicaTopBorder, MomentsPalette.NightMicaBottomBorder))
    } else {
        Brush.verticalGradient(listOf(MomentsPalette.PaperMicaTopBorder, MomentsPalette.PaperMicaBottomBorder))
    }

    if (showAboutScreen) {
        BackHandler { showAboutScreen = false }
        AboutScreen(
            albums = uiState.albums,
            isNightGarden = uiState.isNightGarden,
            disableAtmosphere = uiState.disableAtmosphere,
            onBack = { showAboutScreen = false }
        )
    } else if (showMoreAlbumsScreen) {
        BackHandler { showMoreAlbumsScreen = false }
        AlbumsScreen(
            albums = uiState.displayedHerbariumAlbums,
            activeAlbumId = activeAlbum?.album?.id,
            isNightGarden = uiState.isNightGarden,
            disableAtmosphere = uiState.disableAtmosphere,
            isPrivateMode = uiState.isPrivateMode,
            enablePrivateAlbums = uiState.enablePrivateAlbums,
            onSelectAlbum = { id ->
                onSelectAlbum(id)
                showMoreAlbumsScreen = false
                scope.launch { listState.scrollToItem(0) }
            },
            onEditAlbum = { albumItem -> editingHerbariumAlbumId = albumItem.album.id },
            onReorderAlbums = onReorderAlbums,
            onOpenPrivateVault = {
                activePinDialogMode = if (uiState.isPinConfigured) PinDialogMode.UNLOCK else PinDialogMode.SETUP
            },
            onExitPrivateVault = { onLockPrivateVault() },
            onChangePin = { activePinDialogMode = PinDialogMode.CHANGE },
            onBack = { showMoreAlbumsScreen = false },
            onNewAlbum = { showNewAlbumDialog = true }
        )
    } else {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        Surface(
            color = bgColor,
            contentColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Atmospheric GPU Particle Layer kept behind photo cards and outside Haze source
                // so continuous ambient motion never forces Haze to re-blur every frame.
                if (!uiState.disableAtmosphere) {
                    GardenAtmosphereOverlay(
                        isNightGarden = uiState.isNightGarden,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Timeline wrapped as Haze source
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .haze(state = hazeState)
                ) {
                    if (uiState.isLoading) {
                        // Wait silently for Room initial emit to prevent empty-garden flash
                        Spacer(modifier = Modifier.fillMaxSize())
                    } else if (activeAlbum == null) {
                        EmptyGardenState(
                            budColor = budColor,
                            title = "Your garden is empty",
                            subtitle = "Tap + in the top right to plant your first album.",
                            buttonLabel = "Plant First Album",
                            onAction = { showNewAlbumDialog = true }
                        )
                    } else if (activeAlbum.moments.isEmpty()) {
                        EmptyGardenState(
                            budColor = budColor,
                            title = activeAlbum.album.title.limitTitle(25),
                            subtitle = "This vine has no photos or videos yet. Add your first moment.",
                            buttonLabel = "Add First Moment",
                            onAction = { showAddMomentDialog = true }
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                top = statusTop + 44.dp,
                                bottom = navBottom + 260.dp,
                                start = 10.dp,
                                end = 10.dp
                            ),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // Hero Seed Header
                            item(key = "hero-${activeAlbum.album.id}") {
                                AlbumHeroHeader(
                                    album = activeAlbum,
                                    budColor = budColor,
                                    leafColor = leafColor,
                                    showHiddenBoxes = uiState.showHiddenBoxes,
                                    isDriveSyncing = uiState.isDriveSyncing,
                                    onOpenMembers = { membersAlbumId = activeAlbum.album.id },
                                    onSyncNow = {
                                        if (uiState.driveAccount == null) {
                                            launchGoogleSignIn()
                                        } else {
                                            onSyncSharedAlbum(activeAlbum) { ok, msg ->
                                                Toast.makeText(
                                                    context,
                                                    msg ?: if (ok) "Up to date" else "Sync failed",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                    onTogglePin = {
                                        onUpdateAlbum(activeAlbum.album.copy(showLocationPin = !activeAlbum.album.showLocationPin))
                                    },
                                    onEditLocation = { activeBoxEdit = ActiveBoxEdit.Location(activeAlbum.album) },
                                    onToggleLocation = {
                                        onUpdateAlbum(activeAlbum.album.copy(showLocation = !activeAlbum.album.showLocation))
                                    },
                                    onEditSeason = { activeBoxEdit = ActiveBoxEdit.Season(activeAlbum.album) },
                                    onToggleSeason = {
                                        onUpdateAlbum(activeAlbum.album.copy(showSeason = !activeAlbum.album.showSeason))
                                    },
                                    onEditSubtitle = { activeBoxEdit = ActiveBoxEdit.Subtitle(activeAlbum.album) },
                                    onToggleSubtitle = {
                                        onUpdateAlbum(activeAlbum.album.copy(showSubtitle = !activeAlbum.album.showSubtitle))
                                    }
                                )
                            }

                            // Compact Alternating Creeper Vine Nodes
                            itemsIndexed(
                                items = displayedMoments,
                                key = { _, moment -> moment.id },
                                contentType = { _, _ -> "moment_row" }
                            ) { idx, moment ->
                                val photoOnRight = idx % 2 == 0
                                CreeperTimelineRow(
                                    index = idx,
                                    moment = moment,
                                    photoOnRight = photoOnRight,
                                    isScrubberFocused = idx == settledFocusedIndex,
                                    alwaysExpandMedia = uiState.alwaysExpandMedia,
                                    autoPlayVideos = uiState.autoPlayVideos,
                                    previewVideosMuted = uiState.previewVideosMuted,
                                    isLightboxOpen = lightboxStartIndex != null,
                                    progressProvider = { computeSegmentProgress(listState, idx, momentCount) },
                                    pulseScaleProvider = { sharedPulseScale },
                                    isLast = idx == displayedMoments.lastIndex,
                                    showHiddenBoxes = uiState.showHiddenBoxes,
                                    hideAllMomentTitles = uiState.hideAllMomentTitles,
                                    vineColor = vineColor,
                                    leafColor = leafColor,
                                    budColor = budColor,
                                    bgColor = bgColor,
                                    onEditTitle = { activeBoxEdit = ActiveBoxEdit.MomentTitle(moment) },
                                    onToggleTitleVisibility = { onToggleMomentTitleVisibility(moment) },
                                    onPhotoClick = { lightboxStartIndex = idx }
                                )
                            }

                            // Compact Rewind to Root Footer
                            item(key = "footer") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp, bottom = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 4.dp,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .bounceClick {
                                                scope.launch { listState.animateScrollToItem(0) }
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFlorist,
                                                contentDescription = "Rewind to root",
                                                tint = budColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "End of branch • Rewind to root",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CaveatHand),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Top-Left Corner: Dark Mode (Moon/Sun) Clean Mica Button
                MicaCircleButton(
                    fillColor = micaFallback,
                    micaBorderBrush = micaBorderBrush,
                    onClick = onToggleNightGarden,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(top = 8.dp, start = 12.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.isNightGarden) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle dark mode",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Top-Right Corner: Cute Plus (+) beside Settings Button
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 8.dp, end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        MicaCircleButton(
                            fillColor = micaFallback,
                            micaBorderBrush = micaBorderBrush,
                            onClick = { showAddMenu = true }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add album or photo",
                                tint = budColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false }
                        ) {
                            if (activeAlbum != null) {
                                DropdownMenuItem(
                                    text = { Text("Add Moment") },
                                    leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null) },
                                    onClick = {
                                        showAddMenu = false
                                        showAddMomentDialog = true
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("New Album") },
                                leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                                onClick = {
                                    showAddMenu = false
                                    showNewAlbumDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Import Album (.moments)") },
                                leadingIcon = { Icon(Icons.Rounded.FileOpen, contentDescription = null) },
                                onClick = {
                                    showAddMenu = false
                                    onSuppressAutoLockForPicker()
                                    importArchivePicker.launch(arrayOf("*/*"))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Join Shared Album") },
                                leadingIcon = { Icon(Icons.Rounded.GroupAdd, contentDescription = null) },
                                onClick = {
                                    showAddMenu = false
                                    joinInitialInput = ""
                                    joinNoAccessFolderId = null
                                    showJoinDialog = true
                                }
                            )
                        }
                    }

                    MicaCircleButton(
                        fillColor = micaFallback,
                        micaBorderBrush = micaBorderBrush,
                        onClick = { showSettingsDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = if (uiState.showHiddenBoxes) budColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Bottom-most Windows 11 Mica Glass Navigation Pill or Standalone Herbarium Circle
                if (!uiState.disableNavPill) {
                    MicaBottomNavPill(
                        currentAlbumTitle = activeAlbum?.album?.title?.limitTitle(25) ?: "Moments",
                        albums = uiState.displayedHerbariumAlbums,
                        hazeState = hazeState,
                        micaStyle = micaStyle,
                        micaBorderBrush = micaBorderBrush,
                        onMoreClick = { showMoreAlbumsScreen = true },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 14.dp, bottom = 10.dp)
                            .size(50.dp)
                            .clip(CircleShape)
                            .hazeChild(state = hazeState, style = micaStyle)
                            .border(1.dp, micaBorderBrush, CircleShape)
                            .bounceClick(pressedScale = 0.90f, onClick = { showMoreAlbumsScreen = true }),
                        contentAlignment = Alignment.Center
                    ) {
                        AlbumStackIcon(albums = uiState.displayedHerbariumAlbums)
                    }
                }

                // Fullscreen Lightbox Overlay inside Activity window (respects system insets cleanly)
                lightboxStartIndex?.let { startIdx ->
                    if (activeAlbum != null && displayedMoments.isNotEmpty()) {
                        LightboxOverlay(
                            albumTitle = activeAlbum.album.title,
                            moments = displayedMoments,
                            initialIndex = startIdx,
                            onDismiss = { lightboxStartIndex = null },
                            onSaveEdit = onUpdateMoment,
                            onDeleteMoment = onDeleteMoment
                        )
                    }
                }
            }
        }
    }

    // Inline Box Editor Dialog
    when (val editTarget = activeBoxEdit) {
        is ActiveBoxEdit.Location -> EditBoxDialog(
            label = "Location",
            initialText = editTarget.album.location,
            maxLength = 25,
            maxLines = 1,
            isVisible = editTarget.album.showLocation,
            onToggleVisibility = {
                onUpdateAlbum(editTarget.album.copy(showLocation = !editTarget.album.showLocation))
            },
            onSave = { updated ->
                onUpdateAlbum(editTarget.album.copy(location = updated.ifEmpty { "Personal Journal" }))
            },
            onDismiss = { activeBoxEdit = null }
        )
        is ActiveBoxEdit.Season -> EditBoxDialog(
            label = "Season / Year",
            initialText = editTarget.album.season,
            maxLength = 16,
            maxLines = 1,
            isVisible = editTarget.album.showSeason,
            onToggleVisibility = {
                onUpdateAlbum(editTarget.album.copy(showSeason = !editTarget.album.showSeason))
            },
            onSave = { updated ->
                onUpdateAlbum(editTarget.album.copy(season = updated.ifEmpty { "2026" }))
            },
            onDismiss = { activeBoxEdit = null }
        )
        is ActiveBoxEdit.Subtitle -> EditBoxDialog(
            label = "2-Line Description",
            initialText = editTarget.album.subtitle,
            maxLength = 90,
            maxLines = 2,
            isVisible = editTarget.album.showSubtitle,
            onToggleVisibility = {
                onUpdateAlbum(editTarget.album.copy(showSubtitle = !editTarget.album.showSubtitle))
            },
            onSave = { updated ->
                onUpdateAlbum(editTarget.album.copy(subtitle = updated))
            },
            onDismiss = { activeBoxEdit = null }
        )
        is ActiveBoxEdit.MomentTitle -> EditBoxDialog(
            label = "Moment Title",
            initialText = editTarget.moment.title,
            maxLength = 25,
            maxLines = 1,
            isVisible = editTarget.moment.showTitle,
            onToggleVisibility = { onToggleMomentTitleVisibility(editTarget.moment) },
            onSave = { updated ->
                onUpdateMoment(
                    editTarget.moment,
                    updated.ifEmpty { editTarget.moment.title },
                    editTarget.moment.dateLabel,
                    editTarget.moment.timeLabel,
                    editTarget.moment.story
                )
            },
            onDismiss = { activeBoxEdit = null }
        )
        null -> Unit
    }

    // Add Moment Dialog
    if (showAddMomentDialog) {
        AddMomentDialog(
            isPrivate = uiState.isPrivateMode,
            onBeforeLaunchPicker = onSuppressAutoLockForPicker,
            onDismiss = { showAddMomentDialog = false },
            onConfirm = { title, dateOverride, timeOverride, story, uris ->
                onAddMoments(title, dateOverride, timeOverride, story, uris)
                showAddMomentDialog = false
            }
        )
    }

    // New Album Dialog
    if (showNewAlbumDialog) {
        NewAlbumDialog(
            isPrivate = uiState.isPrivateMode,
            onBeforeLaunchPicker = onSuppressAutoLockForPicker,
            onDismiss = { showNewAlbumDialog = false },
            onConfirm = { title, loc, season, uris ->
                onCreateAlbum(title, loc, season, uris)
                showNewAlbumDialog = false
                showMoreAlbumsScreen = false
            }
        )
    }

    // Settings Dialog
    if (showSettingsDialog) {
        SettingsDialog(
            isNightGarden = uiState.isNightGarden,
            showHiddenBoxes = uiState.showHiddenBoxes,
            reverseVineOrder = uiState.reverseVineOrder,
            hideSystemNavBar = uiState.hideSystemNavBar,
            hideAllMomentTitles = uiState.hideAllMomentTitles,
            disableNavPill = uiState.disableNavPill,
            disableAtmosphere = uiState.disableAtmosphere,
            previewVideosMuted = uiState.previewVideosMuted,
            autoPlayVideos = uiState.autoPlayVideos,
            alwaysExpandMedia = uiState.alwaysExpandMedia,
            enablePrivateAlbums = uiState.enablePrivateAlbums,
            onToggleNightGarden = onToggleNightGarden,
            onToggleShowHiddenBoxes = onToggleShowHiddenBoxes,
            onToggleReverseVineOrder = onToggleReverseVineOrder,
            onToggleHideSystemNavBar = onToggleHideSystemNavBar,
            onToggleHideAllMomentTitles = onToggleHideAllMomentTitles,
            onToggleDisableNavPill = onToggleDisableNavPill,
            onToggleDisableAtmosphere = onToggleDisableAtmosphere,
            onTogglePreviewVideosMuted = onTogglePreviewVideosMuted,
            onToggleAutoPlayVideos = onToggleAutoPlayVideos,
            onToggleAlwaysExpandMedia = onToggleAlwaysExpandMedia,
            onToggleEnablePrivateAlbums = onToggleEnablePrivateAlbums,
            onOpenAbout = {
                showSettingsDialog = false
                showAboutScreen = true
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    // Edit Herbarium Album Dialog
    val editingHerbariumAlbum = editingHerbariumAlbumId?.let { id ->
        uiState.displayedHerbariumAlbums.firstOrNull { it.album.id == id }
    }
    editingHerbariumAlbum?.let { albumItem ->
        EditAlbumDialog(
            albumWithMoments = albumItem,
            enablePrivateAlbums = uiState.enablePrivateAlbums,
            onBeforeLaunchPicker = onSuppressAutoLockForPicker,
            onTogglePrivacy = { targetAlbum ->
                onToggleAlbumPrivacy(targetAlbum) {
                    pendingPrivacyAlbum = targetAlbum
                    activePinDialogMode = if (uiState.isPinConfigured) PinDialogMode.UNLOCK else PinDialogMode.SETUP
                }
            },
            onOpenLiveShare = { targetAlbum ->
                if (targetAlbum.isSharedAlbum) {
                    membersAlbumId = targetAlbum.id
                } else {
                    enableLiveShareAlbumId = targetAlbum.id
                }
            },
            onExportAlbum = { targetAlbum -> exportingAlbumId = targetAlbum.id },
            onSave = { updated -> onUpdateAlbum(updated) },
            onPickDeviceCover = onSetAlbumCoverFromDevice,
            onUpdateCoverCrop = onUpdateAlbumCoverCrop,
            onDelete = { toDelete -> onDeleteAlbum(toDelete) },
            onDismiss = { editingHerbariumAlbumId = null }
        )
    }

    // Offline .moments Export Dialog
    val exportingAlbum = exportingAlbumId?.let { id ->
        uiState.displayedHerbariumAlbums.firstOrNull { it.album.id == id }
    }
    exportingAlbum?.let { albumItem ->
        ExportAlbumDialog(
            albumWithMoments = albumItem,
            isBusy = uiState.isArchiveBusy,
            onBeforeLaunchPicker = onSuppressAutoLockForPicker,
            onShareArchive = {
                onExportAlbumToShareFile(albumItem) { file ->
                    if (file != null) {
                        try {
                            val shareUri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file
                            )
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/octet-stream"
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                putExtra(Intent.EXTRA_SUBJECT, albumItem.album.title)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            onSuppressAutoLockForPicker()
                            context.startActivity(Intent.createChooser(sendIntent, "Share album"))
                            exportingAlbumId = null
                        } catch (_: Exception) {
                            Toast.makeText(context, "Couldn't open share sheet", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(context, "Couldn't export this album", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onSaveArchiveToUri = { targetUri ->
                onExportAlbumToUri(albumItem, targetUri) { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "Album saved" else "Couldn't save album file",
                        Toast.LENGTH_SHORT
                    ).show()
                    if (ok) exportingAlbumId = null
                }
            },
            onDismiss = { exportingAlbumId = null }
        )
    }

    // Offline .moments Import Dialog
    activeImportUri?.let { importUri ->
        ImportAlbumDialog(
            archiveUri = importUri,
            enablePrivateAlbums = uiState.enablePrivateAlbums,
            isBusy = uiState.isArchiveBusy,
            onConfirmImport = { importAsPrivate ->
                if (importAsPrivate && !uiState.isVaultUnlocked) {
                    pendingPrivateImportUri = importUri
                    activeImportUri = null
                    activePinDialogMode = if (uiState.isPinConfigured) PinDialogMode.UNLOCK else PinDialogMode.SETUP
                } else {
                    onImportAlbumFromArchive(importUri, importAsPrivate) { ok, title ->
                        Toast.makeText(
                            context,
                            if (ok) "Imported \"${title ?: "Album"}\"" else "Couldn't import this file",
                            Toast.LENGTH_SHORT
                        ).show()
                        if (ok) {
                            activeImportUri = null
                            showMoreAlbumsScreen = false
                            scope.launch { listState.scrollToItem(0) }
                        }
                    }
                }
            },
            onDismiss = { activeImportUri = null }
        )
    }

    // Google Drive Live Share Enable Dialog
    val enableShareAlbum = enableLiveShareAlbumId?.let { id ->
        uiState.displayedHerbariumAlbums.firstOrNull { it.album.id == id }
    }
    enableShareAlbum?.let { albumItem ->
        EnableLiveShareDialog(
            albumWithMoments = albumItem,
            driveAccount = uiState.driveAccount,
            isBusy = uiState.isDriveSyncing,
            onSignInClick = launchGoogleSignIn,
            onConfirmEnable = {
                onEnableLiveSharing(albumItem) { ok, err ->
                    if (ok) {
                        enableLiveShareAlbumId = null
                        membersAlbumId = albumItem.album.id
                        Toast.makeText(context, "Live Sync turned on!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, err ?: "Couldn't turn on Live Sync", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { enableLiveShareAlbumId = null }
        )
    }

    // Shared Album Members & Invite Dialog
    val membersAlbum = membersAlbumId?.let { id ->
        uiState.displayedHerbariumAlbums.firstOrNull { it.album.id == id }
    }
    membersAlbum?.let { albumItem ->
        val folderId = albumItem.album.driveFolderId ?: ""
        SharedMembersDialog(
            albumWithMoments = albumItem,
            driveAccount = uiState.driveAccount,
            members = uiState.driveMembers,
            isLoadingMembers = uiState.isLoadingMembers,
            isSyncing = uiState.isDriveSyncing,
            onSignInClick = launchGoogleSignIn,
            onSignOutClick = {
                onSignOutDrive()
                Toast.makeText(context, "Signed out of Google Drive", Toast.LENGTH_SHORT).show()
            },
            onSyncNow = {
                onSyncSharedAlbum(albumItem) { ok, msg ->
                    Toast.makeText(
                        context,
                        msg ?: if (ok) "Up to date" else "Sync failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onRefreshMembers = {
                if (folderId.isNotBlank()) onLoadDriveMembers(folderId)
            },
            onAddMember = { email, cb ->
                if (folderId.isNotBlank()) onAddDriveMember(folderId, email, cb) else cb(false, "No Drive folder linked")
            },
            onKickMember = { member, cb ->
                if (folderId.isNotBlank()) onKickDriveMember(folderId, member, cb) else cb(false, "No Drive folder linked")
            },
            onBeforeShareSheet = onSuppressAutoLockForPicker,
            onDismiss = { membersAlbumId = null }
        )
    }

    // Join Shared Album Dialog
    if (showJoinDialog) {
        JoinSharedAlbumDialog(
            initialInput = joinInitialInput,
            driveAccount = uiState.driveAccount,
            enablePrivateAlbums = uiState.enablePrivateAlbums,
            isBusy = uiState.isDriveSyncing,
            noAccessFolderId = joinNoAccessFolderId,
            onSignInClick = launchGoogleSignIn,
            onJoin = { folderId, importAsPrivate ->
                if (importAsPrivate && !uiState.isVaultUnlocked) {
                    pendingPrivateJoinFolderId = folderId
                    showJoinDialog = false
                    activePinDialogMode = if (uiState.isPinConfigured) PinDialogMode.UNLOCK else PinDialogMode.SETUP
                } else {
                    joinNoAccessFolderId = null
                    onJoinSharedAlbum(folderId, importAsPrivate) { ok, noAccess, title, err ->
                        if (ok) {
                            showJoinDialog = false
                            showMoreAlbumsScreen = false
                            scope.launch { listState.scrollToItem(0) }
                            Toast.makeText(context, "Joined \"${title ?: "Shared Album"}\"", Toast.LENGTH_SHORT).show()
                        } else if (noAccess) {
                            joinNoAccessFolderId = folderId
                        } else {
                            Toast.makeText(context, err ?: "Couldn't join album", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            onDismiss = {
                showJoinDialog = false
                joinNoAccessFolderId = null
            }
        )
    }

    // Private Vault PIN Dialog
    activePinDialogMode?.let { mode ->
        PinPadDialog(
            mode = mode,
            isNightGarden = uiState.isNightGarden,
            isBusy = uiState.isVaultBusy,
            onUnlock = { pin, cb ->
                onUnlockPrivateVault(pin) { ok ->
                    if (ok) {
                        val pending = pendingPrivacyAlbum
                        pendingPrivacyAlbum = null
                        if (pending != null) {
                            onToggleAlbumPrivacy(pending) {}
                        }
                        val pendingImport = pendingPrivateImportUri
                        pendingPrivateImportUri = null
                        if (pendingImport != null) {
                            onImportAlbumFromArchive(pendingImport, true) { importedOk, title ->
                                Toast.makeText(
                                    context,
                                    if (importedOk) "Imported \"${title ?: "Album"}\" to Private" else "Couldn't import this file",
                                    Toast.LENGTH_SHORT
                                ).show()
                                if (importedOk) {
                                    showMoreAlbumsScreen = false
                                    scope.launch { listState.scrollToItem(0) }
                                }
                            }
                        }
                        val pendingJoin = pendingPrivateJoinFolderId
                        pendingPrivateJoinFolderId = null
                        if (pendingJoin != null) {
                            onJoinSharedAlbum(pendingJoin, true) { joinedOk, noAccess, title, err ->
                                if (joinedOk) {
                                    showMoreAlbumsScreen = false
                                    scope.launch { listState.scrollToItem(0) }
                                    Toast.makeText(context, "Joined \"${title ?: "Shared Album"}\" to Private", Toast.LENGTH_SHORT).show()
                                } else if (noAccess) {
                                    joinInitialInput = DriveSyncManager.buildMomentsJoinLink(pendingJoin)
                                    joinNoAccessFolderId = pendingJoin
                                    showJoinDialog = true
                                } else {
                                    Toast.makeText(context, err ?: "Couldn't join album", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                    cb(ok)
                }
            },
            onSetup = { pin, cb ->
                onSetupPrivatePin(pin) { ok ->
                    if (ok) {
                        val pending = pendingPrivacyAlbum
                        pendingPrivacyAlbum = null
                        if (pending != null) {
                            onToggleAlbumPrivacy(pending) {}
                        }
                        val pendingImport = pendingPrivateImportUri
                        pendingPrivateImportUri = null
                        if (pendingImport != null) {
                            onImportAlbumFromArchive(pendingImport, true) { importedOk, title ->
                                Toast.makeText(
                                    context,
                                    if (importedOk) "Imported \"${title ?: "Album"}\" to Private" else "Couldn't import this file",
                                    Toast.LENGTH_SHORT
                                ).show()
                                if (importedOk) {
                                    showMoreAlbumsScreen = false
                                    scope.launch { listState.scrollToItem(0) }
                                }
                            }
                        }
                        val pendingJoin = pendingPrivateJoinFolderId
                        pendingPrivateJoinFolderId = null
                        if (pendingJoin != null) {
                            onJoinSharedAlbum(pendingJoin, true) { joinedOk, noAccess, title, err ->
                                if (joinedOk) {
                                    showMoreAlbumsScreen = false
                                    scope.launch { listState.scrollToItem(0) }
                                    Toast.makeText(context, "Joined \"${title ?: "Shared Album"}\" to Private", Toast.LENGTH_SHORT).show()
                                } else if (noAccess) {
                                    joinInitialInput = DriveSyncManager.buildMomentsJoinLink(pendingJoin)
                                    joinNoAccessFolderId = pendingJoin
                                    showJoinDialog = true
                                } else {
                                    Toast.makeText(context, err ?: "Couldn't join album", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                    cb(ok)
                }
            },
            onChange = onChangePrivatePin,
            onForgotPin = {
                activePinDialogMode = null
                pendingPrivacyAlbum = null
                pendingPrivateImportUri = null
                pendingPrivateJoinFolderId = null
                showForgotPinDialog = true
            },
            onDismiss = {
                activePinDialogMode = null
                pendingPrivacyAlbum = null
                pendingPrivateImportUri = null
                pendingPrivateJoinFolderId = null
            }
        )
    }

    if (showForgotPinDialog) {
        ForgotPinDialog(
            isBusy = uiState.isVaultBusy,
            onConfirmReset = {
                onResetPrivateVault {
                    showForgotPinDialog = false
                }
            },
            onDismiss = { showForgotPinDialog = false }
        )
    }
}

@Composable
private fun HideableEditableBox(
    isVisible: Boolean,
    showHiddenBoxes: Boolean,
    onToggleVisibility: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!isVisible && !showHiddenBoxes) return

    if (!showHiddenBoxes) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onEditClick)
        ) {
            content()
        }
    } else {
        Box(
            modifier = modifier
                .alpha(if (isVisible) 1f else 0.45f)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = if (isVisible) 0.55f else 0.35f),
                    shape = RoundedCornerShape(8.dp)
                )
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.25f))
                .clickable(onClick = onEditClick)
                .padding(top = 6.dp, bottom = 4.dp, start = 6.dp, end = 22.dp)
        ) {
            content()
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onToggleVisibility),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (isVisible) "Hide element" else "Unhide element",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

@Composable
private fun MicaCircleButton(
    fillColor: Color,
    micaBorderBrush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = fillColor,
        shadowElevation = 0.dp,
        modifier = modifier
            .size(36.dp)
            .bounceClick(pressedScale = 0.90f, onClick = onClick)
            .border(1.dp, micaBorderBrush, CircleShape)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun MicaBottomNavPill(
    currentAlbumTitle: String,
    albums: List<AlbumWithMoments>,
    hazeState: HazeState,
    micaStyle: HazeStyle,
    micaBorderBrush: Brush,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .hazeChild(state = hazeState, style = micaStyle)
            .border(1.dp, micaBorderBrush, CircleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Spa,
                contentDescription = "Moments",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(17.dp)
            )
        }

        Text(
            text = currentAlbumTitle.limitTitle(25),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp, end = 8.dp)
        )

        // Stacked Mini Album Covers Button (replaces "More")
        Box(
            modifier = Modifier.bounceClick(pressedScale = 0.90f, onClick = onMoreClick),
            contentAlignment = Alignment.Center
        ) {
            AlbumStackIcon(albums = albums)
        }
    }
}

@Composable
private fun AlbumStackIcon(
    albums: List<AlbumWithMoments>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val firstAlbum = albums.getOrNull(0)
    val secondAlbum = albums.getOrNull(1)
    val firstCover = firstAlbum?.let { it.album.coverUri ?: it.moments.firstOrNull()?.imageUri }
    val resolvedFirstCover = rememberResolvedMedia(firstCover)
    val firstIsVideo = firstAlbum?.let { it.album.coverUri == null && it.moments.firstOrNull()?.isVideo == true } == true
    val secondCover = secondAlbum?.let { it.album.coverUri ?: it.moments.firstOrNull()?.imageUri }
    val resolvedSecondCover = rememberResolvedMedia(secondCover)
    val secondIsVideo = secondAlbum?.let { it.album.coverUri == null && it.moments.firstOrNull()?.isVideo == true } == true

    Box(
        modifier = modifier.size(width = 42.dp, height = 34.dp),
        contentAlignment = Alignment.Center
    ) {
        // Back card (2nd album cover, or soft botanical backing card)
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(width = 23.dp, height = 26.dp)
                .offset(x = (-5).dp, y = (-1).dp)
                .graphicsLayer { rotationZ = -9f }
                .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
        ) {
            if (resolvedSecondCover != null) {
                val secondModel = remember(resolvedSecondCover, secondIsVideo) {
                    ImageRequest.Builder(context)
                        .data(resolvedSecondCover)
                        .apply { if (secondIsVideo) videoFrameMillis(800) }
                        .size(120)
                        .precision(Precision.INEXACT)
                        .build()
                }
                AsyncImage(
                    model = secondModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Front card (1st album cover, or botanical Eco icon)
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(width = 23.dp, height = 26.dp)
                .offset(x = 5.dp, y = 1.dp)
                .graphicsLayer { rotationZ = 6f }
                .border(1.2.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(6.dp))
        ) {
            if (resolvedFirstCover != null) {
                val firstModel = remember(resolvedFirstCover, firstIsVideo) {
                    ImageRequest.Builder(context)
                        .data(resolvedFirstCover)
                        .apply { if (firstIsVideo) videoFrameMillis(800) }
                        .size(120)
                        .precision(Precision.INEXACT)
                        .build()
                }
                AsyncImage(
                    model = firstModel,
                    contentDescription = "All Albums",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = "All Albums",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyGardenState(
    budColor: Color,
    title: String,
    subtitle: String,
    buttonLabel: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Spa,
            contentDescription = null,
            tint = budColor,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title.limitTitle(25),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = onAction, shape = CircleShape) {
            Text(buttonLabel)
        }
    }
}

@Composable
private fun AlbumHeroHeader(
    album: AlbumWithMoments,
    budColor: Color,
    leafColor: Color,
    showHiddenBoxes: Boolean,
    isDriveSyncing: Boolean = false,
    onOpenMembers: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onTogglePin: () -> Unit,
    onEditLocation: () -> Unit,
    onToggleLocation: () -> Unit,
    onEditSeason: () -> Unit,
    onToggleSeason: () -> Unit,
    onEditSubtitle: () -> Unit,
    onToggleSubtitle: () -> Unit
) {
    val entity = album.album
    val showMetaRow = entity.showLocationPin || entity.showLocation || entity.showSeason || showHiddenBoxes

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .animateContentSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (entity.isPrivate || entity.isSharedAlbum) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 5.dp)
            ) {
                if (entity.isPrivate) {
                    Surface(
                        shape = CircleShape,
                        color = budColor.copy(alpha = 0.16f),
                        shadowElevation = 0.dp
                    ) {
                        Text(
                            text = "PRIVATE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 1.sp),
                            color = budColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                        )
                    }
                }
                if (entity.isSharedAlbum) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                        shadowElevation = 0.dp,
                        modifier = Modifier.bounceClick(pressedScale = 0.92f, onClick = onOpenMembers)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = "Shared album members",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "MEMBERS",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                        shadowElevation = 0.dp,
                        modifier = Modifier.bounceClick(pressedScale = 0.92f, onClick = onSyncNow)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Sync album",
                                tint = if (isDriveSyncing) budColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isDriveSyncing) "SYNCING" else "SYNC",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
                                color = if (isDriveSyncing) budColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        if (showMetaRow) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                HideableEditableBox(
                    isVisible = entity.showLocationPin,
                    showHiddenBoxes = showHiddenBoxes,
                    onToggleVisibility = onTogglePin,
                    onEditClick = onTogglePin
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = "Location pin",
                        tint = budColor,
                        modifier = Modifier.size(13.dp)
                    )
                }

                HideableEditableBox(
                    isVisible = entity.showLocation,
                    showHiddenBoxes = showHiddenBoxes,
                    onToggleVisibility = onToggleLocation,
                    onEditClick = onEditLocation
                ) {
                    Text(
                        text = entity.location.limitTitle(25).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val showDot = (entity.showLocation && entity.showSeason) || showHiddenBoxes
                if (showDot) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HideableEditableBox(
                    isVisible = entity.showSeason,
                    showHiddenBoxes = showHiddenBoxes,
                    onToggleVisibility = onToggleSeason,
                    onEditClick = onEditSeason
                ) {
                    Text(
                        text = entity.season.limitTitle(16).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        Text(
            text = entity.title.limitTitle(25),
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 32.sp, lineHeight = 36.sp),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        if (entity.showSubtitle || showHiddenBoxes) {
            Spacer(modifier = Modifier.height(4.dp))
            HideableEditableBox(
                isVisible = entity.showSubtitle,
                showHiddenBoxes = showHiddenBoxes,
                onToggleVisibility = onToggleSubtitle,
                onEditClick = onEditSubtitle
            ) {
                Text(
                    text = entity.subtitle.ifBlank { "Tap to add a 2-line description..." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Scroll down to grow the vine",
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CaveatHand, fontSize = 18.sp),
            color = budColor
        )

        Spacer(modifier = Modifier.height(2.dp))

        VineSeedAnchor(
            budColor = budColor,
            leafColor = leafColor,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun CreeperTimelineRow(
    index: Int,
    moment: MomentEntity,
    photoOnRight: Boolean,
    isScrubberFocused: Boolean,
    alwaysExpandMedia: Boolean,
    autoPlayVideos: Boolean,
    previewVideosMuted: Boolean,
    isLightboxOpen: Boolean,
    progressProvider: () -> Float,
    pulseScaleProvider: () -> Float,
    isLast: Boolean,
    showHiddenBoxes: Boolean,
    hideAllMomentTitles: Boolean,
    vineColor: Color,
    leafColor: Color,
    budColor: Color,
    bgColor: Color,
    onEditTitle: () -> Unit,
    onToggleTitleVisibility: () -> Unit,
    onPhotoClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = if (photoOnRight) Alignment.CenterEnd else Alignment.Center
        ) {
            if (photoOnRight) {
                MomentLabelBlock(
                    index = index,
                    moment = moment,
                    alignEnd = true,
                    isUncropped = isScrubberFocused,
                    showHiddenBoxes = showHiddenBoxes,
                    hideAllMomentTitles = hideAllMomentTitles,
                    onEditTitle = onEditTitle,
                    onToggleTitleVisibility = onToggleTitleVisibility
                )
            } else {
                PhotoPrintCard(
                    moment = moment,
                    tiltDeg = -1.2f,
                    isScrubberFocused = isScrubberFocused,
                    alwaysExpandMedia = alwaysExpandMedia,
                    autoPlayVideos = autoPlayVideos,
                    previewVideosMuted = previewVideosMuted,
                    isLightboxOpen = isLightboxOpen,
                    onClick = onPhotoClick
                )
            }
        }

        CreeperVineSegment(
            photoOnRight = photoOnRight,
            progressProvider = progressProvider,
            pulseScaleProvider = pulseScaleProvider,
            vineColor = vineColor,
            leafColor = leafColor,
            budColor = budColor,
            bgColor = bgColor,
            isLast = isLast,
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
        )

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = if (photoOnRight) Alignment.Center else Alignment.CenterStart
        ) {
            if (photoOnRight) {
                PhotoPrintCard(
                    moment = moment,
                    tiltDeg = 1.2f,
                    isScrubberFocused = isScrubberFocused,
                    alwaysExpandMedia = alwaysExpandMedia,
                    autoPlayVideos = autoPlayVideos,
                    previewVideosMuted = previewVideosMuted,
                    isLightboxOpen = isLightboxOpen,
                    onClick = onPhotoClick
                )
            } else {
                MomentLabelBlock(
                    index = index,
                    moment = moment,
                    alignEnd = false,
                    isUncropped = isScrubberFocused,
                    showHiddenBoxes = showHiddenBoxes,
                    hideAllMomentTitles = hideAllMomentTitles,
                    onEditTitle = onEditTitle,
                    onToggleTitleVisibility = onToggleTitleVisibility
                )
            }
        }
    }
}

@Composable
private fun MomentLabelBlock(
    index: Int,
    moment: MomentEntity,
    alignEnd: Boolean,
    isUncropped: Boolean,
    showHiddenBoxes: Boolean,
    hideAllMomentTitles: Boolean,
    onEditTitle: () -> Unit,
    onToggleTitleVisibility: () -> Unit
) {
    val showExpandedNote = isUncropped && moment.story.isNotBlank()
    val showTitle = (moment.showTitle && !hideAllMomentTitles) || showHiddenBoxes

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .animateContentSize(),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        if (!showExpandedNote) {
            Text(
                text = "LEAF ${String.format(Locale.US, "%02d", index + 1)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(2.dp))
        }

        if (showTitle) {
            HideableEditableBox(
                isVisible = moment.showTitle && !hideAllMomentTitles,
                showHiddenBoxes = showHiddenBoxes,
                onToggleVisibility = onToggleTitleVisibility,
                onEditClick = onEditTitle
            ) {
                Text(
                    text = "${moment.title.limitTitle(25)} • ${moment.dateLabel}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp, lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(
                text = moment.dateLabel,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp, lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (showExpandedNote) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "“${moment.story}”",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = CaveatHand,
                    fontSize = 18.sp,
                    lineHeight = 21.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PhotoPrintCard(
    moment: MomentEntity,
    tiltDeg: Float,
    isScrubberFocused: Boolean,
    alwaysExpandMedia: Boolean,
    autoPlayVideos: Boolean,
    previewVideosMuted: Boolean,
    isLightboxOpen: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val visuallyExpanded = isScrubberFocused || alwaysExpandMedia
    val targetRatio = if (visuallyExpanded) moment.aspectRatio.coerceIn(0.48f, 2.1f) else CROPPED_ASPECT_RATIO
    val animatedRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "uncropRatio"
    )
    val animatedTilt by animateFloatAsState(
        targetValue = if (isScrubberFocused) 0f else tiltDeg,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "uncropTilt"
    )

    val resolvedImageUri = rememberResolvedMedia(moment.imageUri)
    val imageModel = remember(resolvedImageUri, moment.isVideo) {
        resolvedImageUri?.let {
            ImageRequest.Builder(context)
                .data(it)
                .apply {
                    if (moment.isVideo) videoFrameMillis(800)
                }
                .size(640)
                .precision(Precision.INEXACT)
                .build()
        }
    }

    val shouldPlayVideo = moment.isVideo && autoPlayVideos && isScrubberFocused && !isLightboxOpen && resolvedImageUri != null

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (isScrubberFocused) 8.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { rotationZ = animatedTilt }
            .border(
                width = if (isScrubberFocused) 1.4.dp else 1.dp,
                color = if (isScrubberFocused) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                shape = RoundedCornerShape(14.dp)
            )
            .bounceClick(pressedScale = 0.95f, onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(animatedRatio)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = moment.title.limitTitle(25),
                    contentScale = if (visuallyExpanded) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                if (shouldPlayVideo && resolvedImageUri != null) {
                    MomentVideoPlayer(
                        uri = resolvedImageUri,
                        isPlaying = true,
                        showControls = false,
                        isMuted = previewVideosMuted,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (moment.isVideo) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Video",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = formatDuration(moment.durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.4.sp),
                                color = Color.White
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = moment.timeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
