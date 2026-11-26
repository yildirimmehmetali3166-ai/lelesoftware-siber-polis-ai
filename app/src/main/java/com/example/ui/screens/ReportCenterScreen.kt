package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ReportManager
import com.example.ui.SiberPolisUiState
import com.example.ui.components.LegalDisclaimerFooter
import com.example.ui.components.LeleLogoImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.SocCard
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertAmberContainer
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LeleRed
import com.example.ui.theme.LeleRedContainer
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.theme.SocBackground
import com.example.ui.theme.SocBorder
import com.example.ui.theme.SocSurfaceElevated
import com.example.ui.theme.SocTextMuted
import com.example.ui.theme.SocTextPrimary
import com.example.ui.theme.SocTextSecondary
import kotlin.math.roundToInt

@Composable
fun ReportCenterScreen(
    uiState: SiberPolisUiState,
    customLogoUri: Uri?,
    onThresholdChange: (Float) -> Unit,
    onWebhookUrlChange: (String) -> Unit,
    onToggleSimulationMode: (Boolean) -> Unit,
    onToggleHitlApproved: (Boolean) -> Unit,
    onDispatchWebhook: () -> Unit,
    onShowMessage: (String) -> Unit,
    onJumpToAnalyzer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showJsonPreview by remember { mutableStateOf(false) }
    val result = uiState.currentResult

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Report Header + Threshold Control
        item {
            SocCard(borderColor = LeleRed.copy(alpha = 0.45f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LeleLogoImage(customLogoUri = customLogoUri, size = 48.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "İnsan Onaylı (HITL) İhbar Merkezi",
                                style = MaterialTheme.typography.titleMedium,
                                color = SocTextPrimary
                            )
                            Text(
                                text = "LeleSoftware Siber Polis AI v2.0.0 · Resmi Taslak & SOME/SOC Aktarım",
                                style = MaterialTheme.typography.bodySmall,
                                color = SocTextSecondary
                            )
                        }
                    }

                    // Threshold Slider
                    Surface(
                        color = SocSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SocBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Otomatik İhbar Risk Eşiği",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SocTextPrimary
                                )
                                Surface(
                                    color = CyberCyanContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${uiState.ihbarThreshold.roundToInt()} / 100",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyberCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Slider(
                                value = uiState.ihbarThreshold,
                                onValueChange = onThresholdChange,
                                valueRange = 30f..95f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CyberCyan,
                                    activeTrackColor = CyberCyan,
                                    inactiveTrackColor = SocBorder
                                ),
                                modifier = Modifier.testTag("threshold_slider")
                            )
                            Text(
                                text = "Varsayılan: 70. Skor eşiği aştığında otomatik ihbar paketi üretilir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SocTextMuted
                            )
                        }
                    }
                }
            }
        }

        if (result == null) {
            item {
                SocCard {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Henüz Aktif Bir Analiz Yok",
                            style = MaterialTheme.typography.titleMedium,
                            color = SocTextPrimary
                        )
                        Text(
                            text = "Resmi ihbar taslağı (.txt / .json) ve SOME/SOC paketi oluşturmak için önce Tehdit Analizi sekmesinde bir mesaj tarayın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SocTextSecondary
                        )
                        Button(
                            onClick = onJumpToAnalyzer,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = SocBackground
                            ),
                            modifier = Modifier.testTag("empty_report_goto_analyzer")
                        ) {
                            Text("Tehdit Analizine Git", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // 2. Official Draft Preview & Export Buttons
            item {
                val thresholdColor = if (result.otomatikIhbarGerekli) LeleRed else SafeEmerald
                val thresholdContainer = if (result.otomatikIhbarGerekli) LeleRedContainer else SafeEmeraldContainer
                SocCard(borderColor = thresholdColor.copy(alpha = 0.45f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Resmi İhbar Paketi Önizleme",
                            subtitle = "${result.olayId} · Skor: ${result.riskSkoru}/100",
                            accentColor = thresholdColor,
                            trailing = {
                                Surface(
                                    color = thresholdContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, thresholdColor.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = if (result.otomatikIhbarGerekli) "İHBAR GEREKLİ" else "EŞİK ALTI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = thresholdColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !showJsonPreview,
                                onClick = { showJsonPreview = false },
                                label = { Text("İhbar Metni (.txt)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyanContainer,
                                    selectedLabelColor = CyberCyan
                                ),
                                modifier = Modifier.testTag("preview_txt_tab")
                            )
                            FilterChip(
                                selected = showJsonPreview,
                                onClick = { showJsonPreview = true },
                                label = { Text("JSON Paketi (.json)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyanContainer,
                                    selectedLabelColor = CyberCyan
                                ),
                                modifier = Modifier.testTag("preview_json_tab")
                            )
                        }

                        val previewContent = if (showJsonPreview) uiState.draftReportJson else uiState.draftReportText
                        Surface(
                            color = Color(0xFF050810),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SocBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = previewContent,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        // 1-Tap Export & Copy Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    runCatching {
                                        ReportManager.exportAndShareFile(
                                            context = context,
                                            fileName = "lelesoftware_ihbar_${result.olayId}.json",
                                            content = uiState.draftReportJson,
                                            mimeType = "application/json",
                                            chooserTitle = "LeleSoftware JSON İhbar Paketi"
                                        )
                                        onShowMessage("JSON paketi dışa aktarım için hazırlandı.")
                                    }.onFailure {
                                        onShowMessage("Dışa aktarım hatası: ${it.localizedMessage}")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberCyan,
                                    contentColor = SocBackground
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_json_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("JSON İndir", maxLines = 1)
                            }

                            Button(
                                onClick = {
                                    runCatching {
                                        ReportManager.exportAndShareFile(
                                            context = context,
                                            fileName = "lelesoftware_ihbar_${result.olayId}.txt",
                                            content = uiState.draftReportText,
                                            mimeType = "text/plain",
                                            chooserTitle = "LeleSoftware Resmi İhbar Metni"
                                        )
                                        onShowMessage("Resmi ihbar metni (.txt) dışa aktarım için hazırlandı.")
                                    }.onFailure {
                                        onShowMessage("Dışa aktarım hatası: ${it.localizedMessage}")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LeleRed,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_txt_button")
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("TXT İndir", maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText(
                                        "LeleSoftware İhbar Taslağı",
                                        previewContent
                                    )
                                )
                                onShowMessage(
                                    if (showJsonPreview) "JSON paketi panoya kopyalandı." else "Resmi ihbar metni panoya kopyalandı."
                                )
                            },
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("copy_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = CyberCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (showJsonPreview) "JSON Paketini Panoya Kopyala" else "Resmi İhbar Metnini Panoya Kopyala",
                                color = CyberCyan
                            )
                        }
                    }
                }
            }

            // 3. Controlled SOME/SOC Webhook Panel with Simulation Lock & Mandatory HITL
            item {
                SocCard(borderColor = AlertAmber.copy(alpha = 0.5f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Yetkili SOME / SOC Webhook Aktarımı",
                            subtitle = "Kontrollü insan onaylı (HITL) iletim kanalı",
                            accentColor = AlertAmber
                        )

                        Surface(
                            color = AlertAmberContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AlertAmber.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GppGood,
                                    contentDescription = null,
                                    tint = AlertAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Güvenlik Politikası: Kamu portallarına (USOM, EGM, BTK, e-Devlet) izinsiz otomatik bot gönderimi kesinlikle engellenmiştir. Bu alan yalnızca yetkili kurumsal SOME/SOC webhook uç noktaları içindir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AlertAmber
                                )
                            }
                        }

                        OutlinedTextField(
                            value = uiState.webhookUrl,
                            onValueChange = onWebhookUrlChange,
                            label = { Text("Yetkili SOME / SOC Webhook URL") },
                            placeholder = { Text("https://soc.kurumunuz.com.tr/api/siber-ihbar") },
                            leadingIcon = {
                                Icon(Icons.Default.Webhook, contentDescription = null, tint = CyberCyan)
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = SocBorder,
                                focusedContainerColor = SocSurfaceElevated,
                                unfocusedContainerColor = SocSurfaceElevated,
                                focusedTextColor = SocTextPrimary,
                                unfocusedTextColor = SocTextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("webhook_url_input")
                        )

                        // Simulation Mode Lock (Default ON)
                        Surface(
                            color = SocSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (uiState.simulationMode) SafeEmerald.copy(alpha = 0.5f) else LeleRed.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = if (uiState.simulationMode) SafeEmerald else LeleRed
                                    )
                                    Column {
                                        Text(
                                            text = if (uiState.simulationMode) "Simülasyon Modu Kilidi (AKTİF)" else "Canlı Webhook Gönderim Modu",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SocTextPrimary
                                        )
                                        Text(
                                            text = if (uiState.simulationMode) {
                                                "Ağa istek atılmaz; güvenli yerel taslak simülasyonu çalışır."
                                            } else {
                                                "DİKKAT: İnsan onayı ile gerçek HTTP POST gönderilecektir."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SocTextSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = uiState.simulationMode,
                                    onCheckedChange = onToggleSimulationMode,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = SocBackground,
                                        checkedTrackColor = SafeEmerald,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = LeleRed
                                    ),
                                    modifier = Modifier.testTag("simulation_mode_switch")
                                )
                            }
                        }

                        // Mandatory HITL Checkbox
                        Surface(
                            color = SocSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (uiState.hitlApproved) SafeEmerald.copy(alpha = 0.6f) else SocBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = uiState.hitlApproved,
                                    onCheckedChange = onToggleHitlApproved,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = SafeEmerald,
                                        checkmarkColor = SocBackground
                                    ),
                                    modifier = Modifier.testTag("hitl_approval_checkbox")
                                )
                                Text(
                                    text = "İnsan Onayı (HITL): İhbar taslağını ve 6698 KVKK maskelemesini kontrol ettim; yetkili kurumsal SOME/SOC kanalına aktarılmasını onaylıyorum.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SocTextPrimary,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        }

                        val canSend = !uiState.isSendingWebhook &&
                            result.otomatikIhbarGerekli &&
                            (uiState.simulationMode || (uiState.hitlApproved && uiState.webhookUrl.isNotBlank()))

                        Button(
                            onClick = onDispatchWebhook,
                            enabled = canSend,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (uiState.simulationMode) SafeEmerald else LeleRed,
                                contentColor = if (uiState.simulationMode) SocBackground else Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("dispatch_webhook_button")
                        ) {
                            if (uiState.isSendingWebhook) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.simulationMode) "Simülasyon İhbar Paketini Doğrula" else "İnsan Onayıyla Webhook'a Aktar",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        uiState.webhookResult?.let { res ->
                            val ok = res.durum == "WEBHOOK_GONDERILDI" || res.durum == "TASLAK_HAZIRLANDI"
                            val color = if (ok) SafeEmerald else LeleRed
                            val bg = if (ok) SafeEmeraldContainer else LeleRedContainer
                            Surface(
                                color = bg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (ok) Icons.Default.GppGood else Icons.Default.ReportProblem,
                                        contentDescription = null,
                                        tint = color,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "DURUM: ${res.durum}${res.httpKodu?.let { " (HTTP $it)" } ?: ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = color,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = res.mesaj,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SocTextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            LegalDisclaimerFooter()
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
