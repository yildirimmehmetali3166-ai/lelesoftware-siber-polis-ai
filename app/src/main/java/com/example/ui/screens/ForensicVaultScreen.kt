package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChainVerificationReport
import com.example.data.EvidenceEntity
import com.example.engine.ReportManager
import com.example.ui.components.LegalDisclaimerFooter
import com.example.ui.components.SectionHeader
import com.example.ui.components.SocCard
import com.example.ui.components.riskColorForLabel
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LeleRed
import com.example.ui.theme.LeleRedContainer
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.theme.SocBackground
import com.example.ui.theme.SocBorder
import com.example.ui.theme.SocSurface
import com.example.ui.theme.SocSurfaceElevated
import com.example.ui.theme.SocTextMuted
import com.example.ui.theme.SocTextPrimary
import com.example.ui.theme.SocTextSecondary
import java.util.Locale

@Composable
fun ForensicVaultScreen(
    records: List<EvidenceEntity>,
    chainVerification: ChainVerificationReport?,
    onVerifyChain: () -> Unit,
    onBuildExportJson: () -> String,
    onClearVault: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showClearConfirm by remember { mutableStateOf(false) }

    val isValid = chainVerification?.isValid ?: true
    val statusColor = if (isValid) SafeEmerald else LeleRed
    val statusContainer = if (isValid) SafeEmeraldContainer else LeleRedContainer

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Chain Integrity Status Card
        item {
            SocCard(borderColor = statusColor.copy(alpha = 0.55f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "SHA-256 Adli Delil Kasası",
                        subtitle = "Değiştirilemez zincirli SQLite kayıt defteri (onceki_hash + olay + zaman + rapor)",
                        accentColor = statusColor
                    )

                    Surface(
                        color = statusContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isValid) Icons.Default.VerifiedUser else Icons.Default.GppBad,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(30.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isValid) "ZİNCİR BÜTÜNLÜĞÜ: BAŞARILI" else "ZİNCİR BÜTÜNLÜĞÜ: BOZULMUŞ",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Kayıtlı delil: ${records.size} · Son kontrol: ${chainVerification?.checkedAtTrt ?: "Hazır"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SocTextPrimary
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onVerifyChain,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SafeEmerald,
                            contentColor = SocBackground
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("verify_chain_button")
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delil Zincirini Doğrula (SHA-256)", fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (records.isEmpty()) {
                                    onShowMessage("Dışa aktarılacak adli delil kaydı bulunmuyor.")
                                } else {
                                    runCatching {
                                        val json = onBuildExportJson()
                                        ReportManager.exportAndShareFile(
                                            context = context,
                                            fileName = "lelesoftware_adli_delil_kasasi.json",
                                            content = json,
                                            mimeType = "application/json",
                                            chooserTitle = "LeleSoftware Adli Delil Kasası JSON"
                                        )
                                        onShowMessage("Adli delil kasası JSON olarak dışa aktarıldı.")
                                    }.onFailure {
                                        onShowMessage("Dışa aktarım hatası: ${it.localizedMessage}")
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_vault_json_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("JSON Dışa Aktar", color = CyberCyan)
                        }

                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            enabled = records.isNotEmpty(),
                            border = BorderStroke(1.dp, LeleRed.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("clear_vault_button")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Kasayı Temizle", tint = LeleRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // 2. Evidence List
        if (records.isEmpty()) {
            item {
                SocCard {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = SocTextMuted,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Adli Delil Kasası Henüz Boş",
                            style = MaterialTheme.typography.titleMedium,
                            color = SocTextPrimary
                        )
                        Text(
                            text = "Tehdit Analizi sekmesinde gerçekleştirdiğiniz her tarama burada SHA-256 hash zinciriyle otomatik mühürlenir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SocTextSecondary
                        )
                    }
                }
            }
        } else {
            items(records, key = { it.id }) { item ->
                EvidenceRecordCard(record = item)
            }
        }

        item {
            LegalDisclaimerFooter()
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = SocSurface,
            title = {
                Text("Delil Kasasını Temizle", color = SocTextPrimary)
            },
            text = {
                Text(
                    "Tüm yerel SHA-256 adli delil kayıtları kalıcı olarak silinecektir. Devam etmek istiyor musunuz?",
                    color = SocTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearVault()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LeleRed, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_clear_vault_button")
                ) {
                    Text("Tümünü Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Vazgeç", color = SocTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun EvidenceRecordCard(record: EvidenceEntity) {
    var expanded by remember { mutableStateOf(false) }
    val riskColor = riskColorForLabel(record.riskSeviyesi)

    SocCard(
        borderColor = if (expanded) CyberCyan.copy(alpha = 0.55f) else SocBorder,
        modifier = Modifier
            .clip(MaterialTheme.shapes.large)
            .clickable { expanded = !expanded }
            .testTag("vault_record_${record.olayId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "#${record.id} · ${record.olayId}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberCyan
                        )
                        Surface(
                            color = SocSurfaceElevated,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = record.kaynakKanal,
                                style = MaterialTheme.typography.labelSmall,
                                color = SocTextSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = record.dolandiricilikTuru,
                        style = MaterialTheme.typography.labelLarge,
                        color = SocTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = riskColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, riskColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", record.riskSkoru)} · ${record.riskSeviyesi}",
                            style = MaterialTheme.typography.labelSmall,
                            color = riskColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Detay",
                        tint = SocTextSecondary
                    )
                }
            }

            Text(
                text = record.maskeliOzet,
                style = MaterialTheme.typography.bodySmall,
                color = SocTextSecondary,
                maxLines = if (expanded) 5 else 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "SHA-256: ${record.delilHash.take(18)}...",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = SafeEmerald
                )
                Text(
                    text = record.kayitZamani,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = SocTextMuted
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = SocBorder.copy(alpha = 0.6f))
                    Text(
                        text = "Üretici: ${record.ureticiEtiketi}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LeleRed
                    )
                    Surface(
                        color = SocSurfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "ÖNCEKİ ZİNCİR HASH:",
                                style = MaterialTheme.typography.labelSmall,
                                color = SocTextMuted
                            )
                            Text(
                                text = record.oncekiHash,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = SocTextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "GÜNCEL DELİL SHA-256 HASH:",
                                style = MaterialTheme.typography.labelSmall,
                                color = SafeEmerald
                            )
                            Text(
                                text = record.delilHash,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = SocTextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
