package com.example.engine

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object BrandConstants {
    const val BRAND = "LeleSoftware"
    const val PRODUCT = "LeleSoftware Siber Polis AI"
    const val VERSION = "2.0.0"
    const val PRODUCER_TAG = "$BRAND | $PRODUCT v$VERSION"
    const val HEADER_SUBTITLE = "LeleSoftware Gururla Sunar"

    fun currentTrtIsoTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss+03:00", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("GMT+03:00")
        return sdf.format(Date())
    }

    fun generateEventId(): String {
        val sdf = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("GMT+03:00")
        return "LS-${sdf.format(Date())}"
    }
}

enum class RiskSeviyesi(val etiket: String) {
    DUSUK("DÜŞÜK"),
    ORTA("ORTA"),
    YUKSEK("YÜKSEK"),
    KRITIK("KRİTİK")
}

enum class DolandiricilikTuru(val kod: String, val gorunenAd: String) {
    MESRU("MEŞRU_ICERIK", "Meşru İçerik"),
    OLTALAMA_KAMU("OLTALAMA_KAMU_TAKLIDI", "Kamu Kurumu Taklidi / Oltalama"),
    OLTALAMA_BANKA("OLTALAMA_BANKA_FINANS", "Banka / Finans Oltalama"),
    YAPAY_ZEKA_DEEPFAKE("YAPAY_ZEKA_SES_GORUNTU_KLONLAMA", "Yapay Zeka / Ses Klonlama (Deepfake)"),
    YATIRIM_KRIPTO("SAHTE_YATIRIM_KRIPTO", "Sahte Yatırım / Kripto Dolandırıcılığı"),
    GENEL_DOLANDIRICILIK("GENEL_INTERNET_DOLANDIRICILIGI", "Genel İnternet Dolandırıcılığı")
}

data class OlayGirdisi(
    val olayId: String,
    val kaynakKanal: String,
    val gonderici: String,
    val icerik: String,
    val urlListesi: List<String> = emptyList(),
    val tespitZamani: String = BrandConstants.currentTrtIsoTimestamp()
)

data class SupheliUrlAnalizi(
    val url: String,
    val host: String,
    val puan: Double,
    val bulgular: List<String>
)

data class IOCBulgular(
    val urller: List<String>,
    val supheliUrller: List<SupheliUrlAnalizi>,
    val ibanlar: List<String>,
    val kriptoAdresleri: List<String>,
    val telefonlarMaskeli: List<String>
)

data class MevzuatReferansi(
    val kod: String,
    val madde: String,
    val baslik: String,
    val kaynakUrl: String
)

data class ResmiKanal(
    val kod: String,
    val kurum: String,
    val ihbarUrl: String,
    val bilgiUrl: String,
    val kapsam: String
)

data class AnalizSonucu(
    val olayId: String,
    val kaynakKanal: String,
    val gonderici: String,
    val riskSkoru: Double,
    val riskSeviyesi: RiskSeviyesi,
    val dolandiricilikTuru: DolandiricilikTuru,
    val mlOlasilik: Double,
    val mlKatkiPuani: Double,
    val kuralKatkiPuani: Double,
    val nedenler: List<String>,
    val ioc: IOCBulgular,
    val ilgiliKanunlar: List<MevzuatReferansi>,
    val hedefIhbarKanallari: List<ResmiKanal>,
    val maskeliIcerik: String,
    val delilSha256: String,
    val otomatikIhbarGerekli: Boolean,
    val analizZamani: String,
    val ureticiEtiketi: String = BrandConstants.PRODUCER_TAG
)

data class DemoSenaryo(
    val id: String,
    val baslik: String,
    val kisaAciklama: String,
    val kanal: String,
    val gonderici: String,
    val icerik: String
)

data class SelfTestSonucu(
    val ad: String,
    val gecti: Boolean,
    val detay: String,
    val sureMs: Long
)

data class DeepAnalysisResult(
    val ozet: String,
    val sosyalMuhendislikTaktikleri: List<String>,
    val onerilenAdimlar: List<String>,
    val firebaseGerekliUyarisi: Boolean,
    val kaynakEtiketi: String
)

data class WebhookGonderimSonucu(
    val durum: String,
    val uretici: String = BrandConstants.BRAND,
    val mesaj: String,
    val httpKodu: Int? = null,
    val webhookGonderildi: Boolean = false
)
