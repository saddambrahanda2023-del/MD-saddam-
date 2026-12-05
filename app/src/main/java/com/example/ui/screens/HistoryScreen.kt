package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppCopy
import com.example.core.AppLanguage
import com.example.data.ChatSession
import com.example.data.UiState
import com.example.ui.components.RoyalErrorBanner
import com.example.ui.components.RoyalGoldButton
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.GoldImperial
import com.example.ui.theme.GoldInk
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.RoyalBlueCard
import com.example.ui.theme.RoyalBlueSurface
import com.example.ui.theme.RoyalBrushes
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SubtleRoyalBorder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Filters chat history sessions by title, last message preview, or language code/name while
 * preserving the repository's newest-first ordering.
 */
internal fun filterChatHistory(
    sessions: List<ChatSession>,
    query: String,
): List<ChatSession> {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty()) return sessions
    return sessions.filter { session ->
        session.title.contains(cleanQuery, ignoreCase = true) ||
            session.lastMessagePreview.contains(cleanQuery, ignoreCase = true) ||
            session.language.equals(cleanQuery, ignoreCase = true) ||
            (session.language == "hi" && ("hindi".contains(cleanQuery, ignoreCase = true) || "हिंदी".contains(cleanQuery))) ||
            (session.language == "en" && "english".contains(cleanQuery, ignoreCase = true))
    }
}

/**
 * Formats conversation dates and timestamps clearly in English or Hindi:
 * "Today • 2:45 PM", "Yesterday • 9:15 PM", or "04 Dec • 2:45 PM".
 */
internal fun formatHistoryDateTime(
    timestampMillis: Long?,
    language: AppLanguage,
    nowMillis: Long = System.currentTimeMillis(),
    locale: Locale = language.toLocale(),
): String {
    if (timestampMillis == null || timestampMillis <= 0L) {
        return if (language == AppLanguage.HINDI) "अभी" else "Just now"
    }
    val timeFormatter = SimpleDateFormat("h:mm a", locale)
    val timePart = timeFormatter.format(Date(timestampMillis))

    val targetCal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val yesterdayCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, -1)
    }

    val sameYearToday = targetCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
        targetCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
    val sameYearYesterday = targetCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
        targetCal.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR)

    return when {
        sameYearToday -> {
            val todayLabel = if (language == AppLanguage.HINDI) "आज" else "Today"
            "$todayLabel • $timePart"
        }

        sameYearYesterday -> {
            val yesterdayLabel = if (language == AppLanguage.HINDI) "कल" else "Yesterday"
            "$yesterdayLabel • $timePart"
        }

        else -> {
            val dateFormatter = SimpleDateFormat("dd MMM", locale)
            "${dateFormatter.format(Date(timestampMillis))} • $timePart"
        }
    }
}

