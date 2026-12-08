package com.example.multiviewsports

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Sd
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

data class MatchChannel(
    val id: Int,
    val shortTitle: String,
    val fullTitle: String,
    val streamUrl: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF090D16)
                ) {
                    AdvancedMultiViewScreen()
                }
            }
        }
    }
}

@Composable
fun AdvancedMultiViewScreen() {
    val context = LocalContext.current
    val activity = context as? Activity

    val matches = remember {
        listOf(
            MatchChannel(1, "ريال مدريد × بايرن", "ريال مدريد × بايرن ميونخ - القمة", "https://mux.dev"),
            MatchChannel(2, "السيتي × إنتر", "مانشستر سيتي × إنتر ميلان", "https://apple.com"),
            MatchChannel(3, "برشلونة × باريس", "برشلونة × باريس سان جيرمان", "https://mux.dev"),
            MatchChannel(4, "أرسنال × ليفربول", "أرسنال × ليفربول", "https://apple.com")
        )
    }

    var expandedMatchId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(expandedMatchId) {
        activity?.let { act ->
            val windowInsetsController = WindowCompat.getInsetsController(act.window, act.window.decorView)
            if (expandedMatchId != null) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
                windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler(enabled = expandedMatchId != null) {
        expandedMatchId = null
    }

    if (expandedMatchId == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF131B2E))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "بث دوري الأبطال المباشر",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Badge(containerColor = Color(0xFFEF4444)) {
                    Text("LIVE • 4 شاشات", color = Color.White, modifier = Modifier.padding(4.dp))
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(matches, key = { it.id }) { match ->
                    SmartMatchPlayer(
                        match = match,
                        isExpanded = false,
                        allMatches = matches,
                        onSelectMatch = { expandedMatchId = it },
                        onBackToGrid = { expandedMatchId = null }
                    )
                }
            }
        }
    } else {
        val currentMatch = matches.first { it.id == expandedMatchId }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            SmartMatchPlayer(
                match = currentMatch,
                isExpanded = true,
                allMatches = matches,
                onSelectMatch = { expandedMatchId = it },
                onBackToGrid = { expandedMatchId = null }
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun SmartMatchPlayer(
    match: MatchChannel,
    isExpanded: Boolean,
    allMatches: List<MatchChannel>,
    onSelectMatch: (Int) -> Unit,
    onBackToGrid: () -> Unit
) {
    val context = LocalContext.current
    var showOverlayControls by remember { mutableStateOf(true) }
    val trackSelector = remember { DefaultTrackSelector(context) }

    val exoPlayer = remember(match.streamUrl) {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(match.streamUrl))
                prepare()
                playWhenReady = true
            }
    }

    LaunchedEffect(isExpanded, match.id) {
        val currentUri = exoPlayer.currentMediaItem?.localConfiguration?.uri.toString()
        if (currentUri != match.streamUrl) {
            exoPlayer.setMediaItem(MediaItem.fromUri(match.streamUrl))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }

        exoPlayer.volume = if (isExpanded) 1f else 0f

        val parametersBuilder = trackSelector.buildUponParameters()
        if (isExpanded) {
            parametersBuilder.clearVideoSizeConstraints()
        } else {
            parametersBuilder.setMaxVideoSize(640, 360)
        }
        trackSelector.setParameters(parametersBuilder)
    }

    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isExpanded) Modifier.fillMaxSize() else Modifier.aspectRatio(16f / 9f))
            .clip(if (isExpanded) RoundedCornerShape(0.dp) else RoundedCornerShape(12.dp))
            .background(Color.Black)
            .then(
                if (!isExpanded) Modifier.border(1.dp, Color(0xFF2A3650), RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable {
                if (!isExpanded) {
                    onSelectMatch(match.id)
                } else {
                    showOverlayControls = !showOverlayControls
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = if (isExpanded) AspectRatioFrameLayout.RESIZE_MODE_FIT else AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.resizeMode = if (isExpanded) AspectRatioFrameLayout.RESIZE_MODE_FIT else AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            },
            modifier = Modifier.fillMaxSize()
        )

        if (!isExpanded) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = match.shortTitle,
                    color = Color.White,
