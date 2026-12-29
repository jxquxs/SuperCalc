package com.supercalc.app.ui.screens

import com.supercalc.app.ui.components.MathText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supercalc.app.core.export.ExportManager
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.data.local.HistoryEntity
import com.supercalc.app.ui.components.GlassCard
import com.supercalc.app.ui.components.UltraChip
import com.supercalc.app.ui.components.UltraDialog
import com.supercalc.app.ui.components.UltraEmptyState
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.MonoFontFamily
import java.util.Calendar

@Composable
fun HistoryScreen(
    entries: List<HistoryEntity>,
    onToggleFavorite: (HistoryEntity) -> Unit,
    onRename: (HistoryEntity, String) -> Unit,
    onReuse: (String) -> Unit,
    onCopy: (String) -> Unit,
    onDelete: (HistoryEntity) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current

    var search by remember { mutableStateOf("") }
    var favOnly by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<HistoryEntity?>(null) }

    val filtered = remember(entries, search, favOnly) {
        val q = search.trim().lowercase()
        entries.filter {
            (!favOnly || it.isFavorite) &&
                (q.isEmpty() || it.expression.lowercase().contains(q) || it.result.lowercase().contains(q) || it.label.lowercase().contains(q))
        }
    }

    val startOfToday = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val startOfYesterday = startOfToday - 86_400_000L

    val grouped = remember(filtered, startOfToday) {
        filtered.groupBy { e ->
            when {
                e.timestamp >= startOfToday -> strings.today
                e.timestamp >= startOfYesterday -> strings.yesterday
                else -> strings.earlier
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        UltraTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = strings.searchHistory,
            leadingIcon = Icons.Outlined.Search,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UltraChip(selected = favOnly, label = strings.favorites, onClick = { favOnly = !favOnly })
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = {
                    val csv = "timestamp,category,label,expression,result\n" +
                        filtered.joinToString("\n") { "\"${it.timestamp}\",\"${it.category}\",\"${it.label}\",\"${it.expression}\",\"${it.result}\"" }
                    ExportManager.shareTextFile(context, "calculator_history.csv", csv, "text/csv")
                },
                modifier = Modifier.clip(CircleShape).background(colors.surfaceElevated),
            ) { Icon(Icons.Outlined.Share, contentDescription = strings.exportCsv, tint = colors.operatorKey, modifier = Modifier.size(18.dp)) }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .clickable {
                        val lines = filtered.map { "${it.label.ifBlank { it.category }}: ${it.expression} = ${it.result}" }
                        ExportManager.sharePdfReport(context, "calculator_history.pdf", "SuperCalc — History", lines)
                    }
                    .padding(horizontal = 14.dp),
            ) {
                Text("PDF", style = MaterialTheme.typography.labelMedium, color = colors.operatorKey)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(colors.negative.copy(alpha = 0.14f))
                    .clickable(onClick = onClearAll)
                    .padding(horizontal = 14.dp),
            ) {
                Text(strings.clearAll, style = MaterialTheme.typography.labelMedium, color = colors.negative)
            }
        }

        if (filtered.isEmpty()) {
            val hasFilter = search.isNotBlank() || favOnly
            GlassCard(modifier = Modifier.padding(top = 24.dp)) {
                UltraEmptyState(
                    icon = Icons.Outlined.History,
                    title = strings.noHistory,
                    actionLabel = if (hasFilter) strings.clearAll else null,
                    onAction = if (hasFilter) ({ search = ""; favOnly = false }) else null,
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                grouped.forEach { (group, list) ->
                    item(key = "hdr_$group") {
                        Text(
                            group.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = colors.operatorKey,
                            modifier = Modifier.padding(top = 10.dp, start = 8.dp, bottom = 4.dp),
                        )
                    }
                    items(list, key = { it.id }) { e ->
                        GlassCard(
                            padding = 16.dp,
                            modifier = Modifier.clickable { onReuse(e.result.replace(",", "").replace(" ", "")) },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    if (e.label.isNotBlank()) {
                                        Text(e.label, style = MaterialTheme.typography.labelSmall, color = colors.operatorKey)
                                    }
                                    MathText(e.expression, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    MathText("= ${e.result}", style = MaterialTheme.typography.titleLarge, fontFamily = MonoFontFamily, color = colors.textPrimary)
                                }
                                IconButton(onClick = { onToggleFavorite(e) }) {
                                    Icon(
                                        if (e.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = strings.favorites,
                                        tint = if (e.isFavorite) colors.operatorKey else colors.textSecondary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                IconButton(onClick = { renameTarget = e }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.renameEntry, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onCopy("${e.expression} = ${e.result}") }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = strings.copy, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDelete(e) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = colors.negative, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    renameTarget?.let { target ->
        var text by remember { mutableStateOf(target.label) }
        UltraDialog(
            title = strings.renameEntry,
            onDismiss = { renameTarget = null },
            dismissLabel = strings.cancel,
            confirmLabel = strings.save,
            onConfirm = {
                onRename(target, text)
                renameTarget = null
            },
        ) {
            UltraTextField(text, { text = it }, label = strings.entryLabel)
        }
    }
}