@Composable
fun HistoryScreen(
    copy: AppCopy,
    chatsState: UiState<List<ChatSession>>,
    activeChatId: String?,
    onSelectChat: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onStartNewChat: () -> Unit,
    onRenameChat: (chatId: String, newTitle: String) -> Unit = { _, _ -> },
    selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    onClearAllHistory: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showClearAllDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteChat by remember { mutableStateOf<ChatSession?>(null) }
    var pendingRenameChat by remember { mutableStateOf<ChatSession?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("history_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (chatsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldImperial)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    RoyalErrorBanner(message = chatsState.message)
                }
            }

            is UiState.Success -> {
                val allChats = chatsState.data
                val filteredChats = remember(allChats, searchQuery) {
                    filterChatHistory(allChats, searchQuery)
                }

                if (allChats.isEmpty()) {
                    EmptyHistoryState(
                        copy = copy,
                        onStartNewChat = onStartNewChat,
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                    ) {
                        item(key = "history_header") {
                            HistoryHeaderRow(
                                copy = copy,
                                totalCount = allChats.size,
                                onStartNewChat = onStartNewChat,
                                onRequestClearAll = { showClearAllDialog = true },
                            )
                        }

                        item(key = "history_search_bar") {
                            HistorySearchField(
                                query = searchQuery,
                                placeholder = copy.historySearchPlaceholder,
                                onQueryChange = { searchQuery = it },
                            )
                        }

                        if (filteredChats.isEmpty()) {
                            item(key = "history_no_results") {
                                NoSearchResultsCard(
                                    copy = copy,
                                    onClearSearch = { searchQuery = "" },
                                )
                            }
                        } else {
                            items(filteredChats, key = { it.id }) { session ->
                                HistorySessionCard(
                                    session = session,
                                    copy = copy,
                                    selectedLanguage = selectedLanguage,
                                    isSelected = session.id == activeChatId,
                                    onClick = { onSelectChat(session.id) },
                                    onRequestRename = {
                                        renameDraft = session.title
                                        pendingRenameChat = session
                                    },
                                    onRequestDelete = { pendingDeleteChat = session },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            containerColor = RoyalBlueSurface,
            titleContentColor = GoldChampagne,
            textContentColor = IvoryWhite,
            title = {
                Text(
                    text = copy.historyClearAllDialogTitle,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = copy.historyClearAllDialogBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMist,
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearAllDialog = false },
                    modifier = Modifier.testTag("clear_all_history_cancel"),
                ) {
                    Text(text = copy.cancelAction, color = SilverMist)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllDialog = false
                        searchQuery = ""
                        onClearAllHistory()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorCrimson),
                    modifier = Modifier.testTag("clear_all_history_confirm"),
                ) {
                    Text(text = copy.historyClearAllConfirm)
                }
            },
            modifier = Modifier.testTag("clear_all_history_dialog"),
        )
    }

    val chatToDelete = pendingDeleteChat
    if (chatToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteChat = null },
            containerColor = RoyalBlueSurface,
            titleContentColor = GoldChampagne,
            textContentColor = IvoryWhite,
            title = {
                Text(
                    text = copy.historyDeleteDialogTitle,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = copy.historyDeleteDialogBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMist,
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteChat = null },
                    modifier = Modifier.testTag("delete_chat_cancel"),
                ) {
                    Text(text = copy.cancelAction, color = SilverMist)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val idToDelete = chatToDelete.id
                        pendingDeleteChat = null
                        onDeleteChat(idToDelete)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorCrimson),
                    modifier = Modifier.testTag("delete_chat_confirm"),
                ) {
                    Text(text = copy.historyDeleteConfirm)
                }
            },
            modifier = Modifier.testTag("delete_chat_dialog"),
        )
    }

    val chatToRename = pendingRenameChat
    if (chatToRename != null) {
        AlertDialog(
            onDismissRequest = { pendingRenameChat = null },
            containerColor = RoyalBlueSurface,
            titleContentColor = GoldChampagne,
            textContentColor = IvoryWhite,
            title = {
                Text(
                    text = copy.renameChatDialogTitle,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { if (it.length <= 120) renameDraft = it },
                    label = { Text(copy.renameChatFieldLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldImperial,
                        unfocusedBorderColor = SubtleRoyalBorder,
                        focusedLabelColor = GoldChampagne,
                        unfocusedLabelColor = SilverMist,
                        focusedTextColor = IvoryWhite,
                        unfocusedTextColor = IvoryWhite,
                        cursorColor = GoldImperial,
                        focusedContainerColor = RoyalBlueCard.copy(alpha = 0.7f),
                        unfocusedContainerColor = RoyalBlueCard.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_chat_input"),
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRenameChat = null },
                    modifier = Modifier.testTag("rename_chat_cancel"),
                ) {
                    Text(text = copy.cancelAction, color = SilverMist)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = renameDraft.trim().isNotEmpty(),
                    onClick = {
                        val idToRename = chatToRename.id
                        val trimmed = renameDraft.trim()
                        pendingRenameChat = null
                        onRenameChat(idToRename, trimmed)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = GoldImperial),
                    modifier = Modifier.testTag("rename_chat_confirm"),
                ) {
                    Text(text = copy.renameChatSaveAction, fontWeight = FontWeight.Bold)
                }
            },
            modifier = Modifier.testTag("rename_chat_dialog"),
        )
    }
}

