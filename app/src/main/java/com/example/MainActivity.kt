package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.ScannerViewModel
import com.example.ui.components.LocationPickerSheet
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ScanDetailScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.theme.BonePaper
import com.example.ui.theme.CarbonInk
import com.example.ui.theme.HairlineInk
import com.example.ui.theme.LensaHargaTheme
import com.example.ui.theme.MatteShutterBlack
import com.example.ui.theme.MatteShutterHairline
import com.example.ui.theme.MutedStone
import com.example.ui.theme.SignalVermilion

private const val ROUTE_SCANNER = "scanner"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_DETAIL = "detail/{scanId}"
private const val ARG_SCAN_ID = "scanId"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before UI or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
        )

        setContent {
            LensaHargaTheme {
                LensaHargaApp(
                    onUpdateSystemBars = { isDarkBackground ->
                        if (isDarkBackground) {
                            enableEdgeToEdge(
                                statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
                                navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
                            )
                        } else {
                            enableEdgeToEdge(
                                statusBarStyle = SystemBarStyle.light(
                                    Color.Transparent.toArgb(),
                                    Color.Transparent.toArgb(),
                                ),
                                navigationBarStyle = SystemBarStyle.light(
                                    BonePaper.toArgb(),
                                    BonePaper.toArgb(),
                                ),
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun LensaHargaApp(
    viewModel: ScannerViewModel = viewModel(),
    onUpdateSystemBars: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val allScans by viewModel.allScans.collectAsStateWithLifecycle()
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
    val isDetectingLocation by viewModel.isDetectingLocation.collectAsStateWithLifecycle()
    val locationMessage by viewModel.locationMessage.collectAsStateWithLifecycle()
    val scanMode by viewModel.scanMode.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val isRepricing by viewModel.isRepricing.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeFilter by viewModel.activeFilter.collectAsStateWithLifecycle()

    var showLocationSheet by remember { mutableStateOf(false) }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.detectGpsLocation()
        } else {
            viewModel.showLocationMessage(context.getString(R.string.location_gps_denied))
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navigateToDetail.collect { scanId ->
            navController.navigate("detail/$scanId") {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(currentRoute) {
        onUpdateSystemBars(currentRoute == ROUTE_SCANNER || currentRoute == null)
    }

    val showBottomBar = currentRoute == ROUTE_SCANNER || currentRoute == ROUTE_HISTORY
    val isScannerTab = currentRoute == ROUTE_SCANNER

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = if (isScannerTab) MatteShutterBlack else BonePaper,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                EditorialBottomBar(
                    isScannerSelected = isScannerTab,
                    darkMode = isScannerTab,
                    historyCount = allScans.size,
                    onSelectScanner = {
                        navController.navigate(ROUTE_SCANNER) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onSelectHistory = {
                        navController.navigate(ROUTE_HISTORY) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_SCANNER,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(ROUTE_SCANNER) {
                ScannerScreen(
                    scanState = scanState,
                    scanMode = scanMode,
                    currentLocation = currentLocation,
                    isDetectingLocation = isDetectingLocation,
                    contentPadding = innerPadding,
                    onSelectScanMode = { viewModel.setScanMode(it) },
                    onOpenLocationSheet = { showLocationSheet = true },
                    onCaptureBitmap = { bitmap, rotation ->
                        viewModel.analyzeCapturedBitmap(bitmap, rotation)
                    },
                    onPickGalleryUri = { uri ->
                        viewModel.analyzeGalleryUri(uri)
                    },
                    onRetryScan = { viewModel.retryLastScan() },
                    onDismissError = { viewModel.dismissScanError() },
                    onAutoDetectLocation = { viewModel.detectGpsLocation() },
                )
            }

            composable(ROUTE_HISTORY) {
                HistoryScreen(
                    scans = allScans,
                    searchQuery = searchQuery,
                    activeFilter = activeFilter,
                    contentPadding = innerPadding,
                    onSearchChange = { viewModel.setSearchQuery(it) },
                    onFilterChange = { viewModel.setFilter(it) },
                    onOpenDetail = { scanId ->
                        navController.navigate("detail/$scanId")
                    },
                    onDeleteScan = { viewModel.deleteScan(it) },
                    onClearAll = { viewModel.clearAllHistory() },
                    onGoToScanner = {
                        navController.navigate(ROUTE_SCANNER) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }

            composable(
                route = ROUTE_DETAIL,
                arguments = listOf(navArgument(ARG_SCAN_ID) { type = NavType.LongType }),
            ) { entry ->
                val scanId = entry.arguments?.getLong(ARG_SCAN_ID) ?: -1L
                val scan by remember(scanId) {
                    viewModel.observeScan(scanId)
                }.collectAsStateWithLifecycle(initialValue = null)

                ScanDetailScreen(
                    scan = scan,
                    currentLocation = currentLocation,
                    isRepricing = isRepricing,
                    onBack = { navController.popBackStack() },
                    onRescan = {
                        navController.navigate(ROUTE_SCANNER) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    },
                    onOpenLocationSheet = { showLocationSheet = true },
                    onRepriceForLocation = { targetScan, onErr ->
                        viewModel.repriceScanForCurrentLocation(targetScan, onErr)
                    },
                    onDelete = { viewModel.deleteScan(it) },
                )
            }
        }
    }

    if (showLocationSheet) {
        LocationPickerSheet(
            currentLocation = currentLocation,
            isDetectingGps = isDetectingLocation,
            statusMessage = locationMessage,
            onDismiss = {
                showLocationSheet = false
                viewModel.clearLocationMessage()
            },
            onRequestGps = {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    viewModel.detectGpsLocation()
                } else {
                    gpsPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                        )
                    )
                }
            },
            onSelectPreset = { preset -> viewModel.selectLocation(preset) },
            onSaveManual = { place, currency -> viewModel.saveManualLocation(place, currency) },
        )
    }
}

@Composable
private fun EditorialBottomBar(
    isScannerSelected: Boolean,
    darkMode: Boolean,
    historyCount: Int,
    onSelectScanner: () -> Unit,
    onSelectHistory: () -> Unit,
) {
    val bg = if (darkMode) MatteShutterBlack else BonePaper
    val border = if (darkMode) MatteShutterHairline else HairlineInk
    val activeFg = if (darkMode) Color.White else CarbonInk
    val inactiveFg = if (darkMode) Color.White.copy(alpha = 0.48f) else MutedStone

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditorialNavItem(
                label = "PINDAI",
                selected = isScannerSelected,
                activeColor = activeFg,
                inactiveColor = inactiveFg,
                icon = if (isScannerSelected) Icons.Filled.PhotoCamera else Icons.Outlined.PhotoCamera,
                onClick = onSelectScanner,
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_scan"),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(border),
            )
            EditorialNavItem(
                label = if (historyCount > 0) "ARSIP ($historyCount)" else "ARSIP",
                selected = !isScannerSelected,
                activeColor = activeFg,
                inactiveColor = inactiveFg,
                icon = if (!isScannerSelected) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                onClick = onSelectHistory,
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_history"),
            )
        }
    }
}

@Composable
private fun EditorialNavItem(
    label: String,
    selected: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fg = if (selected) activeColor else inactiveColor
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(SignalVermilion),
            )
            Spacer(Modifier.width(7.dp))
        }
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
        )
    }
}
