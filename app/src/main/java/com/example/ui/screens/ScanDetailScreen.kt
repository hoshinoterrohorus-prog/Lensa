package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.LocationInfo
import com.example.data.ScanEntity
import com.example.ui.components.SegmentedIndexCell
import com.example.ui.components.StampTag
import com.example.ui.theme.ArchivalForest
import com.example.ui.theme.BonePaper
import com.example.ui.theme.CarbonInk
import com.example.ui.theme.CautionTintPaper
import com.example.ui.theme.DangerTintPaper
import com.example.ui.theme.HairlineInk
import com.example.ui.theme.SafeTintPaper
import com.example.ui.theme.SandLedger
import com.example.ui.theme.SignalVermilion
import com.example.ui.theme.StrongInkRule
import com.example.ui.theme.dangerColor
import com.example.ui.theme.rarityColor
import java.io.File

@Composable
fun ScanDetailScreen(
    scan: ScanEntity?,
    currentLocation: LocationInfo,
    isRepricing: Boolean,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onOpenLocationSheet: () -> Unit,
    onRepriceForLocation: (ScanEntity, (String) -> Unit) -> Unit,
    onDelete: (Long) -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var repriceError by remember { mutableStateOf<String?>(null) }

    if (scan == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BonePaper),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = CarbonInk, strokeWidth = 2.dp)
        }
        return
    }

    val rareAccent = rarityColor(scan.rarityLevel)
    val hazardAccent = dangerColor(scan.dangerLevel)
    val locationDiffers = !scan.locationLabel.equals(currentLocation.displayLabel, ignoreCase = true)
    val lotNumber = remember(scan.id) { String.format("%04d", scan.id.coerceAtLeast(1L) % 10000L) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BonePaper),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 100.dp),
        ) {
            // 1. Framed Archival Photograph Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .background(CarbonInk),
            ) {
                val imgFile = File(scan.imagePath)
                if (imgFile.exists()) {
                    AsyncImage(
                        model = imgFile,
                        contentDescription = scan.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Floating Top Sharp Square Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(CarbonInk.copy(alpha = 0.78f))
                            .testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.result_back),
                            tint = BonePaper,
                        )
                    }

                    IconButton(
                        onClick = {
                            val shareText = buildShareText(scan, lotNumber)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, scan.name))
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(CarbonInk.copy(alpha = 0.78f))
                            .testTag("detail_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.result_share),
                            tint = BonePaper,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.5.dp, color = StrongInkRule)

            // 2. Editorial Lot Dossier Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                // Eyebrow metadata strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "LOT #$lotNumber · ${scan.category.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalVermilion,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "AKURASI ${scan.confidencePercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Big Editorial Serif Object Name
                Text(
                    text = scan.name,
                    style = MaterialTheme.typography.displayMedium,
                    color = CarbonInk,
                )

                Spacer(Modifier.height(10.dp))

                // Crisp Stamp Tags
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StampTag(label = scan.rarityLevel, accentColor = rareAccent, filled = true)
                    StampTag(label = scan.dangerLevel, accentColor = hazardAccent, filled = false)
                    if (scan.isEnhanced) {
                        StampTag(label = "AI ENHANCE", accentColor = CarbonInk, filled = true)
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Ruled Auction-House Price Specification Table
                HorizontalDivider(thickness = 1.5.dp, color = StrongInkRule)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                ) {
                    Text(
                        text = "ESTIMASI HARGA WAJAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = scan.estimatedPrice,
                        style = MaterialTheme.typography.displayLarge,
                        color = CarbonInk,
                    )

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(thickness = 1.dp, color = HairlineInk)
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "RENTANG PASARAN LOKAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = scan.marketPriceRange,
                                style = MaterialTheme.typography.titleMedium,
                                color = ArchivalForest,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "MATA UANG",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = scan.currency,
                                style = MaterialTheme.typography.labelMedium,
                                color = CarbonInk,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 1.dp, color = HairlineInk)

                    // Location Adjustment Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onOpenLocationSheet() }
                            .padding(vertical = 10.dp)
                            .testTag("detail_location_button"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BASIS LOKASI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = scan.locationLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CarbonInk,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "UBAH →",
                            style = MaterialTheme.typography.labelMedium,
                            color = SignalVermilion,
                        )
                    }

                    if (locationDiffers) {
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                repriceError = null
                                onRepriceForLocation(scan) { err -> repriceError = err }
                            },
                            enabled = !isRepricing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("reprice_location_button"),
                            shape = RoundedCornerShape(3.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalVermilion,
                                contentColor = Color.White,
                            ),
                        ) {
                            if (isRepricing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "MENYESUAIKAN HARGA…",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "SESUAIKAN KE ${currentLocation.city.ifBlank { currentLocation.displayLabel }.uppercase()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (!repriceError.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = repriceError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = SignalVermilion,
                        )
                    }
                }
                HorizontalDivider(thickness = 1.5.dp, color = StrongInkRule)

                Spacer(Modifier.height(22.dp))

                // Segmented Industrial Meters (Kelangkaan & Tingkat Bahaya)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    SegmentedIndexCell(
                        eyebrow = "KELANGKAAN",
                        levelLabel = scan.rarityLevel,
                        score = scan.rarityScore,
                        accentColor = rareAccent,
                        modifier = Modifier.weight(1f),
                    )
                    SegmentedIndexCell(
                        eyebrow = "BAHAYA",
                        levelLabel = scan.dangerLevel,
                        score = scan.dangerScore,
                        accentColor = hazardAccent,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(24.dp))
                HorizontalDivider(thickness = 1.dp, color = HairlineInk)

                // Numbered Editorial Sections
                LedgerSection(
                    index = "01",
                    title = stringResource(R.string.result_function),
                    body = scan.functionSummary,
                )

                if (scan.priceNote.isNotBlank()) {
                    LedgerSection(
                        index = "02",
                        title = stringResource(R.string.result_price_reason),
                        body = scan.priceNote,
                    )
                }

                if (scan.rarityReason.isNotBlank()) {
                    LedgerSection(
                        index = "03",
                        title = stringResource(R.string.result_rarity_reason),
                        body = scan.rarityReason,
                    )
                }

                LedgerSection(
                    index = "04",
                    title = stringResource(R.string.result_danger_reason),
                    body = scan.dangerReason,
                    callout = if (scan.safetyTip.isNotBlank()) {
                        {
                            val tint = when {
                                scan.dangerScore >= 65 -> DangerTintPaper
                                scan.dangerScore >= 35 -> CautionTintPaper
                                else -> SafeTintPaper
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(tint)
                                    .padding(vertical = 10.dp, horizontal = 12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(36.dp)
                                        .background(hazardAccent),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "SARAN KEAMANAN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = hazardAccent,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = scan.safetyTip,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CarbonInk,
                                    )
                                }
                            }
                        }
                    } else null,
                )

                if (scan.keyFacts.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                    ) {
                        Text(
                            text = "05 / CATATAN & FAKTA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        scan.keyFacts.forEachIndexed { idx, fact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = "0${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SignalVermilion,
                                )
                                Text(
                                    text = fact,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CarbonInk,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = HairlineInk)
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Estimasi berbasis AI dan dapat berbeda dari transaksi aktual di lapangan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 3. Flat Bottom Action Bar on Bone Paper
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(BonePaper),
        ) {
            HorizontalDivider(thickness = 1.dp, color = StrongInkRule)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        onDelete(scan.id)
                        onBack()
                    },
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("detail_delete_button"),
                    shape = RoundedCornerShape(3.dp),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                        brush = SolidColor(HairlineInk),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.result_delete),
                        tint = SignalVermilion,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Button(
                    onClick = onRescan,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("rescan_button"),
                    shape = RoundedCornerShape(3.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CarbonInk,
                        contentColor = BonePaper,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.result_rescan).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun LedgerSection(
    index: String,
    title: String,
    body: String,
    callout: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
    ) {
        Text(
            text = "$index / ${title.uppercase()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body.ifBlank { "-" },
            style = MaterialTheme.typography.bodyMedium,
            color = CarbonInk,
        )
        if (callout != null) {
            Spacer(Modifier.height(12.dp))
            callout()
        }
    }
    HorizontalDivider(thickness = 1.dp, color = HairlineInk)
}

private fun buildShareText(scan: ScanEntity, lotNumber: String): String = buildString {
    appendLine("LENSAHARGA — LOT #$lotNumber")
    appendLine("Objek: ${scan.name} (${scan.category})")
    appendLine("Estimasi Harga: ${scan.estimatedPrice}")
    appendLine("Pasaran (${scan.locationLabel}): ${scan.marketPriceRange}")
    appendLine("Kelangkaan: ${scan.rarityLevel} (${scan.rarityScore}/100)")
    appendLine("Tingkat Bahaya: ${scan.dangerLevel} (${scan.dangerScore}/100)")
    appendLine("Fungsi: ${scan.functionSummary}")
    if (scan.safetyTip.isNotBlank()) {
        appendLine("Keamanan: ${scan.safetyTip}")
    }
}
