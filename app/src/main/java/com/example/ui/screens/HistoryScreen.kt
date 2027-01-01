package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ScanEntity
import com.example.ui.HistoryFilter
import com.example.ui.components.StampTag
import com.example.ui.theme.BonePaper
import com.example.ui.theme.CarbonInk
import com.example.ui.theme.CreamCard
import com.example.ui.theme.HairlineInk
import com.example.ui.theme.SandLedger
import com.example.ui.theme.SignalVermilion
import com.example.ui.theme.StrongInkRule
import com.example.ui.theme.dangerColor
import com.example.ui.theme.rarityColor
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    scans: List<ScanEntity>,
    searchQuery: String,
    activeFilter: HistoryFilter,
    contentPadding: PaddingValues,
    onSearchChange: (String) -> Unit,
    onFilterChange: (HistoryFilter) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onDeleteScan: (Long) -> Unit,
    onClearAll: () -> Unit,
    onGoToScanner: () -> Unit,
) {
    var showClearDialog by remember { mutableStateOf(false) }

    val filteredScans by remember(scans, searchQuery, activeFilter) {
        derivedStateOf {
            scans.filter { scan ->
                val matchesQuery = searchQuery.isBlank() ||
                    scan.name.contains(searchQuery, ignoreCase = true) ||
                    scan.category.contains(searchQuery, ignoreCase = true) ||
                    scan.locationLabel.contains(searchQuery, ignoreCase = true)
                val matchesFilter = when (activeFilter) {
                    HistoryFilter.ALL -> true
                    HistoryFilter.RARE -> scan.isRareOrAbove
                    HistoryFilter.DANGER -> scan.isCautionOrAbove
                }
                matchesQuery && matchesFilter
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = BonePaper,
            titleContentColor = CarbonInk,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            shape = RoundedCornerShape(4.dp),
            title = { Text(stringResource(R.string.history_confirm_clear_title)) },
            text = { Text(stringResource(R.string.history_confirm_clear_desc)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAll()
                        showClearDialog = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalVermilion,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = CarbonInk,
                    )
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BonePaper)
            .statusBarsPadding()
            .padding(bottom = contentPadding.calculateBottomPadding()),
    ) {
        // Editorial Masthead
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = String.format("KATALOG · %02d ENTRI", scans.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = SignalVermilion,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Arsip Pindai",
                    style = MaterialTheme.typography.displayMedium,
                    color = CarbonInk,
                )
            }
            if (scans.isNotEmpty()) {
                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("clear_history_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = stringResource(R.string.history_clear_all),
                        tint = CarbonInk,
                    )
                }
            }
        }

        HorizontalDivider(
            thickness = 1.5.dp,
            color = StrongInkRule,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        if (scans.isEmpty()) {
            // Clean Typographic Empty State — zero glowing AI slop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(SandLedger)
                            .border(1.dp, CarbonInk, RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = CarbonInk,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "INDEKS KOSONG",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalVermilion,
                    )
                    Text(
                        text = "Belum ada objek yang dicatat.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CarbonInk,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.history_empty_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onGoToScanner,
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("empty_history_scan_cta"),
                        shape = RoundedCornerShape(3.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CarbonInk,
                            contentColor = BonePaper,
                        ),
                    ) {
                        Text(
                            text = "MULAI MEMINDAI",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        } else {
            Spacer(Modifier.height(14.dp))

            // Hairline Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.history_search_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.error_dismiss),
                                tint = CarbonInk,
                            )
                        }
                    }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("history_search_input"),
                shape = RoundedCornerShape(3.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CarbonInk,
                    unfocusedBorderColor = HairlineInk,
                    focusedContainerColor = CreamCard,
                    unfocusedContainerColor = CreamCard,
                ),
            )

            // Crisp Rectangular Filter Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    HistoryFilter.ALL to "SEMUA",
                    HistoryFilter.RARE to "LANGKA+",
                    HistoryFilter.DANGER to "WASPADA+",
                ).forEach { (filter, label) ->
                    val selected = filter == activeFilter
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (selected) CarbonInk else CreamCard)
                            .border(
                                width = 1.dp,
                                color = if (selected) CarbonInk else HairlineInk,
                                shape = RoundedCornerShape(3.dp),
                            )
                            .clickable { onFilterChange(filter) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) BonePaper else CarbonInk,
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = HairlineInk)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(filteredScans, key = { it.id }) { scan ->
                    LedgerHistoryRow(
                        scan = scan,
                        onClick = { onOpenDetail(scan.id) },
                        onDelete = { onDeleteScan(scan.id) },
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = HairlineInk,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LedgerHistoryRow(
    scan: ScanEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val rareColor = rarityColor(scan.rarityLevel)
    val hazardColor = dangerColor(scan.dangerLevel)
    val lotNumber = remember(scan.id) { String.format("%04d", scan.id.coerceAtLeast(1L) % 10000L) }
    val formattedDate = remember(scan.scannedAt) {
        SimpleDateFormat("dd MMM", Locale("id", "ID")).format(Date(scan.scannedAt)).uppercase()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("history_item_${scan.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val imgFile = File(scan.imagePath)
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(SandLedger)
                .border(1.dp, HairlineInk, RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (imgFile.exists()) {
                AsyncImage(
                    model = imgFile,
                    contentDescription = scan.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = null,
                    tint = CarbonInk,
                )
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "#$lotNumber · ${scan.category.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = scan.name,
                style = MaterialTheme.typography.titleLarge,
                color = CarbonInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = scan.estimatedPrice,
                style = MaterialTheme.typography.titleMedium,
                color = CarbonInk,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StampTag(label = scan.rarityLevel, accentColor = rareColor)
                if (scan.isCautionOrAbove) {
                    StampTag(label = scan.dangerLevel, accentColor = hazardColor, filled = true)
                }
                if (scan.isEnhanced) {
                    StampTag(label = "HD", accentColor = CarbonInk, filled = false)
                }
            }
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_scan_${scan.id}"),
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = stringResource(R.string.action_delete),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}
