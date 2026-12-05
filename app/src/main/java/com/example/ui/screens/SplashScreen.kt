package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AppCopy
import com.example.ui.components.RoyalBackdrop
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.GoldBurnished
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.GoldImperial
import com.example.ui.theme.RoyalBlueCard
import com.example.ui.theme.RoyalBrushes
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.SilverMist
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    copy: AppCopy,
    onSplashFinished: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        delay(1800L)
        onSplashFinished()
    }

    val logoScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.78f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 220f),
        label = "logo_scale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "splash_alpha",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "royal_halo")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo_pulse",
    )
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo_alpha",
    )

    RoyalBackdrop(
        modifier = Modifier.testTag("splash_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 32.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(pulseScale),
                ) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GoldImperial.copy(alpha = 0.28f * ringAlpha),
                                Color.Transparent,
                            ),
                        ),
                        radius = size.minDimension * 0.5f,
                    )
                    drawCircle(
                        color = GoldChampagne.copy(alpha = ringAlpha * 0.65f),
                        radius = size.minDimension * 0.42f,
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                    drawCircle(
                        color = GoldBurnished.copy(alpha = ringAlpha * 0.4f),
                        radius = size.minDimension * 0.48f,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .scale(logoScale)
                        .clip(CircleShape)
                        .background(RoyalNavyDeep)
                        .border(
                            width = 2.5.dp,
                            brush = RoyalBrushes.goldShimmerGradient,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_app_icon_fg_1796289975680),
                        contentDescription = stringResource(id = R.string.cd_brand_emblem),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = copy.brandTitle,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    brush = RoyalBrushes.goldShimmerGradient,
                ),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = copy.splashTagline,
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMist,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(44.dp))

            LinearProgressIndicator(
                modifier = Modifier
                    .width(180.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50)),
                color = GoldImperial,
                trackColor = RoyalBlueCard,
                strokeCap = StrokeCap.Round,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = copy.splashInitializing,
                style = MaterialTheme.typography.labelSmall,
                color = GoldChampagne.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
        }
    }
}
