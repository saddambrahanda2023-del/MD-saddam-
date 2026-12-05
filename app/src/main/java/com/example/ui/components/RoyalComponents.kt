package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.GoldBurnished
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.GoldImperial
import com.example.ui.theme.GoldInk
import com.example.ui.theme.RoyalBlueCard
import com.example.ui.theme.RoyalBrushes
import com.example.ui.theme.RoyalIndigoGlow
import com.example.ui.theme.RoyalMidnight
import com.example.ui.theme.RoyalNavyDeep

import com.example.ui.theme.LocalRoyalPalette

@Composable
fun RoyalBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalRoyalPalette.current
    val backdropBrush = Brush.verticalGradient(
        colors = listOf(palette.backgroundTop, palette.backgroundBottom, palette.backgroundBottom),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBrush)
            .drawWithCache {
                val topRightCenter = Offset(size.width * 0.85f, size.height * 0.12f)
                val topRightRadius = (size.width * 0.72f).coerceAtLeast(1f)
                val topRightBrush = Brush.radialGradient(
                    colors = listOf(
                        palette.glowPrimary,
                        Color.Transparent,
                    ),
                    center = topRightCenter,
                    radius = topRightRadius,
                )
                val bottomLeftCenter = Offset(size.width * 0.15f, size.height * 0.82f)
                val bottomLeftRadius = (size.width * 0.65f).coerceAtLeast(1f)
                val bottomLeftBrush = Brush.radialGradient(
                    colors = listOf(
                        palette.glowGold,
                        Color.Transparent,
                    ),
                    center = bottomLeftCenter,
                    radius = bottomLeftRadius,
                )
                onDrawBehind {
                    drawCircle(
                        brush = topRightBrush,
                        center = topRightCenter,
                        radius = topRightRadius,
                    )
                    drawCircle(
                        brush = bottomLeftBrush,
                        center = bottomLeftCenter,
                        radius = bottomLeftRadius,
                    )
                }
            },
    ) {
        content()
    }
}

@Composable
fun RoyalEmblemBadge(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(RoyalNavyDeep)
            .border(
                width = 1.5.dp,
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

@Composable
fun RoyalGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = GoldInk,
            disabledContainerColor = GoldBurnished.copy(alpha = 0.35f),
            disabledContentColor = GoldInk.copy(alpha = 0.6f),
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .heightIn(min = 54.dp)
            .fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .background(
                    brush = if (enabled && !loading) {
                        RoyalBrushes.goldShimmerGradient
                    } else {
                        Brush.linearGradient(
                            listOf(
                                GoldBurnished.copy(alpha = 0.5f),
                                GoldBurnished.copy(alpha = 0.4f),
                            ),
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                )
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = GoldInk,
                    strokeWidth = 2.5.dp,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (leadingIcon != null) {
                        leadingIcon()
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = GoldInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageTogglePill(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRoyalPalette.current
    Surface(
        shape = RoundedCornerShape(50),
        color = if (palette.isDark) RoyalBlueCard.copy(alpha = 0.9f) else palette.card,
        border = BorderStroke(1.dp, RoyalBrushes.goldBorderGradient),
        modifier = modifier.testTag("language_toggle_pill"),
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppLanguage.entries.forEach { language ->
                val active = language == selectedLanguage
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (active) RoyalBrushes.goldShimmerGradient
                            else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
                        )
                        .clickable { onSelectLanguage(language) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("lang_option_${language.code}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (language == AppLanguage.ENGLISH) "EN" else "हिं",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = when {
                            active -> GoldInk
                            palette.isDark -> GoldChampagne
                            else -> palette.textPrimary
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun RoyalBrandWordmark(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val palette = LocalRoyalPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        RoyalEmblemBadge(size = if (compact) 34.dp else 42.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "SADDAM AI PRO",
            style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                brush = if (palette.isDark) RoyalBrushes.goldShimmerGradient else null,
            ),
            color = palette.goldHighlight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RoyalErrorBanner(
    message: String,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("error_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            if (retryLabel != null && onRetry != null) {
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("retry_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = GoldChampagne,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = retryLabel,
                        color = GoldChampagne,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
