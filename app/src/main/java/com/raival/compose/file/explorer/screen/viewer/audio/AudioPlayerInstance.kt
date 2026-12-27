package com.raival.compose.file.explorer.screen.viewer.audio

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C.TIME_UNSET
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.raival.compose.file.explorer.App.Companion.globalClass
import com.raival.compose.file.explorer.App.Companion.logger
import com.raival.compose.file.explorer.R
import com.raival.compose.file.explorer.common.isNot
import com.raival.compose.file.explorer.screen.viewer.ViewerFileActions
import com.raival.compose.file.explorer.screen.viewer.ViewerInstance
import com.raival.compose.file.explorer.screen.viewer.audio.model.AudioMetadata
import com.raival.compose.file.explorer.screen.viewer.audio.model.AudioPlayerColorScheme
import com.raival.compose.file.explorer.screen.viewer.audio.model.PlayerState
import com.raival.compose.file.explorer.screen.viewer.audio.ui.extractColorsFromBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AudioPlayerInstance(
    override val uri: Uri,
    override val id: String
) : ViewerInstance {
    private val _playerState = MutableStateFlow(PlayerState())
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private val _metadata = MutableStateFlow(AudioMetadata())
    val metadata: StateFlow<AudioMetadata> = _metadata.asStateFlow()

    private val _isEqualizerVisible = MutableStateFlow(false)
    val isEqualizerVisible: StateFlow<Boolean> = _isEqualizerVisible.asStateFlow()

    private val _isVolumeVisible = MutableStateFlow(false)
    val isVolumeVisible: StateFlow<Boolean> = _isVolumeVisible.asStateFlow()

    private val _colorScheme = MutableStateFlow(AudioPlayerColorScheme())
    val audioPlayerColorScheme: StateFlow<AudioPlayerColorScheme> = _colorScheme.asStateFlow()

    private val _currentUri = MutableStateFlow(uri)
    val currentUri: StateFlow<Uri> = _currentUri.asStateFlow()

    var playlist: List<Uri> = listOf(uri)
    var parentDir: String? = null

    private var exoPlayer: ExoPlayer? = null
    private var positionTrackingJob: Job? = null
    private var appContext: Context? = null
    private val instanceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    @OptIn(UnstableApi::class)
    suspend fun initializePlayer(context: Context, uri: Uri) {
        // Recomposition on rotation re-executes the caller; never build a second
        // player while one is already owned by this instance.
        if (exoPlayer != null) return
        appContext = context.applicationContext
        val items = playlist.ifEmpty { listOf(uri) }
        val startIndex = ViewerFileActions
            .indexOfCurrent(items, uri, parentDir)
            .coerceIn(0, (items.size - 1).coerceAtLeast(0))
        withContext(Dispatchers.Main) {
            exoPlayer = ExoPlayer.Builder(context).build().apply {
                val mediaItems = items.map { itemUri ->
                    MediaItem.Builder().setUri(itemUri).build()
                }
                setMediaItems(mediaItems, startIndex, 0L)
                prepare()

                addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _playerState.update {
                            it.copy(isPlaying = isPlaying)
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        _playerState.update {
                            it.copy(
                                isLoading = playbackState == Player.STATE_BUFFERING
                            )
                        }

                        if (playbackState == Player.STATE_READY) {
                            _playerState.update {
                                it.copy(
                                    duration = duration
                                )
                            }
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val nextUri = mediaItem?.localConfiguration?.uri ?: return
                        _currentUri.value = nextUri
                        instanceScope.launch {
                            extractMetadata(context, nextUri)
                        }
                    }
                })
            }
        }

        extractMetadata(context, items.getOrElse(startIndex) { uri })
        _currentUri.value = items.getOrElse(startIndex) { uri }
        startPositionTracking()
    }

    fun setDefaultColorScheme(colorScheme: AudioPlayerColorScheme) {
        _colorScheme.value = colorScheme
    }

    private suspend fun extractMetadata(context: Context, uri: Uri) {
        withContext(Dispatchers.IO) {
            try {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)

                val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?: globalClass.getString(R.string.unknown_title)
                val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?: globalClass.getString(R.string.unknown_artist)
                val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?: globalClass.getString(R.string.unknown_album)
                val durationStr =
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                val duration = durationStr?.toLongOrNull() ?: 0L

                val albumArtData = retriever.embeddedPicture
                val albumArt = albumArtData?.let { data ->
                    BitmapFactory.decodeByteArray(data, 0, data.size)
                }

                val metadata = AudioMetadata(
                    title = title,
                    artist = artist,
                    album = album,
                    duration = duration,
                    albumArt = albumArt
                )

                _metadata.value = metadata

                albumArt?.let { bitmap ->
                    val colorScheme = extractColorsFromBitmap(bitmap, _colorScheme.value)
                    _colorScheme.value = colorScheme
                }

                retriever.release()
            } catch (e: Exception) {
                logger.logError(e)
                _metadata.value = AudioMetadata(
                    title = uri.lastPathSegment ?: globalClass.getString(R.string.unknown_title)
                )
            }
        }
    }

    private fun startPositionTracking() {
        positionTrackingJob?.cancel()
        positionTrackingJob = instanceScope.launch {
            while (isActive) {
                exoPlayer?.let { player ->
                    _playerState.update {
                        it.copy(
                            currentPosition = player.currentPosition,
                            duration = player.duration.takeIf { it isNot TIME_UNSET } ?: 0L
                        )
                    }
                }
                delay(100)
            }
        }
    }

    fun playPause() {
        exoPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
            } else {
                player.play()
            }
        }
    }

    fun seekTo(position: Long) {
        exoPlayer?.seekTo(position)
    }

    fun skipNext() {
        exoPlayer?.let { player ->
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
            }
        }
    }

    fun skipPrevious() {
        exoPlayer?.let { player ->
            if (player.currentPosition > 3000L || !player.hasPreviousMediaItem()) {
                player.seekTo(0)
            } else {
                player.seekToPreviousMediaItem()
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer?.setPlaybackSpeed(speed)
        _playerState.update { it.copy(playbackSpeed = speed) }
    }

    fun toggleRepeatMode() {
        val newMode = when (_playerState.value.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
        exoPlayer?.repeatMode = newMode
        _playerState.update { it.copy(repeatMode = newMode) }
    }

    fun setVolume(volume: Float) {
        exoPlayer?.volume = volume
        _playerState.update { it.copy(volume = volume) }
    }

    fun toggleEqualizer() {
        _isEqualizerVisible.value = !_isEqualizerVisible.value
    }

    fun toggleVolume() {
        _isVolumeVisible.value = !_isVolumeVisible.value
    }

    override fun onClose() {
        instanceScope.cancel()
        positionTrackingJob = null
        exoPlayer?.release()
        exoPlayer = null
        appContext = null
    }
}
