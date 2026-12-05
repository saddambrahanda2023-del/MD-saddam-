package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiToolType
import com.example.core.AiToolCardCopy
import com.example.core.AiToolsCopy
import com.example.ui.theme.GoldInk
import com.example.ui.theme.LocalRoyalPalette
import com.example.ui.theme.RoyalBrushes

internal fun iconForAiTool(tool: AiToolType): ImageVector = when (tool) {
    AiToolType.WRITING -> Icons.Rounded.EditNote
    AiToolType.STUDY -> Icons.Rounded.School
    AiToolType.TRANSLATOR -> Icons.Rounded.Translate
    AiToolType.IMAGE_UNDERSTANDING -> Icons.Rounded.ImageSearch
    AiToolType.SUMMARIZER -> Icons.Rounded.Summarize
}

@Composable
fun AiToolsDashboardScreen(
    toolsCopy: AiToolsCopy,
    onOpenTool: (AiToolType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRoyalPalette.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("ai_tools_dashboard"),
    ) {
        val useTwoColumns = maxWidth >= 620.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 880.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Header Banner
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surface.copy(alpha = if (palette.isDark) 0.94f else 0.98f),
                    border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.6f)),
                    shadowElevation = if (palette.isDark) 0.dp else 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(RoyalBrushes.goldShimmerGradient),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = GoldInk,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = toolsCopy.dashboardTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.goldHighlight,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = toolsCopy.dashboardSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }

                // Individual Tool Cards (Adaptive 1 or 2 columns)
                if (useTwoColumns) {
                    val rows = toolsCopy.cards.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            pair.forEach { card ->
                                AiToolDashboardCard(
                                    card = card,
                                    openLabel = toolsCopy.openToolAction,
                                    onClick = { onOpenTool(card.tool) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    toolsCopy.cards.forEach { card ->
                        AiToolDashboardCard(
                            card = card,
                            openLabel = toolsCopy.openToolAction,
                            onClick = { onOpenTool(card.tool) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiToolDashboardCard(
    card: AiToolCardCopy,
    openLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRoyalPalette.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.surface.copy(alpha = if (palette.isDark) 0.94f else 0.98f),
        border = BorderStroke(1.dp, palette.borderSubtle),
        shadowElevation = if (palette.isDark) 0.dp else 2.dp,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("tool_card_${card.tool.id}"),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.goldAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = iconForAiTool(card.tool),
                        contentDescription = card.title,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(25.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.goldAccent.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = card.badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.goldAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.card),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = openLabel,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = card.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                card.highlights.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.card.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, palette.borderSubtle.copy(alpha = 0.8f)),
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.goldHighlight,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
