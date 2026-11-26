package com.example.engine

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/**
 * LeleSoftware Laplace yumuşatmalı Multinomial Naive Bayes metin sınıflandırıcısı.
 */
class NaiveBayesDolandiricilikModeli(private val alpha: Double = 1.0) {

    private val sinifSayilari = mutableMapOf(0 to 0, 1 to 0)
    private val kelimeSayilari = mutableMapOf(
        0 to mutableMapOf<String, Int>(),
        1 to mutableMapOf<String, Int>()
    )
    private val toplamKelime = mutableMapOf(0 to 0, 1 to 0)
    private val sozluk = mutableSetOf<String>()

    var eklenenEgitimOrnekSayisi: Int = 0
        private set

    init {
        egit(VARSAYILAN_EGITIM_VERISI, kullaniciOrnegi = false)
    }

    fun toplamBelgeSayisi(): Int = (sinifSayilari[0] ?: 0) + (sinifSayilari[1] ?: 0)

    fun sozlukBoyutu(): Int = sozluk.size

    fun egit(veriSeti: List<Pair<String, Int>>, kullaniciOrnegi: Boolean = true) {
        for ((metin, etiket) in veriSeti) {
            if (etiket != 0 && etiket != 1) continue
            sinifSayilari[etiket] = (sinifSayilari[etiket] ?: 0) + 1
            val harita = kelimeSayilari.getValue(etiket)
            for (token in IocAnalyzer.metinTokenize(metin)) {
                sozluk.add(token)
                harita[token] = (harita[token] ?: 0) + 1
                toplamKelime[etiket] = (toplamKelime[etiket] ?: 0) + 1
            }
            if (kullaniciOrnegi) {
                eklenenEgitimOrnekSayisi++
            }
        }
    }

    /**
     * Metnin dolandırıcılık olma olasılığını [0.0, 1.0] aralığında döndürür.
     */
    fun olasilikTahminEt(metin: String): Double {
        val toplamBelge = toplamBelgeSayisi()
        if (toplamBelge == 0) return 0.5

        val tokenlar = IocAnalyzer.metinTokenize(metin)
        val sozlukBoyutu = max(sozluk.size, 1)

        val logOlasiliklar = DoubleArray(2)
        for (sinif in 0..1) {
            var logP = ln(((sinifSayilari[sinif] ?: 0) + alpha) / (toplamBelge + 2.0 * alpha))
            val payda = (toplamKelime[sinif] ?: 0) + alpha * sozlukBoyutu
            val harita = kelimeSayilari.getValue(sinif)
            for (token in tokenlar) {
                val sayim = harita[token] ?: 0
                logP += ln((sayim + alpha) / payda)
            }
            logOlasiliklar[sinif] = logP
        }

        val maksLog = max(logOlasiliklar[0], logOlasiliklar[1])
        val p0 = exp(logOlasiliklar[0] - maksLog)
        val p1 = exp(logOlasiliklar[1] - maksLog)
        return p1 / (p0 + p1)
    }

