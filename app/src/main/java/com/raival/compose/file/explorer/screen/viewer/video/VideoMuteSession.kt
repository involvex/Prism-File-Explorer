package com.raival.compose.file.explorer.screen.viewer.video

/**
 * Process-lifetime mute preference for the built-in video player.
 * Starts muted to match the previous default, then follows the last user choice.
 */
object VideoMuteSession {
    @Volatile
    var isMuted: Boolean = true
}
