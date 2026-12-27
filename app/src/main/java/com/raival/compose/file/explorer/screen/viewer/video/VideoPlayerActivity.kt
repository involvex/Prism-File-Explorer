package com.raival.compose.file.explorer.screen.viewer.video

import android.net.Uri
import android.view.KeyEvent
import androidx.activity.compose.setContent
import com.raival.compose.file.explorer.screen.viewer.ViewerActivity
import com.raival.compose.file.explorer.screen.viewer.ViewerInstance
import com.raival.compose.file.explorer.screen.viewer.video.ui.VideoPlayerScreen
import com.raival.compose.file.explorer.theme.FileExplorerTheme

class VideoPlayerActivity : ViewerActivity() {
    private var videoPlayerInstance: VideoPlayerInstance? = null
    private var parentDir: String? = null

    override fun onCreateNewInstance(
        uri: Uri,
        uid: String
    ): ViewerInstance {
        return VideoPlayerInstance(uri, uid)
    }

    override fun onReady(instance: ViewerInstance, parentDir: String?) {
        val videoPlayerInstance = instance as VideoPlayerInstance
        this.videoPlayerInstance = videoPlayerInstance
        this.parentDir = parentDir
        setContent {
            FileExplorerTheme {
                VideoPlayerScreen(
                    videoUri = videoPlayerInstance.uri,
                    videoPlayerInstance = videoPlayerInstance,
                    parentDir = parentDir,
                    onBackPressed = { finish() }
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            videoPlayerInstance?.unmute() ?: run { VideoMuteSession.isMuted = false }
        }
        return super.onKeyDown(keyCode, event)
    }
}
