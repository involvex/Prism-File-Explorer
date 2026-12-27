package com.raival.compose.file.explorer.screen.viewer.audio

import android.net.Uri
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.raival.compose.file.explorer.screen.main.tab.files.misc.FileMimeType.audioFileType
import com.raival.compose.file.explorer.screen.viewer.ViewerActivity
import com.raival.compose.file.explorer.screen.viewer.ViewerFileActions
import com.raival.compose.file.explorer.screen.viewer.ViewerInstance
import com.raival.compose.file.explorer.screen.viewer.audio.ui.MusicPlayerScreen
import com.raival.compose.file.explorer.theme.FileExplorerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AudioPlayerActivity : ViewerActivity() {
    override fun onCreateNewInstance(
        uri: Uri,
        uid: String
    ): ViewerInstance {
        return AudioPlayerInstance(uri, uid)
    }

    override fun onReady(instance: ViewerInstance, parentDir: String?) {
        val audioPlayerInstance = instance as AudioPlayerInstance
        lifecycleScope.launch {
            val siblings = withContext(Dispatchers.IO) {
                ViewerFileActions.siblingUris(
                    context = this@AudioPlayerActivity,
                    parentDir = parentDir,
                    currentUri = audioPlayerInstance.uri,
                    extensions = audioFileType.toList()
                )
            }
            if (audioPlayerInstance.playlist.size <= 1) {
                audioPlayerInstance.playlist = siblings.ifEmpty { listOf(audioPlayerInstance.uri) }
                audioPlayerInstance.parentDir = parentDir
            }
            setContent {
                FileExplorerTheme {
                    MusicPlayerScreen(
                        audioPlayerInstance = audioPlayerInstance,
                        parentDir = parentDir,
                        onClosed = { onBackPressedDispatcher.onBackPressed() }
                    )
                }
            }
        }
    }
}
