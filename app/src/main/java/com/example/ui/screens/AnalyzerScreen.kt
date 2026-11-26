package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.DemoSenaryo
import com.example.engine.SiberPolisAI
import com.example.ui.SiberPolisUiState
import com.example.ui.SiberPolisViewModel
import com.example.ui.components.LegalDisclaimerFooter
import com.example.ui.components.SectionHeader
import com.example.ui.components.SocCard
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.LeleRed
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SocBackground
import com.example.ui.theme.SocBorder
import com.example.ui.theme.SocSurfaceElevated
import com.example.ui.theme.SocTextMuted
import com.example.ui.theme.SocTextPrimary
import com.example.ui.theme.SocTextSecondary

@Composable
fun AnalyzerScreen(
    uiState: SiberPolisUiState,
    onSelectChannel: (String) -> Unit,
    onSenderChange: (String) -> Unit,
    onMessageChange: (String) -> Unit,
    onExtraUrlChange: (String) -> Unit,
    onToggleDeepAnalysis: (Boolean) -> Unit,
    onLoadDemo: (DemoSenaryo) -> Unit,
    onAnalyze: () -> Unit,
    onClear: () -> Unit,
    onOpenReportCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. 4 Ready Demo Scenarios Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Hızlı Test Senaryoları",
                    subtitle = "Tek dokunuşla doldur ve hibrit motorla anında tara",
                    accentColor = LeleRed
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(SiberPolisAI.DEMO_SENARYOLARI, key = { it.id }) { senaryo ->
                        val accent = when (senaryo.id) {
                            "LS-DEMO-001" -> LeleRed
                            "LS-DEMO-002" -> AlertAmber
                            "LS-DEMO-003" -> CyberCyan
                            else -> SafeEmerald
                        }
                        Surface(
                            color = SocSurfaceElevated,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .width(196.dp)
                                .minimumInteractiveComponentSize()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onLoadDemo(senaryo) }
                                .testTag("demo_card_${senaryo.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = senaryo.kanal.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Radar,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = senaryo.baslik,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SocTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = senaryo.kisaAciklama,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SocTextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Live Threat Analysis Input Card
        item {
            SocCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "Canlı Tehdit Analiz Paneli",
                        subtitle = "Hibrit Motor: Naive Bayes (${uiState.mlTotalDocs} belge) + 5 Kategori Kural & IOC",
                        accentColor = CyberCyan
                    )

                    // Channel Selector
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SiberPolisViewModel.CHANNELS) { kanal ->
                            val selected = uiState.selectedChannel == kanal
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectChannel(kanal) },
                                label = { Text(kanal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyanContainer,
                                    selectedLabelColor = CyberCyan,
                                    containerColor = SocSurfaceElevated,
                                    labelColor = SocTextSecondary
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) CyberCyan else SocBorder
                                ),
                                modifier = Modifier.testTag("channel_chip_$kanal")
                            )
                        }
                    }

                    val textFieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = SocBorder,
                        focusedContainerColor = SocSurfaceElevated,
                        unfocusedContainerColor = SocSurfaceElevated,
                        focusedTextColor = SocTextPrimary,
                        unfocusedTextColor = SocTextPrimary,
                        focusedLabelColor = CyberCyan,
                        unfocusedLabelColor = SocTextSecondary
                    )

                    OutlinedTextField(
                        value = uiState.senderInput,
                        onValueChange = onSenderChange,
                        label = { Text("Gönderici (Telefon, E-Posta veya Kullanıcı Adı)") },
                        placeholder = { Text("Örn: +905551112233 veya @vip_kripto_bot") },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sender_input")
                    )

                    OutlinedTextField(
                        value = uiState.messageInput,
                        onValueChange = onMessageChange,
                        label = { Text("Şüpheli Mesaj / İçerik") },
                        placeholder = { Text("Analiz edilecek SMS, WhatsApp, e-posta veya sosyal medya mesajını buraya yapıştırın...") },
                        minLines = 4,
                        maxLines = 8,
                        colors = textFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("message_input")
                    )

                    OutlinedTextField(
                        value = uiState.extraUrlInput,
                        onValueChange = onExtraUrlChange,
                        label = { Text("Ek Şüpheli URL (İsteğe Bağlı)") },
                        placeholder = { Text("https://ornek-supheli-alan-adi.xyz/giris") },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("extra_url_input")
                    )

                    // Optional AI Deep Analysis Toggle
                    Surface(
                        color = SocSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (uiState.deepAnalysisEnabled) CyberCyan.copy(alpha = 0.6f) else SocBorder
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (uiState.deepAnalysisEnabled) CyberCyan else SocTextMuted
                                )
                                Column {
                                    Text(
                                        text = "AI Derin İnceleme Katmanı",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SocTextPrimary
                                    )
                                    Text(
                                        text = "İkincil sosyal mühendislik açıklaması üretir",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SocTextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.deepAnalysisEnabled,
                                onCheckedChange = onToggleDeepAnalysis,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = SocBackground,
                                    checkedTrackColor = CyberCyan
                                ),
                                modifier = Modifier.testTag("deep_analysis_switch")
                            )
                        }
                    }

                    // Primary Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onAnalyze,
                            enabled = !uiState.isAnalyzing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = SocBackground
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("analyze_button")
                        ) {
                            if (uiState.isAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = SocBackground
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Tehdidi Analiz Et",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onClear,
                            border = BorderStroke(1.dp, SocBorder),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("clear_input_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Temizle",
                                tint = SocTextSecondary
                            )
                        }
                    }
                }
            }
        }

        // 3. Result Section
        item {
            AnimatedVisibility(
                visible = uiState.currentResult != null,
                enter = fadeIn() + expandVertically()
            ) {
                uiState.currentResult?.let { result ->
                    AnalysisResultPanel(
                        result = result,
                        deepAnalysis = if (uiState.deepAnalysisEnabled) uiState.deepAnalysisResult else null,
                        onOpenReportCenter = onOpenReportCenter
                    )
                }
            }
        }

        item {
            LegalDisclaimerFooter()
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
