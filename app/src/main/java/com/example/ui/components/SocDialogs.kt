package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.SelfTestSonucu
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.LeleRed
import com.example.ui.theme.LeleRedContainer
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.theme.SocBorder
import com.example.ui.theme.SocSurface
import com.example.ui.theme.SocSurfaceElevated
import com.example.ui.theme.SocTextPrimary
import com.example.ui.theme.SocTextSecondary

@Composable
fun SelfTestDialog(
    results: List<SelfTestSonucu>,
    onRerun: () -> Unit,
    onDismiss: () -> Unit
) {
    val passedCount = results.count { it.gecti }
    val allPassed = results.isNotEmpty() && passedCount == results.size

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SocSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Biotech,
                    contentDescription = null,
                    tint = if (allPassed) SafeEmerald else LeleRed
                )
                Column {
                    Text(
                        text = "Sistem Öz-Tanılama (Self-Test)",
                        style = MaterialTheme.typography.titleMedium,
                        color = SocTextPrimary
                    )
                    Text(
                        text = "$passedCount / ${results.size} Test Başarılı · LeleSoftware Motor Doğrulaması",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (allPassed) SafeEmerald else LeleRed
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                results.forEach { item ->
                    val statusColor = if (item.gecti) SafeEmerald else LeleRed
                    val container = if (item.gecti) SafeEmeraldContainer else LeleRedContainer
                    Surface(
                        color = SocSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (item.gecti) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = if (item.gecti) "Başarılı" else "Başarısız",
                                tint = statusColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.ad,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SocTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = container,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "${item.sureMs} ms",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = item.detay,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SocTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onRerun,
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color(0xFF060912)),
                modifier = Modifier.testTag("rerun_self_test_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Yeniden Çalıştır")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_self_test_button")
            ) {
                Text("Kapat", color = SocTextSecondary)
            }
        }
    )
}

@Composable
fun TrainNaiveBayesDialog(
    totalDocs: Int,
    vocabSize: Int,
    userAddedCount: Int,
    onAddExample: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var sampleText by remember { mutableStateOf("") }
    var isFraud by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SocSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = null,
                    tint = CyberCyan
                )
                Column {
                    Text(
                        text = "Naive Bayes Canlı Eğitim",
                        style = MaterialTheme.typography.titleMedium,
                        color = SocTextPrimary
                    )
                    Text(
                        text = "Veri Seti: $totalDocs belge · $vocabSize n-gram · +$userAddedCount kullanıcı örneği",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Laplace yumuşatmalı Multinomial Naive Bayes sınıflandırıcısına yeni Türkçe eğitim örneği ekleyerek tespit doğruluğunu anında artırın.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SocTextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isFraud,
                        onClick = { isFraud = true },
                        label = { Text("Dolandırıcılık (1)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LeleRedContainer,
                            selectedLabelColor = LeleRed
                        ),
                        border = BorderStroke(1.dp, if (isFraud) LeleRed else SocBorder),
                        modifier = Modifier.weight(1f).testTag("train_label_fraud")
                    )
                    FilterChip(
                        selected = !isFraud,
                        onClick = { isFraud = false },
                        label = { Text("Meşru (0)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SafeEmeraldContainer,
                            selectedLabelColor = SafeEmerald
                        ),
                        border = BorderStroke(1.dp, if (!isFraud) SafeEmerald else SocBorder),
                        modifier = Modifier.weight(1f).testTag("train_label_legit")
                    )
                }
                OutlinedTextField(
                    value = sampleText,
                    onValueChange = { sampleText = it },
                    label = { Text("Eğitim Mesaj Metni") },
                    placeholder = { Text("Örn: Hesabınıza tanımlı iade tutarını almak için linke tıklayın...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("train_sample_input")
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddExample(sampleText, isFraud) },
                enabled = sampleText.trim().length >= 5,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFraud) LeleRed else SafeEmerald,
                    contentColor = if (isFraud) Color.White else Color(0xFF060912)
                ),
                modifier = Modifier.testTag("submit_train_example_button")
            ) {
                Text("Modele Ekle", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal", color = SocTextSecondary)
            }
        }
    )
}
