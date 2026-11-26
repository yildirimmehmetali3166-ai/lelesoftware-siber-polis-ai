package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneLocked
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AnalizSonucu
import com.example.engine.DeepAnalysisResult
import com.example.ui.components.AnimatedRiskGauge
import com.example.ui.components.ClickableLinkCard
import com.example.ui.components.ScoreBreakdownBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SocCard
import com.example.ui.components.openExternalUrl
import com.example.ui.components.riskColorFor
import com.example.ui.components.riskContainerFor
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertAmberContainer
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LeleRed
import com.example.ui.theme.LeleRedContainer
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.theme.SocBorder
import com.example.ui.theme.SocSurfaceElevated
import com.example.ui.theme.SocTextMuted
import com.example.ui.theme.SocTextPrimary
import com.example.ui.theme.SocTextSecondary
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalysisResultPanel(
    result: AnalizSonucu,
    deepAnalysis: DeepAnalysisResult?,
    onOpenReportCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val riskColor = riskColorFor(result.riskSeviyesi)
    val riskContainer = riskContainerFor(result.riskSeviyesi)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Risk Gauge & Score Breakdown Card
        SocCard(borderColor = riskColor.copy(alpha = 0.55f)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeader(
                    title = "Tehdit Analiz Sonucu",
                    subtitle = "${result.olayId} · ${result.kaynakKanal} · ${result.analizZamani}",
                    accentColor = riskColor
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AnimatedRiskGauge(
                        score = result.riskSkoru,
                        seviye = result.riskSeviyesi
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = riskContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, riskColor.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = "SINIFLANDIRMA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = riskColor
                                )
                                Text(
                                    text = result.dolandiricilikTuru.gorunenAd,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SocTextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        ScoreBreakdownBar(
                            label = "ML Naive Bayes (%40)",
                            value = result.mlKatkiPuani,
                            maxValue = 40.0,
                            barColor = CyberCyan,
                            trailingText = "${String.format(Locale.US, "%.1f", result.mlKatkiPuani)}/40 (%${String.format(Locale.US, "%.1f", result.mlOlasilik * 100.0)})"
                        )

                        ScoreBreakdownBar(
                            label = "Kural & IOC Motoru (%60)",
                            value = result.kuralKatkiPuani,
                            maxValue = 60.0,
                            barColor = riskColor,
                            trailingText = "${String.format(Locale.US, "%.1f", result.kuralKatkiPuani)}/60"
                        )
                    }
                }

                HorizontalDivider(color = SocBorder.copy(alpha = 0.6f))

                // Reasons
                Text(
                    text = "TESPİT NEDENLERİ",
                    style = MaterialTheme.typography.labelSmall,
                    color = SocTextMuted
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    result.nedenler.forEach { reason ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = riskColor,
                                modifier = Modifier.padding(top = 2.dp).size(15.dp)
                            )
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = SocTextPrimary
                            )
                        }
                    }
                }

                if (result.otomatikIhbarGerekli) {
                    Button(
                        onClick = onOpenReportCenter,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LeleRed,
                            contentColor = Color.White
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("go_to_report_center_button")
                    ) {
                        Icon(Icons.Default.Report, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Otomatik İhbar Taslağı Hazır — İhbar Merkezine Git",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // 2. Optional AI Deep Analysis Layer (when enabled)
        if (deepAnalysis != null) {
            SocCard(borderColor = CyberCyan.copy(alpha = 0.55f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "AI Derin İnceleme Katmanı",
                        subtitle = deepAnalysis.kaynakEtiketi,
                        accentColor = CyberCyan
                    )

                    if (deepAnalysis.firebaseGerekliUyarisi) {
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
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = AlertAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Canlı Gemini AI derin analizi için Firebase AI Logic etkinleştirilmelidir. Şu anda örnek sosyal mühendislik önizlemesi gösterilmektedir; yerel LeleSoftware Hibrit Motoru %100 aktif çalışmaktadır.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AlertAmber
                                )
                            }
                        }
                    }

                    Text(
                        text = deepAnalysis.ozet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SocTextPrimary
                    )

                    Text(
                        text = "SOSYAL MÜHENDİSLİK TAKTİKLERİ",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan
                    )
                    deepAnalysis.sosyalMuhendislikTaktikleri.forEach { taktik ->
                        Text(
                            text = "• $taktik",
                            style = MaterialTheme.typography.bodySmall,
                            color = SocTextSecondary
                        )
                    }

                    Text(
                        text = "ÖNERİLEN KORUMA ADIMLARI",
                        style = MaterialTheme.typography.labelSmall,
                        color = SafeEmerald
                    )
                    deepAnalysis.onerilenAdimlar.forEach { adim ->
                        Text(
                            text = "✓ $adim",
                            style = MaterialTheme.typography.bodySmall,
                            color = SocTextPrimary
                        )
                    }
                }
            }
        }

        // 3. IOC Findings Card
        val ioc = result.ioc
        val hasAnyIoc = ioc.supheliUrller.isNotEmpty() || ioc.urller.isNotEmpty() ||
            ioc.ibanlar.isNotEmpty() || ioc.kriptoAdresleri.isNotEmpty() || ioc.telefonlarMaskeli.isNotEmpty()

        SocCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(
                    title = "Çıkarılan Teknik Göstergeler (IOC)",
                    subtitle = "Typosquatting, TR IBAN Mod-97, Kripto Cüzdan & Maskeli Telefon",
                    accentColor = CyberCyan
                )

                if (!hasAnyIoc) {
                    Text(
                        text = "Metin içinde URL, doğrulanmış TR IBAN, kripto cüzdan adresi veya telefon numarası bulunmadı.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SocTextMuted
                    )
                }

                if (ioc.supheliUrller.isNotEmpty()) {
                    Text(
                        text = "ŞÜPHELİ / OLTALAMA URL ANALİZİ",
                        style = MaterialTheme.typography.labelSmall,
                        color = LeleRed
                    )
                    ioc.supheliUrller.forEach { urlItem ->
                        Surface(
                            color = SocSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, LeleRed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Link,
                                            contentDescription = null,
                                            tint = LeleRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = urlItem.url,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SocTextPrimary
                                        )
                                    }
                                    Surface(
                                        color = LeleRedContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "${urlItem.puan.toInt()}/100",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LeleRed,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    urlItem.bulgular.forEach { bulgu ->
                                        Surface(
                                            color = LeleRed.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = bulgu,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFFFB4B8),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (ioc.ibanlar.isNotEmpty()) {
                    IocChipGroup(
                        title = "DOĞRULANMIŞ TR IBAN (ISO 7064 MOD-97)",
                        items = ioc.ibanlar,
                        icon = Icons.Default.AccountBalance,
                        accent = AlertAmber,
                        container = AlertAmberContainer
                    )
                }

                if (ioc.kriptoAdresleri.isNotEmpty()) {
                    IocChipGroup(
                        title = "KRİPTO CÜZDAN ADRESLERİ (BTC / ETH / TRC20)",
                        items = ioc.kriptoAdresleri,
                        icon = Icons.Default.CurrencyBitcoin,
                        accent = CyberCyan,
                        container = CyberCyanContainer
                    )
                }

                if (ioc.telefonlarMaskeli.isNotEmpty()) {
                    IocChipGroup(
                        title = "KVKK MASKELİ TELEFON NUMARALARI",
                        items = ioc.telefonlarMaskeli,
                        icon = Icons.Default.PhoneLocked,
                        accent = SafeEmerald,
                        container = SafeEmeraldContainer
                    )
                }
            }
        }

        // 4. Turkish Law Mapping & Official Portals Card
        SocCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(
                    title = "T.C. Mevzuatı ve Resmi Başvuru Kanalları",
                    subtitle = "5237 TCK · 5651 sayılı Kanun · 6698 KVKK",
                    accentColor = LeleRed
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    result.ilgiliKanunlar.forEach { kanun ->
                        ClickableLinkCard(
                            title = kanun.madde,
                            subtitle = kanun.baslik,
                            url = kanun.kaynakUrl,
                            badgeText = "MEVZUAT REFERANSI",
                            accentColor = AlertAmber,
                            isLaw = true,
                            onClick = { openExternalUrl(context, kanun.kaynakUrl) },
                            testTag = "law_card_${kanun.kod}"
                        )
                    }
                }

                if (result.hedefIhbarKanallari.isNotEmpty()) {
                    HorizontalDivider(color = SocBorder.copy(alpha = 0.6f))
                    Text(
                        text = "RESMİ İHBAR PORTALLARI (DOKUNARAK AÇIN)",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        result.hedefIhbarKanallari.forEach { kanal ->
                            ClickableLinkCard(
                                title = kanal.kurum,
                                subtitle = kanal.kapsam,
                                url = kanal.ihbarUrl,
                                badgeText = "RESMİ BAŞVURU KANALI",
                                accentColor = CyberCyan,
                                isLaw = false,
                                onClick = { openExternalUrl(context, kanal.ihbarUrl) },
                                testTag = "portal_card_${kanal.kod}"
                            )
                        }
                    }
                }
            }
        }

        // 5. KVKK Masked Preview & SHA-256 Hash Seal Card
        SocCard(borderColor = SafeEmerald.copy(alpha = 0.4f)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "KVKK Maskeleme ve Adli Mühür",
                    subtitle = "6698 sayılı Kanun m. 4 & 12 veri minimizasyonu",
                    accentColor = SafeEmerald
                )

                Surface(
                    color = SocSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SocBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = SafeEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = result.maskeliIcerik,
                            style = MaterialTheme.typography.bodySmall,
                            color = SocTextPrimary
                        )
                    }
                }

                Surface(
                    color = SafeEmeraldContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SafeEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = SafeEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "DELİL SHA-256 ÖZETİ",
                                style = MaterialTheme.typography.labelSmall,
                                color = SafeEmerald
                            )
                            Text(
                                text = result.delilSha256,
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

@Composable
private fun IocChipGroup(
    title: String,
    items: List<String>,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    container: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
        items.forEach { value ->
            Surface(
                color = container,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = value,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = SocTextPrimary
                    )
                }
            }
        }
    }
}
