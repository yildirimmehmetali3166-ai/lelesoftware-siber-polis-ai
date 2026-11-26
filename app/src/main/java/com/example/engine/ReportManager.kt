package com.example.engine

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * LeleSoftware Siber Polis AI — İnsan Onaylı (HITL) Otomatik İhbar Paketi Üretici
 * ve Yetkili SOME/SOC Webhook Aktarım Yöneticisi.
 *
 * Kamu portallarına izinsiz otomatik bot gönderimi kesinlikle yapmaz.
 */
object ReportManager {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    fun resmiIhbarMetniOlustur(sonuc: AnalizSonucu): String {
        val kanunSatirlari = sonuc.ilgiliKanunlar.joinToString("\n") {
            "  - ${it.madde}: ${it.baslik}"
        }
        val kanalSatirlari = if (sonuc.hedefIhbarKanallari.isEmpty()) {
            "  - İhbar gerektiren yüksek riskli bulgu tespit edilmedi."
        } else {
            sonuc.hedefIhbarKanallari.joinToString("\n") {
                "  - ${it.kurum} (${it.ihbarUrl})"
            }
        }
        val nedenSatirlari = sonuc.nedenler.joinToString("\n") { "  - $it" }
        val supheliUrller = sonuc.ioc.supheliUrller.map { it.url }
        val yil = Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00")).get(Calendar.YEAR)

        return buildString {
            appendLine("======================================================================")
            appendLine("  ${BrandConstants.BRAND.uppercase(Locale.US)} — SİBER POLİS AI v${BrandConstants.VERSION}")
            appendLine("  SİBER OLAY VE DOLANDIRICILIK İHBAR BİLDİRİM TASLAĞI")
            appendLine("======================================================================")
            appendLine("Üretici Yazılım    : ${sonuc.ureticiEtiketi}")
            appendLine("Olay Kimliği       : ${sonuc.olayId}")
            appendLine("Kaynak Kanal       : ${sonuc.kaynakKanal}")
            appendLine("Gönderici (Maskeli): ${KvkkMasker.maskele(sonuc.gonderici)}")
            appendLine("Analiz Zamanı (TRT): ${sonuc.analizZamani}")
            appendLine("Risk Skoru / Düzey : ${sonuc.riskSkoru}/100 (${sonuc.riskSeviyesi.etiket})")
            appendLine("Sınıflandırma      : ${sonuc.dolandiricilikTuru.kod}")
            appendLine("Delil SHA-256 Özeti: ${sonuc.delilSha256}")
            appendLine()
            appendLine("1. İLGİLİ TÜRKİYE CUMHURİYETİ MEVZUATI:")
            appendLine(kanunSatirlari)
            appendLine()
            appendLine("2. ÖNERİLEN RESMİ İHBAR KANALLARI:")
            appendLine(kanalSatirlari)
            appendLine()
            appendLine("3. TEKNİK BULGULAR VE RİSK NEDENLERİ:")
            appendLine(nedenSatirlari)
            appendLine()
            appendLine("4. ÇIKARILAN TEKNİK GÖSTERGELER (IOC):")
            appendLine("  - Şüpheli URL'ler : $supheliUrller")
            appendLine("  - Doğrulanmış IBAN: ${sonuc.ioc.ibanlar}")
            appendLine("  - Kripto Adresleri: ${sonuc.ioc.kriptoAdresleri}")
            appendLine("  - Maskeli Telefon : ${sonuc.ioc.telefonlarMaskeli}")
            appendLine()
            appendLine("5. KVKK (6698 SAYILI KANUN) UYARINCA MASKELENMİŞ İÇERİK:")
            appendLine("  \"${sonuc.maskeliIcerik}\"")
            appendLine()
            appendLine("NOT: Bu belge ${BrandConstants.PRODUCT} tarafından üretilmiş ön analiz taslağıdır.")
            appendLine("Resmi başvuru öncesinde yetkili kişi tarafından doğrulanarak ilgili")
            appendLine("devlet portalına iletilmelidir.")
            appendLine("© $yil ${BrandConstants.BRAND} — Tüm Hakları Saklıdır.")
            append("======================================================================")
        }
    }

