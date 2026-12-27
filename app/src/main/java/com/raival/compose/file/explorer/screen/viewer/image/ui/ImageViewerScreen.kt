package com.raival.compose.file.explorer.screen.viewer.image.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.WidthFull
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.scale
import androidx.palette.graphics.Palette
import coil3.Image
import coil3.request.ImageRequest
import coil3.toBitmap
import com.raival.compose.file.explorer.App.Companion.globalClass
import com.raival.compose.file.explorer.App.Companion.logger
import com.raival.compose.file.explorer.R
import com.raival.compose.file.explorer.common.read
import com.raival.compose.file.explorer.common.showMsg
import com.raival.compose.file.explorer.screen.main.tab.files.misc.FileMimeType.imageFileType
import com.raival.compose.file.explorer.screen.viewer.ViewerActivity
import com.raival.compose.file.explorer.screen.viewer.ViewerFileActions
import com.raival.compose.file.explorer.screen.viewer.ViewerInstance
import com.raival.compose.file.explorer.screen.viewer.image.ImageViewerInstance
import com.raival.compose.file.explorer.screen.viewer.image.misc.ImageInfo
import com.raival.compose.file.explorer.screen.viewer.image.misc.ImageInfo.Companion.extractImageInfo
import com.raival.compose.file.explorer.screen.viewer.ui.ViewerActionsMenu
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageViewerScreen(instance: ViewerInstance, parentDir: String?) {
    val imageInstance = instance as ImageViewerInstance
    val defaultColor = MaterialTheme.colorScheme.surface
    var dominantColor by remember { mutableStateOf(defaultColor) }
    var secondaryColor by remember { mutableStateOf(defaultColor) }
    val imageBackgroundColors = arrayListOf(
        Color.Transparent,
        Color.White,
        Color.Gray,
        Color.Black
    )
    var currentImageBackgroundColorIndex by remember { mutableIntStateOf(0) }
    var imageDataAvailable by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var isError by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var showInfo by remember { mutableStateOf(false) }
    var imageInfo by remember { mutableStateOf<ImageInfo?>(null) }
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    var imageDimensions by remember { mutableStateOf("" to "") }
    var contentScale by remember { mutableStateOf(ContentScale.Fit) }
    var displayedUri by remember { mutableStateOf(imageInstance.displayedUri) }
    var siblingUris by remember { mutableStateOf(listOf(imageInstance.displayedUri)) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pagerScrollEnabled by remember { mutableStateOf(true) }
    var hasPresentedImage by remember { mutableStateOf(false) }
    val ignorePagerSync = remember { mutableStateOf(true) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localFile = remember(displayedUri, parentDir) {
        ViewerFileActions.resolveLocalFile(displayedUri, parentDir)
    }

    fun showUri(uri: Uri) {
        displayedUri = uri
        imageInstance.displayedUri = uri
        rotationAngle = 0f
        imageDimensions = "" to ""
        imageInfo = null
        isError = false
    }

    LaunchedEffect(parentDir, instance.uri) {
        val listed = withContext(Dispatchers.IO) {
            ViewerFileActions.siblingUris(
                context = context,
                parentDir = parentDir,
                currentUri = displayedUri,
                extensions = imageFileType.toList()
            )
        }
        siblingUris = listed.ifEmpty { listOf(displayedUri) }
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { siblingUris.size.coerceAtLeast(1) }
    )

    LaunchedEffect(siblingUris) {
        if (siblingUris.isEmpty()) return@LaunchedEffect
        ignorePagerSync.value = true
        val index = ViewerFileActions.indexOfCurrent(siblingUris, displayedUri, parentDir)
            .coerceIn(0, siblingUris.lastIndex)
        if (pagerState.currentPage != index) {
            pagerState.scrollToPage(index)
        }
        ignorePagerSync.value = false
    }

    LaunchedEffect(pagerState, siblingUris) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                if (ignorePagerSync.value) return@collect
                siblingUris.getOrNull(page)?.let { uri ->
                    if (displayedUri != uri) {
                        showUri(uri)
                    }
                }
            }
    }

    LaunchedEffect(displayedUri) {
        if (!hasPresentedImage) {
            isLoading = true
        }
        isError = false
        imageDataAvailable = false
        try {
            imageDataAvailable = withContext(Dispatchers.IO) {
                displayedUri.read().isNotEmpty()
            }
            isLoading = false
            hasPresentedImage = true
        } catch (e: Exception) {
            logger.logError(e)
            isError = true
            isLoading = false
        }
    }

    LaunchedEffect(imageDataAvailable, imageDimensions.first, displayedUri) {
        if (imageDataAvailable && imageDimensions.first.isNotEmpty()) {
            imageInfo = withContext(Dispatchers.IO) {
                extractImageInfo(
                    displayedUri,
                    imageDimensions.first,
                    imageDimensions.second
                )
            }
        }
    }

    fun advanceAfterDelete() {
        val remaining = siblingUris.toMutableList()
        val removeIndex = pagerState.currentPage.coerceIn(0, remaining.lastIndex.coerceAtLeast(0))
        if (remaining.isNotEmpty()) remaining.removeAt(removeIndex)
        siblingUris = remaining
        if (remaining.isEmpty()) {
            (context as? ViewerActivity)?.finish()
            return
        }
        val nextIndex = removeIndex.coerceAtMost(remaining.lastIndex)
        showUri(remaining[nextIndex])
        scope.launch { pagerState.scrollToPage(nextIndex) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        dominantColor.copy(alpha = 0.8f),
                        secondaryColor.copy(alpha = 0.8f)
                    )
                )
            )
    ) {
        when {
            isLoading && !hasPresentedImage -> LoadingState()
            isError && !hasPresentedImage -> ErrorState(onClose = {
                (context as? ViewerActivity)?.finish()
            })

            else -> {
                var image by remember(displayedUri) { mutableStateOf<Image?>(null) }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = pagerScrollEnabled && siblingUris.size > 1
                ) { page ->
                    val pageUri = siblingUris.getOrElse(page) { displayedUri }
                    val zoomableState = rememberZoomableState()
                    val imageState = rememberZoomableImageState(zoomableState)
                    val zoomFraction = zoomableState.zoomFraction ?: 0f
                    LaunchedEffect(zoomFraction, page, pagerState.currentPage) {
                        if (page == pagerState.currentPage) {
                            pagerScrollEnabled = zoomFraction <= 0.01f
                        }
                    }

                    ZoomableAsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(pageUri)
                            .listener(
                                onSuccess = { _, state ->
                                    if (pageUri == displayedUri) {
                                        image = state.image
                                        image?.let {
                                            imageDimensions = "${it.width}" to "${it.height}"
                                        }
                                    }
                                },
                                onError = { _, error ->
                                    logger.logError(error.throwable)
                                    if (pageUri == displayedUri) {
                                        isError = true
                                        isLoading = false
                                    }
                                }
                            ).build(),
                        contentDescription = null,
                        contentScale = contentScale,
                        state = imageState,
                        onClick = {
                            showControls = !showControls
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = if (pageUri == displayedUri) {
                                    rotationAngle
                                } else {
                                    0f
                                }
                            }
                            .background(imageBackgroundColors[currentImageBackgroundColorIndex])
                    )
                }

                LaunchedEffect(image) {
                    val currentImage = image ?: return@LaunchedEffect
                    val colors = withContext(Dispatchers.Default) {
                        val full = currentImage.toBitmap().copy(Bitmap.Config.ARGB_8888, false)
                        val scale = min(1f, 128f / max(full.width, full.height))
                        val small = if (scale < 1f) {
                            full.scale(
                                max(1, (full.width * scale).toInt()),
                                max(1, (full.height * scale).toInt()),
                                true
                            )
                        } else full
                        val palette = Palette.from(small).generate()
                        if (small !== full) small.recycle()
                        full.recycle()
                        palette.getDominantColor(defaultColor.toArgb()) to
                                palette.getMutedColor(defaultColor.toArgb())
                    }
                    dominantColor = Color(colors.first)
                    secondaryColor = Color(colors.second)
                }

                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)),
                    exit = fadeOut(spring(stiffness = Spring.StiffnessMedium))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(
                                TopAppBarDefaults.MediumAppBarCollapsedHeight
                                        + WindowInsets.statusBars.asPaddingValues()
                                    .calculateTopPadding()
                                        + 8.dp
                            )
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        defaultColor.copy(alpha = 0.8f),
                                        defaultColor.copy(alpha = 0.4f)
                                    )
                                )
                            )
                    )
                }

                AnimatedVisibility(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    visible = showControls,
                    enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)),
                    exit = fadeOut(spring(stiffness = Spring.StiffnessMedium))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(
                                TopAppBarDefaults.MediumAppBarCollapsedHeight
                                        + WindowInsets.statusBars.asPaddingValues()
                                    .calculateTopPadding()
                            )
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        defaultColor.copy(alpha = 0.4f),
                                        defaultColor.copy(alpha = 0.8f)
                                    )
                                )
                            )
                    )
                }

                AnimatedVisibility(
                    visible = showControls,
                    enter = slideInVertically { -it } + fadeIn(),
                    exit = slideOutVertically { -it } + fadeOut()
                ) {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = imageInfo?.name ?: stringResource(R.string.unknown),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                imageInfo?.let { info ->
                                    Text(
                                        text = "${info.size} • ${info.dimensions}",
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = {
                                (context as? ViewerActivity)?.finish()
                            }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { showInfo = true }) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            ViewerActionsMenu(
                                uri = displayedUri,
                                parentDir = parentDir
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent
                        )
                    )
                }

                AnimatedVisibility(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    visible = showControls,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    BottomControls(
                        onInvertBackgroundColors = {
                            currentImageBackgroundColorIndex =
                                (currentImageBackgroundColorIndex + 1) % imageBackgroundColors.size
                        },
                        onRotate = {
                            rotationAngle = (rotationAngle + 90f) % 360f
                        },
                        onEdit = {
                            val editIntent = Intent(Intent.ACTION_EDIT)
                            val mimeType =
                                context.contentResolver.getType(displayedUri)
                                    ?: "image/*"
                            editIntent.setDataAndType(displayedUri, mimeType)
                            editIntent.addFlags(
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                            val chooser = Intent.createChooser(
                                editIntent,
                                globalClass.getString(R.string.edit_with)
                            )
                            if (editIntent.resolveActivity(context.packageManager) != null) {
                                context.startActivity(chooser)
                            } else {
                                showMsg(context.getString(R.string.no_app_found_to_edit_this_image))
                            }
                        },
                        onContentScale = {
                            contentScale = it
                        },
                        onDelete = if (localFile != null) {
                            { showDeleteConfirm = true }
                        } else {
                            null
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }

                if (showInfo) {
                    imageInfo?.let { info ->
                        ImageInfoBottomSheet(
                            imageInfo = info,
                            onDismiss = { showInfo = false }
                        )
                    }
                }

                if (showDeleteConfirm && localFile != null) {
                    AlertDialog(
                        onDismissRequest = { showDeleteConfirm = false },
                        title = { Text(stringResource(R.string.delete_confirmation)) },
                        text = { Text(stringResource(R.string.delete_image_confirmation)) },
                        confirmButton = {
                            TextButton(onClick = {
                                showDeleteConfirm = false
                                scope.launch {
                                    val deleted = withContext(Dispatchers.IO) {
                                        ViewerFileActions.deleteLocalFile(localFile)
                                    }
                                    if (deleted) {
                                        advanceAfterDelete()
                                    } else {
                                        globalClass.showMsg(R.string.failed_to_delete_file)
                                    }
                                }
                            }) { Text(stringResource(R.string.delete)) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteConfirm = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 4.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.loading_image),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun ErrorState(onClose: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.failed_to_load_image),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.check_file_exists_and_try_again),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Default.Close, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.close))
            }
        }
    }
}