@Composable
private fun HistoryHeaderRow(
    copy: AppCopy,
    totalCount: Int,
    onStartNewChat: () -> Unit,
    onRequestClearAll: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = copy.historyTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldChampagne,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = RoyalSapphire.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, GoldImperial.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "$totalCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldChampagne,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RoyalNavyDeep,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(RoyalBrushes.goldShimmerGradient)
                    .clickable(onClick = onStartNewChat)
                    .testTag("history_new_chat_button"),
            ) {
                Row(
                    modifier = Modifier
                        .background(RoyalBrushes.goldShimmerGradient)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddComment,
                        contentDescription = null,
                        tint = GoldInk,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = copy.newChat,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = GoldInk,
                        maxLines = 1,
                    )
                }
            }

            OutlinedButton(
                onClick = onRequestClearAll,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorCrimson),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("history_clear_all_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = stringResource(id = R.string.cd_clear_all_history),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = copy.historyClearAllAction,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HistorySearchField(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = { if (it.length <= 120) onQueryChange(it) },
        placeholder = {
            Text(
                text = placeholder,
                color = SilverMist.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(id = R.string.cd_search_history),
                tint = GoldImperial,
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("history_search_clear_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.cd_clear_search),
                        tint = GoldChampagne,
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldImperial,
            unfocusedBorderColor = SubtleRoyalBorder,
            focusedContainerColor = RoyalBlueSurface.copy(alpha = 0.92f),
            unfocusedContainerColor = RoyalBlueSurface.copy(alpha = 0.8f),
            focusedTextColor = IvoryWhite,
            unfocusedTextColor = IvoryWhite,
            cursorColor = GoldImperial,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_search_input"),
    )
}

@Composable
private fun HistorySessionCard(
    session: ChatSession,
    copy: AppCopy,
    selectedLanguage: AppLanguage,
    isSelected: Boolean,
    onClick: () -> Unit,
    onRequestRename: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val timestampMillis = session.updatedAt?.toDate()?.time ?: session.createdAt?.toDate()?.time
    val formattedDate = remember(timestampMillis, selectedLanguage) {
        formatHistoryDateTime(
            timestampMillis = timestampMillis,
            language = selectedLanguage,
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) RoyalSapphire.copy(alpha = 0.9f) else RoyalBlueCard.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) GoldImperial else SubtleRoyalBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("history_chat_card_${session.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) RoyalNavyDeep else RoyalBlueSurface)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        brush = RoyalBrushes.goldBorderGradient,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.AutoAwesome else Icons.Rounded.Forum,
                    contentDescription = null,
                    tint = GoldImperial,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = session.title.ifBlank { copy.newChat },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isSelected) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GoldImperial.copy(alpha = 0.22f),
                            border = BorderStroke(0.8.dp, GoldImperial),
                        ) {
                            Text(
                                text = copy.historyActiveBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldChampagne,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = session.lastMessagePreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverMist,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(7.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = RoyalNavyDeep.copy(alpha = 0.72f),
                    ) {
                        Text(
                            text = if (session.language == "hi") "हिन्दी" else "EN",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldChampagne,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = GoldChampagne.copy(alpha = 0.78f),
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "$formattedDate • ${session.messageCount} ${copy.messagesSuffix}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMist.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onRequestRename,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("rename_chat_${session.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(id = R.string.cd_rename_chat),
                    tint = GoldChampagne,
                )
            }

            IconButton(
                onClick = onRequestDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_chat_${session.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(id = R.string.cd_delete_chat),
                    tint = SilverMist,
                )
            }
        }
    }
}

@Composable
private fun EmptyHistoryState(
    copy: AppCopy,
    onStartNewChat: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 460.dp)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(RoyalBlueCard)
                .border(1.5.dp, RoyalBrushes.goldBorderGradient, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Forum,
                contentDescription = null,
                tint = GoldImperial,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = copy.historyEmptyTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = GoldChampagne,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = copy.historyEmptyBody,
            style = MaterialTheme.typography.bodyMedium,
            color = SilverMist,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(22.dp))
        RoyalGoldButton(
            text = copy.historyStartChat,
            onClick = onStartNewChat,
            modifier = Modifier.testTag("history_start_chat_button"),
        )
    }
}

@Composable
private fun NoSearchResultsCard(
    copy: AppCopy,
    onClearSearch: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = RoyalBlueSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, SubtleRoyalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("history_no_results_card"),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = GoldImperial,
                modifier = Modifier.size(30.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = copy.historyNoResultsTitle,
                style = MaterialTheme.typography.titleMedium,
                color = GoldChampagne,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = copy.historyNoResultsBody,
                style = MaterialTheme.typography.bodySmall,
                color = SilverMist,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onClearSearch,
                border = BorderStroke(1.dp, GoldImperial),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldChampagne),
                modifier = Modifier.testTag("history_clear_search_action"),
            ) {
                Text(text = copy.historyClearSearchAction)
            }
        }
    }
}