    companion object {
        val VARSAYILAN_EGITIM_VERISI: List<Pair<String, Int>> = listOf(
            // Dolandırıcılık (1)
            "e-devlet vergi iadesi hak kazandınız hemen linke tıklayın kart bilgilerinizi girin" to 1,
            "hakkınızda icra takibi başlatılmıştır uzlaşma için hemen verilen ibana ödeme yapın" to 1,
            "hesabınız bloke edildi kimlik doğrulama için şifrenizi ve sms kodunu paylaşın" to 1,
            "yapay zeka destekli kripto yatırım botu ile günde yüzde 30 garanti kazanç hemen katıl" to 1,
            "anne telefonum kırıldı bu yeni numaram acil bu ibana para gönder lütfen kimseye söyleme" to 1,
            "ptt kargo adres hatası teslimat için 14 tl gümrük ücreti ödeyin tıklayın" to 1,
            "savcılık soruşturması adınız terör örgütüne karıştı güvenlik için altın ve parayı teslim edin" to 1,
            "borsa tüyosu vip whatsapp grubu yüksek getiri garantisi hemen üye ol para yatır" to 1,
            "banka promosyon iadesi tanımlandı kredi kartı numaranızı ve cvv kodunu doğrulayın" to 1,
            "sesli arama yaptım ulaşamadım acil ameliyat parası lazım bu hesaba fast ile at" to 1,
            "çekilişten telefon kazandınız vergi harcı ödeyerek hemen teslim alın" to 1,
            "e-devlet hgs borcunuz var son gün bugün haciz gelmeden hemen öde" to 1,
            // Meşru (0)
            "yarın saat 14:00 toplantı notlarını paylaştım inceleyip geri bildirim verir misiniz" to 0,
            "siparişiniz kargoya verildi takip numaranız ile resmi uygulamadan izleyebilirsiniz" to 0,
            "doğum günün kutlu olsun akşam yemekte görüşmek üzere" to 0,
            "faturanızın son ödeme tarihi 28 kasım otomatik ödeme talimatınız bulunmaktadır" to 0,
            "proje sunum dosyasını güncelledim ekte paylaşıyorum iyi çalışmalar" to 0,
            "randevunuz yarın sabah 10:30 olarak onaylanmıştır iyi günler dileriz" to 0,
            "kütüphane kitap iade süreniz 3 gün sonra dolacaktır uzatmak için sisteme girebilirsiniz" to 0,
            "hafta sonu istanbul hava durumu güneşli olacak yürüyüş planı yapalım mı" to 0,
            "aylık bültenimize hoş geldiniz yeni makalelerimizi web sitemizden okuyabilirsiniz" to 0,
            "elektrik kesintisi bakım çalışması nedeniyle saat 13:00 ile 15:00 arası planlanmıştır" to 0
        )
    }
}

/**
 * LeleSoftware Siber Polis AI — Hibrit (ML %40 + Kural/IOC %60) tespit motoru.
 */
