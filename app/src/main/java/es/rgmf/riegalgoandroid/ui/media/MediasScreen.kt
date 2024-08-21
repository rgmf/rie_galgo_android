package es.rgmf.riegalgoandroid.ui.media;

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import es.rgmf.riegalgoandroid.R
import es.rgmf.riegalgoandroid.model.Media
import es.rgmf.riegalgoandroid.model.MediaType
import es.rgmf.riegalgoandroid.network.dataUrl
import es.rgmf.riegalgoandroid.ui.PreferencesViewModel
import kotlin.collections.indexOfFirst

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediasScreen(
    startId: Int,
    medias: List<Media>,
    modifier: Modifier = Modifier
) {
    val prefsViewModel: PreferencesViewModel = viewModel(factory = PreferencesViewModel.Factory)
    val token by prefsViewModel.tokenFlow.collectAsState(initial = "")
    val initialPage = remember(medias, startId) {
        medias.indexOfFirst { it.id == startId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        pageCount = { medias.size },
        initialPage = initialPage
    )

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
    ) {
        if (token.isNotEmpty() && medias.isNotEmpty()) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = scale <= 1.01f, // Evita pasar de página mientras hay zoom
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(containerSize) {
                        detectTransformGestures(panZoomLock = false) { centroid, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            val scaleFactor = if (scale != 0f) newScale / scale else 1f

                            if (newScale <= 1f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                val center = Offset(
                                    x = containerSize.width / 2f,
                                    y = containerSize.height / 2f
                                )
                                // Mantiene el punto del gesto (centroid) anclado al escalar
                                val adjustedOffset = offset + pan -
                                        (centroid - center - offset) * (scaleFactor - 1f)

                                val maxX = ((containerSize.width * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                                val maxY = ((containerSize.height * (newScale - 1f)) / 2f).coerceAtLeast(0f)

                                scale = newScale
                                offset = Offset(
                                    x = adjustedOffset.x.coerceIn(-maxX, maxX),
                                    y = adjustedOffset.y.coerceIn(-maxY, maxY)
                                )
                            }
                        }
                    }
            ) { page ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                ) {
                    when (medias[page].mediaType.type) {
                        MediaType.IMAGE.type ->
                            AsyncImage(
                                model = ImageRequest
                                    .Builder(context = LocalContext.current)
                                    .data(dataUrl(medias[page].id.toString()))
                                    .addHeader("Authorization", "Bearer $token")
                                    .crossfade(true)
                                    .build(),
                                error = painterResource(R.drawable.ic_broken_image),
                                placeholder = painterResource(R.drawable.loading_img),
                                contentDescription = stringResource(R.string.media_data_content_description),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )

                        MediaType.VIDEO.type ->
                            VideoPlayer(
                                context = LocalContext.current,
                                token = token,
                                videoUri = Uri.parse(dataUrl(medias[page].id.toString())),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            )

                        MediaType.UNKNOWN.type ->
                            Image(
                                painter = painterResource(R.drawable.ic_broken_image),
                                contentDescription = stringResource(R.string.loading),
                                modifier = Modifier.fillMaxWidth()
                            )
                    }
                }
            }
        } else {
            Image(
                painter = painterResource(R.drawable.loading_img),
                contentDescription = stringResource(R.string.loading),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@SuppressLint("UnsafeOptInUsageError")
fun createHttpDataSourceFactory(appName: String, token: String): HttpDataSource.Factory {
    return DefaultHttpDataSource.Factory()
        .setUserAgent(appName)
        .setAllowCrossProtocolRedirects(true)
        .setDefaultRequestProperties(mapOf("Authorization" to "Bearer $token"))
}

@SuppressLint("UnsafeOptInUsageError")
@Composable
fun VideoPlayer(
    context: Context,
    token: String,
    videoUri: Uri,
    modifier: Modifier = Modifier
) {
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            val dataSourceFactory = createHttpDataSourceFactory(
                context.getString(R.string.app_name),
                token
            )

            val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory)
            .createMediaSource(MediaItem.fromUri(videoUri))

            setMediaSource(mediaSource)

            prepare()
        }
    }

    AndroidView(
        factory = {
            PlayerView(context).apply {
                player = exoPlayer
                useController = true
            }
        },
        modifier = modifier
    )

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }
}