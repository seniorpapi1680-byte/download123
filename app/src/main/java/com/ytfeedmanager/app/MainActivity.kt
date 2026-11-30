package com.ytfeedmanager.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ytfeedmanager.app.ui.screens.MainFeedScreen
import com.ytfeedmanager.app.ui.theme.YouTubeFeedManagerTheme
import com.ytfeedmanager.app.ui.viewmodel.FeedViewModel

class MainActivity : ComponentActivity() {

    private var pendingSharedText: String? = null
    private var onSharedTextReceived: ((String?) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        pendingSharedText = extractSharedText(intent)

        setContent {
            YouTubeFeedManagerTheme {
                val vm: FeedViewModel = viewModel(
                    factory = FeedViewModel.Factory(application)
                )
                val uiState by vm.uiState.collectAsState()

                onSharedTextReceived = { text ->
                    vm.handleSharedText(text)
                }

                LaunchedEffectShared(
                    pendingText = pendingSharedText,
                    onConsume = { text ->
                        pendingSharedText = null
                        vm.handleSharedText(text)
                    }
                )

                val multiVideoPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments()
                ) { uris ->
                    vm.importLocalVideos(uris)
                }

                MainFeedScreen(
                    uiState = uiState,
                    categories = vm.categories,
                    onSelectSection = vm::selectSection,
                    onSelectTab = vm::selectTab,
                    onSelectCategory = vm::selectCategory,
                    onSetImportTargetShort = vm::setImportTargetIsShort,
                    onImportClick = {
                        multiVideoPicker.launch(arrayOf("video/*"))
                    },
                    onRefreshClick = vm::refreshMetadata,
                    onDeleteAllClick = vm::requestDeleteAllConfirmation,
                    onConfirmDeleteAll = vm::confirmDeleteAllManagedFiles,
                    onDismissDeleteAll = vm::dismissDeleteAllDialog,
                    onSearchQueryChange = vm::updateSearchQuery,
                    onToggleSortOrder = vm::toggleSortOrder,
                    onToggleVideoSelection = vm::toggleVideoSelection,
                    onDeleteSelectedVideos = vm::deleteSelectedLocalVideos,
                    onDeleteFolder = vm::deleteFolderVideos,
                    onPlayVideo = vm::openPlayer,
                    onClosePlayer = vm::closePlayer,
                    onOpenManualClassify = vm::openManualClassification,
                    onDismissManualClassify = vm::dismissManualClassification,
                    onSaveManualClassify = vm::saveManualClassification,
                    onClearStatusMessage = vm::clearStatusMessage
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val shared = extractSharedText(intent)
        if (shared != null) {
            val callback = onSharedTextReceived
            if (callback != null) {
                callback(shared)
            } else {
                pendingSharedText = shared
            }
        }
    }

    private fun extractSharedText(intent: Intent?): String? {
        if (intent == null) return null
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            return intent.getStringExtra(Intent.EXTRA_TEXT)
        }
        return null
    }
}

@androidx.compose.runtime.Composable
private fun LaunchedEffectShared(
    pendingText: String?,
    onConsume: (String) -> Unit
) {
    androidx.compose.runtime.LaunchedEffect(pendingText) {
        if (!pendingText.isNullOrBlank()) {
            onConsume(pendingText)
        }
    }
}
