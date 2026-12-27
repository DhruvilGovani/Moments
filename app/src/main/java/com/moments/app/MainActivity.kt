package com.moments.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moments.app.ui.MomentsScreen
import com.moments.app.ui.MomentsViewModel
import com.moments.app.ui.theme.MomentsTheme

class MainActivity : ComponentActivity() {
    private var incomingArchiveUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingArchiveUri = extractArchiveUri(intent)
        setContent {
            val viewModel: MomentsViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()
            val view = LocalView.current

            DisposableEffect(this@MainActivity) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                        Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
                        else -> Unit
                    }
                }
                this@MainActivity.lifecycle.addObserver(observer)
                onDispose {
                    this@MainActivity.lifecycle.removeObserver(observer)
                }
            }

            LaunchedEffect(uiState.hideSystemNavBar, uiState.isNightGarden) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !uiState.isNightGarden
                controller.isAppearanceLightNavigationBars = !uiState.isNightGarden
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (uiState.hideSystemNavBar) {
                    controller.hide(WindowInsetsCompat.Type.navigationBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.navigationBars())
                }
            }

            MomentsTheme(darkTheme = uiState.isNightGarden) {
                MomentsScreen(
                    uiState = uiState,
                    pendingImportUri = incomingArchiveUri,
                    onConsumePendingImport = { incomingArchiveUri = null },
                    onSelectAlbum = viewModel::selectAlbum,
                    onToggleNightGarden = viewModel::toggleNightGarden,
                    onToggleShowHiddenBoxes = viewModel::toggleShowHiddenBoxes,
                    onToggleReverseVineOrder = viewModel::toggleReverseVineOrder,
                    onToggleHideSystemNavBar = viewModel::toggleHideSystemNavBar,
                    onToggleHideAllMomentTitles = viewModel::toggleHideAllMomentTitles,
                    onToggleDisableNavPill = viewModel::toggleDisableNavPill,
                    onToggleDisableAtmosphere = viewModel::toggleDisableAtmosphere,
                    onTogglePreviewVideosMuted = viewModel::togglePreviewVideosMuted,
                    onToggleAutoPlayVideos = viewModel::toggleAutoPlayVideos,
                    onToggleAlwaysExpandMedia = viewModel::toggleAlwaysExpandMedia,
                    onToggleEnablePrivateAlbums = viewModel::toggleEnablePrivateAlbums,
                    onSetupPrivatePin = viewModel::setupPrivatePin,
                    onUnlockPrivateVault = viewModel::unlockPrivateVault,
                    onChangePrivatePin = viewModel::changePrivatePin,
                    onLockPrivateVault = viewModel::lockPrivateVault,
                    onResetPrivateVault = viewModel::resetPrivateVault,
                    onToggleAlbumPrivacy = viewModel::toggleAlbumPrivacy,
                    onSuppressAutoLockForPicker = viewModel::suppressAutoLockForPicker,
                    onAddMoments = viewModel::addMoments,
                    onCreateAlbum = viewModel::createAlbum,
                    onUpdateMoment = viewModel::updateMoment,
                    onUpdateAlbum = viewModel::updateAlbum,
                    onDeleteAlbum = viewModel::deleteAlbum,
                    onReorderAlbums = viewModel::reorderAlbums,
                    onSetAlbumCoverFromDevice = viewModel::setAlbumCoverFromDevice,
                    onUpdateAlbumCoverCrop = viewModel::updateAlbumCoverCrop,
                    onToggleMomentTitleVisibility = viewModel::toggleMomentTitleVisibility,
                    onDeleteMoment = viewModel::deleteMoment,
                    onExportAlbumToShareFile = viewModel::exportAlbumToShareFile,
                    onExportAlbumToUri = viewModel::exportAlbumToUri,
                    onImportAlbumFromArchive = viewModel::importAlbumFromArchive
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractArchiveUri(intent)?.let { uri ->
            incomingArchiveUri = uri
        }
    }

    private fun extractArchiveUri(intent: Intent?): Uri? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        return intent.data
    }
}
