package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.SiberPolisViewModel
import com.example.ui.SocTab
import com.example.ui.components.SelfTestDialog
import com.example.ui.components.SocTopHeader
import com.example.ui.components.TrainNaiveBayesDialog
import com.example.ui.screens.AnalyzerScreen
import com.example.ui.screens.ForensicVaultScreen
import com.example.ui.screens.ReportCenterScreen
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.LeleRed
import com.example.ui.theme.SiberPolisTheme
import com.example.ui.theme.SocBackground
import com.example.ui.theme.SocSurface
import com.example.ui.theme.SocTextMuted
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            SiberPolisTheme {
                SiberPolisApp()
            }
        }
    }
}

@Composable
fun SiberPolisApp(
    viewModel: SiberPolisViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val evidenceList by viewModel.evidenceList.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Zero-permission Android Photo Picker for custom LeleSoftware logo upload
    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomLogoUri(uri)
        }
    }

    // Handle Android Back button cleanly when on secondary tabs
    BackHandler(enabled = uiState.activeTab != SocTab.ANALYZER) {
        viewModel.selectTab(SocTab.ANALYZER)
    }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusBanner()
        }
    }

    val showToast: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    val backgroundBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0A1022),
                SocBackground,
                Color(0xFF04070E)
            )
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        val isExpanded = maxWidth >= 680.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                SocTopHeader(
                    customLogoUri = uiState.customLogoUri,
                    onLogoClick = {
                        logoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onOpenTrainModel = viewModel::openTrainDialog,
                    onOpenSelfTest = viewModel::openSelfTest,
                    modifier = Modifier.statusBarsPadding()
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = SocSurface,
                        tonalElevation = 0.dp
                    ) {
                        SocTab.entries.forEach { tab ->
                            val selected = uiState.activeTab == tab
                            val showAlertDot = tab == SocTab.REPORT &&
                                uiState.currentResult?.otomatikIhbarGerekli == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        vaultCount = evidenceList.size,
                                        showAlertDot = showAlertDot
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyberCyan,
                                    selectedTextColor = CyberCyan,
                                    indicatorColor = CyberCyanContainer,
                                    unselectedIconColor = SocTextMuted,
                                    unselectedTextColor = SocTextMuted
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = SocSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        SocTab.entries.forEach { tab ->
                            val selected = uiState.activeTab == tab
                            val showAlertDot = tab == SocTab.REPORT &&
                                uiState.currentResult?.otomatikIhbarGerekli == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        vaultCount = evidenceList.size,
                                        showAlertDot = showAlertDot
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyberCyan,
                                    selectedTextColor = CyberCyan,
                                    indicatorColor = CyberCyanContainer,
                                    unselectedIconColor = SocTextMuted,
                                    unselectedTextColor = SocTextMuted
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                            .fillMaxHeight()
                    ) {
                        when (uiState.activeTab) {
                            SocTab.ANALYZER -> AnalyzerScreen(
                                uiState = uiState,
                                onSelectChannel = viewModel::updateChannel,
                                onSenderChange = viewModel::updateSender,
                                onMessageChange = viewModel::updateMessage,
                                onExtraUrlChange = viewModel::updateExtraUrl,
                                onToggleDeepAnalysis = viewModel::toggleDeepAnalysis,
                                onLoadDemo = viewModel::loadDemoScenario,
                                onAnalyze = viewModel::analyzeCurrentInput,
                                onClear = viewModel::clearInputs,
                                onOpenReportCenter = { viewModel.selectTab(SocTab.REPORT) }
                            )

                            SocTab.REPORT -> ReportCenterScreen(
                                uiState = uiState,
                                customLogoUri = uiState.customLogoUri,
                                onThresholdChange = viewModel::updateThreshold,
                                onWebhookUrlChange = viewModel::updateWebhookUrl,
                                onToggleSimulationMode = viewModel::toggleSimulationMode,
                                onToggleHitlApproved = viewModel::toggleHitlApproved,
                                onDispatchWebhook = viewModel::dispatchWebhook,
                                onShowMessage = showToast,
                                onJumpToAnalyzer = { viewModel.selectTab(SocTab.ANALYZER) }
                            )

                            SocTab.VAULT -> ForensicVaultScreen(
                                records = evidenceList,
                                chainVerification = uiState.chainVerification,
                                onVerifyChain = viewModel::verifyChainIntegrity,
                                onBuildExportJson = viewModel::buildVaultExportJson,
                                onClearVault = viewModel::clearVault,
                                onShowMessage = showToast
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showSelfTestDialog) {
        SelfTestDialog(
            results = uiState.selfTestResults,
            onRerun = viewModel::openSelfTest,
            onDismiss = viewModel::closeSelfTest
        )
    }

    if (uiState.showTrainDialog) {
        TrainNaiveBayesDialog(
            totalDocs = uiState.mlTotalDocs,
            vocabSize = uiState.mlVocabSize,
            userAddedCount = uiState.mlUserAddedCount,
            onAddExample = viewModel::addTrainingExample,
            onDismiss = viewModel::closeTrainDialog
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: SocTab,
    selected: Boolean,
    vaultCount: Int,
    showAlertDot: Boolean
) {
    val icon = when (tab) {
        SocTab.ANALYZER -> if (selected) Icons.Filled.Radar else Icons.Outlined.Radar
        SocTab.REPORT -> if (selected) Icons.Filled.Report else Icons.Outlined.Report
        SocTab.VAULT -> if (selected) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2
    }

    when {
        tab == SocTab.VAULT && vaultCount > 0 -> {
            BadgedBox(
                badge = {
                    Badge(containerColor = CyberCyan, contentColor = SocBackground) {
                        Text(vaultCount.toString())
                    }
                }
            ) {
                Icon(icon, contentDescription = tab.label)
            }
        }
        showAlertDot -> {
            BadgedBox(
                badge = {
                    Badge(containerColor = LeleRed)
                }
            ) {
                Icon(icon, contentDescription = tab.label)
            }
        }
        else -> {
            Icon(icon, contentDescription = tab.label)
        }
    }
}
