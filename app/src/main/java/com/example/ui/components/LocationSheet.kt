package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LocationInfo
import com.example.data.PresetLocations
import com.example.data.SupportedCurrencies
import com.example.ui.theme.BonePaper
import com.example.ui.theme.CarbonInk
import com.example.ui.theme.CreamCard
import com.example.ui.theme.HairlineInk
import com.example.ui.theme.SandLedger
import com.example.ui.theme.SignalVermilion
import com.example.ui.theme.StrongInkRule

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LocationPickerSheet(
    currentLocation: LocationInfo,
    isDetectingGps: Boolean,
    statusMessage: String?,
    onDismiss: () -> Unit,
    onRequestGps: () -> Unit,
    onSelectPreset: (LocationInfo) -> Unit,
    onSaveManual: (place: String, currency: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var placeInput by remember(currentLocation.displayLabel) {
        mutableStateOf(currentLocation.displayLabel)
    }
    var selectedCurrency by remember(currentLocation.currencyCode) {
        mutableStateOf(currentLocation.currencyCode)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BonePaper,
        contentColor = CarbonInk,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(40.dp)
                    .height(3.dp)
                    .background(HairlineInk),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "KONFIGURASI WILAYAH",
                style = MaterialTheme.typography.labelSmall,
                color = SignalVermilion,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.location_sheet_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.location_sheet_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(thickness = 1.dp, color = StrongInkRule)
            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = onRequestGps,
                enabled = !isDetectingGps,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("detect_gps_button"),
                shape = RoundedCornerShape(4.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = SolidColor(CarbonInk),
                ),
            ) {
                if (isDetectingGps) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = SignalVermilion,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.location_detecting).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = CarbonInk,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = SignalVermilion,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.location_use_gps).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = CarbonInk,
                    )
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SandLedger)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = SignalVermilion,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.location_input_label).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))

            OutlinedTextField(
                value = placeInput,
                onValueChange = { placeInput = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.location_input_placeholder)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("location_text_input"),
                shape = RoundedCornerShape(4.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CarbonInk,
                    unfocusedBorderColor = HairlineInk,
                    focusedContainerColor = CreamCard,
                    unfocusedContainerColor = CreamCard,
                    focusedTextColor = CarbonInk,
                    unfocusedTextColor = CarbonInk,
                ),
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.location_currency_label).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SupportedCurrencies.forEach { code ->
                    val selected = code == selectedCurrency
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (selected) CarbonInk else CreamCard)
                            .border(
                                width = 1.dp,
                                color = if (selected) CarbonInk else HairlineInk,
                                shape = RoundedCornerShape(3.dp),
                            )
                            .clickable { selectedCurrency = code }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = BonePaper,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) BonePaper else CarbonInk,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    onSaveManual(placeInput, selectedCurrency)
                    onDismiss()
                },
                enabled = placeInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("save_location_button"),
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CarbonInk,
                    contentColor = BonePaper,
                ),
            ) {
                Text(
                    text = stringResource(R.string.location_save).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(thickness = 1.dp, color = HairlineInk)
            Spacer(Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.location_presets_title).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PresetLocations.forEach { preset ->
                    val isCurrent = preset.displayLabel.equals(currentLocation.displayLabel, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (isCurrent) SignalVermilion else CreamCard)
                            .border(
                                width = 1.dp,
                                color = if (isCurrent) SignalVermilion else HairlineInk,
                                shape = RoundedCornerShape(3.dp),
                            )
                            .clickable {
                                onSelectPreset(preset)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${preset.city} / ${preset.currencyCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrent) Color.White else CarbonInk,
                        )
                    }
                }
            }
        }
    }
}