@Composable
private fun BottomControls(
    onInvertBackgroundColors: () -> Unit,
    onRotate: () -> Unit,
    onEdit: () -> Unit,
    onContentScale: (contentScale: ContentScale) -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val contentScales = arrayListOf<ContentScale>().apply {
        add(ContentScale.Fit)
        add(ContentScale.Crop)
        add(ContentScale.FillWidth)
        add(ContentScale.FillHeight)
        add(ContentScale.FillBounds)
        add(ContentScale.Inside)
    }
    var selectedContentScale by remember { mutableStateOf(contentScales[0]) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ActionButton(
            icon = Icons.Default.InvertColors,
            onClick = onInvertBackgroundColors,
            backgroundColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
        )

        ActionButton(
            icon = when (selectedContentScale) {
                ContentScale.Fit -> Icons.Default.FitScreen
                ContentScale.Crop -> Icons.Default.Crop
                ContentScale.FillWidth -> Icons.Default.WidthFull
                ContentScale.FillHeight -> Icons.Default.Height
                ContentScale.FillBounds -> Icons.Default.BorderOuter
                else -> Icons.Default.FilterCenterFocus
            },
            onClick = {
                val currentScaleIndex = contentScales.indexOf(selectedContentScale)
                selectedContentScale = contentScales[
                    if (currentScaleIndex == contentScales.lastIndex) 0
                    else currentScaleIndex + 1
                ]
                onContentScale(selectedContentScale)
            },
            backgroundColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
        )

        ActionButton(
            icon = Icons.AutoMirrored.Filled.RotateRight,
            onClick = onRotate,
            backgroundColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
        )

        ActionButton(
            icon = Icons.Default.Edit,
            onClick = onEdit,
            backgroundColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
        )

        if (onDelete != null) {
            ActionButton(
                icon = Icons.Default.Delete,
                onClick = onDelete,
                backgroundColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
            )
        }
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    backgroundColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(backgroundColor)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImageInfoBottomSheet(
    imageInfo: ImageInfo,
    onDismiss: () -> Unit
) {
    val bottomSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = bottomSheetState,
        dragHandle = {
            Surface(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(modifier = Modifier.size(width = 32.dp, height = 4.dp))
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                text = "Image Details",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            InfoRow(stringResource(R.string.name), imageInfo.name)
            InfoRow(stringResource(R.string.size), imageInfo.size)
            InfoRow(stringResource(R.string.dimensions), imageInfo.dimensions)
            InfoRow(stringResource(R.string.format), imageInfo.format)
            InfoRow(stringResource(R.string.last_modified), imageInfo.lastModified)
            InfoRow(stringResource(R.string.path), imageInfo.path)

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(2f)
        )
    }
}