class SiberPolisAI(
    val mlModel: NaiveBayesDolandiricilikModeli = NaiveBayesDolandiricilikModeli()
) {

    private val aiDeepfakeDesenleri = listOf(
        Regex("""ses(ini|imi)\s+duy"""),
        Regex("""telefonum\s+kırıldı"""),
        Regex("""yeni\s+numaram"""),
        Regex("""acil\s+(para|ameliyat|kefalet|destek)"""),
        Regex("""kimseye\s+söyleme"""),
        Regex("""görüntülü\s+aramada"""),
        Regex("""ses\s+klon""")
    )

    private val kamuTaklidiDesenleri = listOf(
        Regex("""e-?devlet"""),
        Regex("""vergi\s+iadesi"""),
        Regex("""icra\s+takibi"""),
        Regex("""savcılık"""),
        Regex("""emniyet"""),
        Regex("""hgs\s+borc"""),
        Regex("""mahkeme\s+dosya"""),
        Regex("""ptt\s+kargo""")
    )

    private val bankaFinansDesenleri = listOf(
        Regex("""kredi\s+kart"""),
        Regex("""cvv"""),
        Regex("""sms\s+kod"""),
        Regex("""hesabınız\s+bloke"""),
        Regex("""promosyon\s+iadesi"""),
        Regex("""fast\s+ile"""),
        Regex("""iban""")
    )

    private val yatirimKriptoDesenleri = listOf(
        Regex("""garanti\s+kazanç"""),
        Regex("""yüzde\s+\d+\s+kâr"""),
        Regex("""yüksek\s+getiri"""),
        Regex("""kripto"""),
        Regex("""borsa\s+tüyo"""),
        Regex("""vip\s+gru[bp]"""),
        Regex("""kaldıraçlı"""),
        Regex("""yapay\s+zeka\s+bot"""),
        Regex("""yatırım\s+yap""")
    )

    private val aciliyetDesenleri = listOf(
        Regex("""hemen\s+tıkla"""),
        Regex("""son\s+gün"""),
        Regex("""acil"""),
        Regex("""derhal"""),
        Regex("""dakika\s+içinde"""),
        Regex("""bloke\s+edilecek""")
    )

    fun analizEt(olay: OlayGirdisi, ihbarEsigi: Double = 70.0): AnalizSonucu {
        val metinKucuk = IocAnalyzer.turkceKucult(olay.icerik)
        val mlOlasilik = mlModel.olasilikTahminEt(olay.icerik)
        val ioc = IocAnalyzer.iocCikar(olay.icerik, olay.urlListesi)

        val nedenler = mutableListOf<String>()
        var kuralPuani = 0.0

        val deepfakeEslesme = aiDeepfakeDesenleri.count { it.containsMatchIn(metinKucuk) }
        val kamuEslesme = kamuTaklidiDesenleri.count { it.containsMatchIn(metinKucuk) }
        val bankaEslesme = bankaFinansDesenleri.count { it.containsMatchIn(metinKucuk) }
        var yatirimEslesme = yatirimKriptoDesenleri.count { it.containsMatchIn(metinKucuk) }
        val aciliyetEslesme = aciliyetDesenleri.count { it.containsMatchIn(metinKucuk) }

        if (deepfakeEslesme > 0) {
            kuralPuani += min(deepfakeEslesme * 20.0, 45.0)
            nedenler.add("Yapay zeka / sosyal mühendislik acil para veya kimlik taklidi göstergesi ($deepfakeEslesme eşleşme)")
        }
        if (kamuEslesme > 0) {
            kuralPuani += min(kamuEslesme * 18.0, 40.0)
            nedenler.add("Kamu kurumu / adli makam taklidi göstergesi ($kamuEslesme eşleşme)")
        }
        if (bankaEslesme > 0) {
            kuralPuani += min(bankaEslesme * 15.0, 35.0)
            nedenler.add("Banka / finansal kimlik bilgisi talebi ($bankaEslesme eşleşme)")
        }
        if (yatirimEslesme > 0) {
            kuralPuani += min(yatirimEslesme * 18.0, 40.0)
            nedenler.add("Sahte yatırım / kripto yüksek kazanç vaadi ($yatirimEslesme eşleşme)")
        }
        if (aciliyetEslesme > 0) {
            kuralPuani += min(aciliyetEslesme * 10.0, 20.0)
            nedenler.add("Yapay aciliyet ve baskı dili tespit edildi")
        }

        if (ioc.supheliUrller.isNotEmpty()) {
            val maksUrlPuan = ioc.supheliUrller.maxOf { it.puan }
            kuralPuani += maksUrlPuan * 0.55
            nedenler.add("${ioc.supheliUrller.size} adet şüpheli/oltalama URL tespit edildi")
        }
        if (ioc.ibanlar.isNotEmpty()) {
            kuralPuani += 15.0
            nedenler.add("Doğrulanmış TR IBAN numarası içeriyor (${ioc.ibanlar.size} adet)")
        }
        if (ioc.kriptoAdresleri.isNotEmpty()) {
            kuralPuani += 20.0
            yatirimEslesme += 1
            nedenler.add("Kripto para cüzdan adresi içeriyor (${ioc.kriptoAdresleri.size} adet)")
        }

        val mlKatki = round((mlOlasilik * 40.0) * 100.0) / 100.0
        val kuralKatki = round(min(kuralPuani, 60.0) * 100.0) / 100.0
        val hibritSkor = min(round(((mlOlasilik * 40.0) + min(kuralPuani, 60.0)) * 100.0) / 100.0, 100.0)

        if (mlOlasilik >= 0.70) {
            val yuzde = String.format(java.util.Locale.US, "%.1f", mlOlasilik * 100.0)
            nedenler.add("Yapay zeka metin sınıflandırıcısı yüksek dolandırıcılık olasılığı verdi (%$yuzde)")
        }

        val seviye = when {
            hibritSkor >= 85.0 -> RiskSeviyesi.KRITIK
            hibritSkor >= 70.0 -> RiskSeviyesi.YUKSEK
            hibritSkor >= 40.0 -> RiskSeviyesi.ORTA
            else -> RiskSeviyesi.DUSUK
        }

        val tur = turBelirle(
            skor = hibritSkor,
            deepfake = deepfakeEslesme,
            kamu = kamuEslesme,
            banka = bankaEslesme,
            yatirim = yatirimEslesme,
            supheliUrl = ioc.supheliUrller.isNotEmpty()
        )
        val (kanunlar, kanallar) = TurkishLawMapper.mevzuatVeKanalEslestir(tur, ioc)

        val maskeli = KvkkMasker.maskele(olay.icerik)
        val delilOzeti = "${BrandConstants.BRAND}|${olay.olayId}|${olay.tespitZamani}|${olay.kaynakKanal}|${olay.icerik}"
        val delilSha256 = KvkkMasker.sha256Hex(delilOzeti)

        return AnalizSonucu(
            olayId = olay.olayId,
            kaynakKanal = olay.kaynakKanal,
            gonderici = olay.gonderici,
            riskSkoru = hibritSkor,
            riskSeviyesi = seviye,
            dolandiricilikTuru = tur,
            mlOlasilik = round(mlOlasilik * 10000.0) / 10000.0,
            mlKatkiPuani = mlKatki,
            kuralKatkiPuani = kuralKatki,
            nedenler = nedenler.ifEmpty { listOf("Belirgin dolandırıcılık göstergesi tespit edilmedi") },
            ioc = ioc,
            ilgiliKanunlar = kanunlar,
            hedefIhbarKanallari = kanallar,
            maskeliIcerik = maskeli,
            delilSha256 = delilSha256,
            otomatikIhbarGerekli = hibritSkor >= ihbarEsigi,
            analizZamani = BrandConstants.currentTrtIsoTimestamp()
        )
    }

    private fun turBelirle(
        skor: Double,
        deepfake: Int,
        kamu: Int,
        banka: Int,
        yatirim: Int,
        supheliUrl: Boolean
    ): DolandiricilikTuru {
        if (skor < 40.0) return DolandiricilikTuru.MESRU
        val kategoriler = listOf(
            deepfake to DolandiricilikTuru.YAPAY_ZEKA_DEEPFAKE,
            kamu to DolandiricilikTuru.OLTALAMA_KAMU,
            yatirim to DolandiricilikTuru.YATIRIM_KRIPTO,
            banka to DolandiricilikTuru.OLTALAMA_BANKA
        )
        val enYuksek = kategoriler.maxBy { it.first }
        if (enYuksek.first > 0) return enYuksek.second
        if (supheliUrl) return DolandiricilikTuru.OLTALAMA_BANKA
        return DolandiricilikTuru.GENEL_DOLANDIRICILIK
    }

    companion object {
        val DEMO_SENARYOLARI: List<DemoSenaryo> = listOf(
            DemoSenaryo(
                id = "LS-DEMO-001",
                baslik = "Sahte e-Devlet",
                kisaAciklama = "Vergi iadesi + typosquatting URL",
                kanal = "SMS",
                gonderici = "+905551112233",
                icerik = "Sayın vatandaşımız, e-Devlet vergi iadesi tanımlandı. Son gün bugün! Hemen tıklayın: http://turkiye-gov-iade.xyz/dogrula"
            ),
            DemoSenaryo(
                id = "LS-DEMO-002",
                baslik = "Deepfake / Acil IBAN",
                kisaAciklama = "Ses klonlama + TR IBAN FAST talebi",
                kanal = "WhatsApp",
                gonderici = "+905441234567",
                icerik = "Anne telefonum kırıldı bu yeni numaram, acil ameliyat parası lazım. Kimseye söyleme hemen TR330006100519786457841326 hesabına FAST ile gönder."
            ),
            DemoSenaryo(
                id = "LS-DEMO-003",
                baslik = "Sahte Kripto Bot",
                kisaAciklama = "VIP grup + ETH cüzdan adresi",
                kanal = "Sosyal Medya",
                gonderici = "@vip_kripto_bot",
                icerik = "Yapay zeka bot ile günde yüzde 30 garanti kazanç! VIP grubumuza katıl, 0x742d35Cc6634C0532925a3b844Bc454e4438f44e adresine yatırım yap."
            ),
            DemoSenaryo(
                id = "LS-DEMO-004",
                baslik = "Meşru Mesaj",
                kisaAciklama = "Kurumsal toplantı bilgilendirmesi",
                kanal = "E-Posta",
                gonderici = "bildirim@lelesoftware.com.tr",
                icerik = "Yarın saat 10:30 toplantımız için sunum dosyasını güncelledim, iyi çalışmalar."
            )
        )
    }
}