    fun ihbarJsonOlustur(sonuc: AnalizSonucu, prettyPrint: Boolean = true): String {
        val root = JSONObject().apply {
            put("uretici", BrandConstants.BRAND)
            put("yazilim", "${BrandConstants.PRODUCT} v${BrandConstants.VERSION}")
            put("olay_id", sonuc.olayId)
            put("kaynak_kanal", sonuc.kaynakKanal)
            put("gonderici_maskeli", KvkkMasker.maskele(sonuc.gonderici))
            put("analiz_zamani", sonuc.analizZamani)
            put("risk_skoru", sonuc.riskSkoru)
            put("risk_seviyesi", sonuc.riskSeviyesi.etiket)
            put("dolandiricilik_turu", sonuc.dolandiricilikTuru.kod)
            put("ml_olasilik", sonuc.mlOlasilik)
            put("delil_sha256", sonuc.delilSha256)
            put("otomatik_ihbar_gerekli", sonuc.otomatikIhbarGerekli)
            put("nedenler", JSONArray(sonuc.nedenler))
            put("ioc", JSONObject().apply {
                put("urller", JSONArray(sonuc.ioc.urller))
                put("supheli_urller", JSONArray().apply {
                    sonuc.ioc.supheliUrller.forEach { u ->
                        put(JSONObject().apply {
                            put("url", u.url)
                            put("host", u.host)
                            put("puan", u.puan)
                            put("bulgular", JSONArray(u.bulgular))
                        })
                    }
                })
                put("ibanlar", JSONArray(sonuc.ioc.ibanlar))
                put("kripto_adresleri", JSONArray(sonuc.ioc.kriptoAdresleri))
                put("telefonlar_maskeli", JSONArray(sonuc.ioc.telefonlarMaskeli))
            })
            put("ilgili_kanunlar", JSONArray().apply {
                sonuc.ilgiliKanunlar.forEach { k ->
                    put(JSONObject().apply {
                        put("madde", k.madde)
                        put("baslik", k.baslik)
                        put("kaynak_url", k.kaynakUrl)
                    })
                }
            })
            put("hedef_ihbar_kanallari", JSONArray().apply {
                sonuc.hedefIhbarKanallari.forEach { c ->
                    put(JSONObject().apply {
                        put("kurum", c.kurum)
                        put("ihbar_url", c.ihbarUrl)
                        put("kapsam", c.kapsam)
                    })
                }
            })
            put("maskeli_icerik", sonuc.maskeliIcerik)
        }
        return if (prettyPrint) root.toString(2) else root.toString()
    }

    fun exportAndShareFile(
        context: Context,
        fileName: String,
        content: String,
        mimeType: String,
        chooserTitle: String
    ): File {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${BrandConstants.PRODUCT} — $fileName")
            putExtra(Intent.EXTRA_TEXT, "${BrandConstants.PRODUCER_TAG} ihbar / adli delil çıktısı")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        return file
    }

    suspend fun webhookGonder(
        sonuc: AnalizSonucu,
        webhookUrl: String,
        simulasyonModu: Boolean,
        insanOnayi: Boolean
    ): WebhookGonderimSonucu {
        if (!sonuc.otomatikIhbarGerekli) {
            return WebhookGonderimSonucu(
                durum = "ATLANDI",
                mesaj = "Risk skoru ayarlı ihbar eşiğinin altında."
            )
        }

        if (simulasyonModu || webhookUrl.isBlank()) {
            return WebhookGonderimSonucu(
                durum = "TASLAK_HAZIRLANDI",
                mesaj = "${BrandConstants.BRAND} resmi ihbar paketi hazırlandı (Simülasyon Modu aktif — ağ gönderimi yapılmadı)."
            )
        }

        if (!insanOnayi) {
            return WebhookGonderimSonucu(
                durum = "ONAY_BEKLENIYOR",
                mesaj = "Yetkili SOME/SOC webhook aktarımı için İnsan Onayı (HITL) kutucuğu zorunludur."
            )
        }

        val trimmedUrl = webhookUrl.trim()
        if (!trimmedUrl.startsWith("https://") && !trimmedUrl.startsWith("http://")) {
            return WebhookGonderimSonucu(
                durum = "GECERSIZ_URL",
                mesaj = "Webhook URL'si 'https://' veya 'http://' ile başlamalıdır."
            )
        }

        val forbiddenPortals = listOf("siberguvenlik.gov.tr", "egm.gov.tr", "ihbarweb.org.tr", "turkiye.gov.tr")
        if (forbiddenPortals.any { trimmedUrl.lowercase(Locale.US).contains(it) }) {
            return WebhookGonderimSonucu(
                durum = "ENGELLENDI",
                mesaj = "Güvenlik politikası gereği kamu portallarına otomatik bot gönderimi yasaktır. Yalnızca yetkili SOME/SOC webhook adresleri kullanılabilir."
            )
        }

        val payloadJson = ihbarJsonOlustur(sonuc, prettyPrint = false)
        return withContext(Dispatchers.IO) {
            try {
                val requestBody = payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url(trimmedUrl)
                    .post(requestBody)
                    .header("User-Agent", "LeleSoftware-SiberPolisAI/${BrandConstants.VERSION}")
                    .header("X-Powered-By", BrandConstants.BRAND)
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        WebhookGonderimSonucu(
                            durum = "WEBHOOK_GONDERILDI",
                            httpKodu = response.code,
                            webhookGonderildi = true,
                            mesaj = "Yetkili SOME/SOC webhook'una başarıyla aktarıldı (HTTP ${response.code})."
                        )
                    } else {
                        WebhookGonderimSonucu(
                            durum = "WEBHOOK_HATASI",
                            httpKodu = response.code,
                            webhookGonderildi = false,
                            mesaj = "Webhook sunucusu hata döndürdü: HTTP ${response.code} ${response.message}"
                        )
                    }
                }
            } catch (e: Exception) {
                WebhookGonderimSonucu(
                    durum = "WEBHOOK_HATASI",
                    webhookGonderildi = false,
                    mesaj = "Webhook bağlantı hatası: ${e.localizedMessage ?: e.javaClass.simpleName}"
                )
            }
        }
    }
}
