package com.pretair.launcher.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.pretair.launcher.ui.theme.LocalPretairAppearance
import java.io.File

private object WallpaperImageLoaderHolder {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: ImageLoader.Builder(context.applicationContext)
                .components {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        add(ImageDecoderDecoder.Factory())
                    } else {
                        add(GifDecoder.Factory())
                    }
                }
                .crossfade(true)
                .build()
                .also { instance = it }
        }
    }
}

@Composable
fun WallpaperBackdropLayer(
    wallpaperPath: String?,
    wallpaperDim: Float,
    modifier: Modifier = Modifier
) {
    val appearance = LocalPretairAppearance.current
    val context = LocalContext.current
    val imageLoader = remember(context) { WallpaperImageLoaderHolder.get(context) }

    val wallpaperFile = remember(wallpaperPath) {
        wallpaperPath?.let { File(it) }?.takeIf { it.exists() }
    }
    val isVideoWallpaper = remember(wallpaperFile) {
        val ext = wallpaperFile?.extension?.lowercase().orEmpty()
        ext in setOf("mp4", "webm", "mkv", "mov", "m4v", "3gp")
    }

    Box(
        modifier = modifier
            .background(appearance.tonalBackground)
    ) {
        if (wallpaperFile != null) {
            if (isVideoWallpaper) {
                ExoMutedVideoWallpaper(
                    videoFile = wallpaperFile,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(wallpaperFile)
                        .crossfade(true)
                        .build(),
                    imageLoader = imageLoader,
                    contentDescription = "Wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = wallpaperDim.coerceIn(0f, 0.85f)))
            )
        } else {
            val infiniteTransition = rememberInfiniteTransition(label = "ambientShimmer")
            val phase1 by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 14_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "shimmerPhase1"
            )
            val phase2 by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 19_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "shimmerPhase2"
            )

            val primaryAlpha = if (appearance.isLiquidGlass) 0.34f else 0.16f
            val secondaryAlpha = if (appearance.isLiquidGlass) 0.24f else 0.10f
            val tertiaryAlpha = if (appearance.isLiquidGlass) 0.18f else 0.06f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                appearance.accent.copy(alpha = primaryAlpha + 0.04f * phase1),
                                Color.Transparent
                            ),
                            center = Offset(180f + 420f * phase1, 60f + 180f * phase2),
                            radius = 960f
                        )
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                appearance.accentBright.copy(alpha = secondaryAlpha + 0.03f * (1f - phase2)),
                                Color.Transparent
                            ),
                            center = Offset(1140f - 360f * phase2, 660f - 220f * phase1),
                            radius = 860f
                        )
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                appearance.accent.copy(alpha = tertiaryAlpha),
                                Color.Transparent
                            ),
                            center = Offset(640f + 220f * (phase1 - 0.5f), 380f + 160f * (phase2 - 0.5f)),
                            radius = 700f
                        )
                    )
            )
        }
    }
}

/**
 * Hardware-accelerated seamless looping muted video wallpaper powered by Media3 ExoPlayer.
 */
@Composable
private fun ExoMutedVideoWallpaper(
    videoFile: File,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val exoPlayer = remember(videoFile.absolutePath) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            playWhenReady = true
            setMediaItem(MediaItem.fromUri(Uri.fromFile(videoFile)))
            prepare()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    fun applyCenterCrop(textureView: TextureView, videoWidth: Int, videoHeight: Int) {
        val viewWidth = textureView.width.toFloat()
        val viewHeight = textureView.height.toFloat()
        if (viewWidth <= 0f || viewHeight <= 0f || videoWidth <= 0 || videoHeight <= 0) return

        val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
        val viewRatio = viewWidth / viewHeight
        val scaleX: Float
        val scaleY: Float
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        }
        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
        textureView.setTransform(matrix)
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                val tv = this
                val videoSizeListener = object : Player.Listener {
                    override fun onVideoSizeChanged(videoSize: VideoSize) {
                        applyCenterCrop(tv, videoSize.width, videoSize.height)
                    }
                }
                exoPlayer.addListener(videoSizeListener)

                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    private var localSurface: Surface? = null

                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                        val surface = Surface(st)
                        localSurface = surface
                        exoPlayer.setVideoSurface(surface)
                        val vs = exoPlayer.videoSize
                        applyCenterCrop(tv, vs.width, vs.height)
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                        val vs = exoPlayer.videoSize
                        applyCenterCrop(tv, vs.width, vs.height)
                    }

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        exoPlayer.clearVideoSurface(localSurface)
                        localSurface?.release()
                        localSurface = null
                        exoPlayer.removeListener(videoSizeListener)
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        }
    )
}
