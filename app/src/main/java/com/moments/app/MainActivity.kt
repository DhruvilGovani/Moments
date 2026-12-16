package com.moments.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moments.app.ui.MomentsScreen
import com.moments.app.ui.MomentsViewModel
import com.moments.app.ui.theme.MomentsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MomentsViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()

            MomentsTheme(darkTheme = uiState.isNightGarden) {
                MomentsScreen(
                    uiState = uiState,
                    onSelectAlbum = viewModel::selectAlbum,
                    onToggleNightGarden = viewModel::toggleNightGarden,
                    onToggleShowHiddenBoxes = viewModel::toggleShowHiddenBoxes,
                    onAddMoment = viewModel::addMoment,
                    onCreateAlbum = viewModel::createAlbum,
                    onUpdateMoment = viewModel::updateMoment,
                    onUpdateAlbum = viewModel::updateAlbum,
                    onToggleMomentTitleVisibility = viewModel::toggleMomentTitleVisibility
                )
            }
        }
    }
}
