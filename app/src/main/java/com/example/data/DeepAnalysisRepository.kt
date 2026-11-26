package com.example.data

import com.example.engine.AnalizSonucu
import com.example.engine.DeepAnalysisResult
import com.example.engine.DolandiricilikTuru

/**
 * İsteğe bağlı ikincil yapay zeka derin analiz katmanı arayüzü.
 * Firebase AI Logic etkinleştirildiğinde canlı Gemini modeli bu arayüze bağlanır.
 */
interface DeepAnalysisRepository {
    suspend fun derinAnalizUret(sonuc: AnalizSonucu): DeepAnalysisResult
}

/**
 * Firebase AI Logic devre dışı bırakıldığında (kullanıcı kurulumu reddettiğinde)
 * çalışan açıkça etiketlenmiş örnek önizleme sağlayıcısı.
 * Yerel LeleSoftware Hibrit Tespit Motoru tam işlevsel olarak çalışmaya devam eder.
 */
class PlaceholderDeepAnalysisRepository : DeepAnalysisRepository {

    override suspend fun derinAnalizUret(sonuc: AnalizSonucu): DeepAnalysisResult {
        val (ozet, taktikler, adimlar) = when (sonuc.dolandiricilikTuru) {
            DolandiricilikTuru.OLTALAMA_KAMU -> Triple(
                "Örnek İkincil Analiz: Kamu kurumu otoritesi ve zaman baskısı kullanılarak hedefin sahte alan adına yönlendirilmesi amaçlanıyor.",
                listOf(
                    "Otorite Taklidi: e-Devlet, vergi veya icra söylemiyle sorgulamayı bastırma.",
                    "Sahte Alan Adı Yönlendirmesi: Resmi uzantı (.gov.tr) yerine taklit alan adı kullanımı.",
                    "Yapay Aciliyet: 'Son gün bugün' vurgusuyla hızlı ve dikkatsiz işlem yaptırma."
                ),
                listOf(
                    "Mesajdaki bağlantıya kesinlikle tıklamayın; resmi işlemleri yalnızca turkiye.gov.tr veya resmi mobil uygulamadan kontrol edin.",
                    "Zararlı alan adını USOM (siberguvenlik.gov.tr/ihbar) üzerinden bildirin."
                )
            )
            DolandiricilikTuru.YAPAY_ZEKA_DEEPFAKE -> Triple(
                "Örnek İkincil Analiz: Aile/yakın kişi taklidi ve duygusal aciliyet kurgusu ile hızlı para transferi (FAST/IBAN) hedefleniyor.",
                listOf(
                    "Duygusal Manipülasyon: 'Kırık telefon / ameliyat / acil durum' senaryosuyla panik oluşturma.",
                    "İzolasyon Baskısı: 'Kimseye söyleme' ifadesiyle ikinci doğrulamayı engelleme.",
                    "Doğrudan Ödeme Yönlendirmesi: Üçüncü şahıs IBAN'ına anında transfer talebi."
                ),
                listOf(
                    "Transfer yapmadan önce yakınınızı bilinen eski telefon numarasından veya görüntülü arayarak teyit edin.",
                    "Tespit edilen IBAN ve mesaj kayıtlarını EGM Siber Suçlarla Mücadele portalına ihbar edin."
                )
            )
            DolandiricilikTuru.YATIRIM_KRIPTO -> Triple(
                "Örnek İkincil Analiz: Gerçek dışı yüksek kazanç vaadi ve VIP grup çağrısıyla kripto varlık transferi hedefleniyor.",
                listOf(
                    "Garanti Getiri Tuzağı: Piyasa gerçekleriyle bağdaşmayan günlük sabit kazanç vaadi.",
                    "Sosyal Kanıt & VIP İllüzyonu: Özel grup/yapay zeka bot algısıyla güven oluşturma.",
                    "Geri Dönüşsüz Transfer: Kripto cüzdan adresine doğrudan varlık aktarımı."
                ),
                listOf(
                    "SPK lisansı bulunmayan kişi veya gruplara kripto/nakit transferi yapmayın.",
                    "Cüzdan adresini ve sosyal medya hesabını delil paketiyle birlikte EGM Siber'e bildirin."
                )
            )
            DolandiricilikTuru.OLTALAMA_BANKA -> Triple(
                "Örnek İkincil Analiz: Banka güvenlik alarmı veya kart/SMS kodu talebiyle finansal hesap ele geçirme girişimi görülüyor.",
                listOf(
                    "Korku ve Hesap Kaybı Baskısı: 'Hesabınız bloke edilecek' uyarısıyla panik tetikleme.",
                    "Kimlik Bilgisi Avı: Kart numarası, CVV veya tek kullanımlık SMS doğrulama kodu isteme."
                ),
                listOf(
                    "SMS doğrulama kodunu ve CVV bilgisini hiçbir banka görevlisiyle paylaşmayın.",
                    "Kartınızın arkasındaki resmi çağrı merkezini kendiniz arayarak durumu doğrulayın."
                )
            )
            DolandiricilikTuru.MESRU -> Triple(
                "Örnek İkincil Analiz: Metin olağan kurumsal/kişisel iletişim kalıplarıyla uyumlu görünüyor; belirgin sosyal mühendislik baskısı saptanmadı.",
                listOf(
                    "Baskı veya aciliyet dili tespit edilmedi.",
                    "Şüpheli kimlik/ödeme yönlendirmesi bulunmadı."
                ),
                listOf(
                    "Her zaman olduğu gibi bilinmeyen ek dosyaları açmadan önce gönderici adresini göz ucuyla doğrulayın."
                )
            )
            DolandiricilikTuru.GENEL_DOLANDIRICILIK -> Triple(
                "Örnek İkincil Analiz: Birden fazla şüpheli kalıp ve potansiyel dolandırıcılık göstergesi tespit edildi.",
                listOf(
                    "Doğrulanmamış gönderici ve şüpheli yönlendirme kalıpları."
                ),
                listOf(
                    "Kişisel veri, şifre veya ödeme bilgisi paylaşmayın; ihbar taslağını inceleyerek ilgili kanala bildirin."
                )
            )
        }

        return DeepAnalysisResult(
            ozet = ozet,
            sosyalMuhendislikTaktikleri = taktikler,
            onerilenAdimlar = adimlar,
            firebaseGerekliUyarisi = true,
            kaynakEtiketi = "Örnek Önizleme (Canlı Gemini AI için Firebase AI Logic gerekir)"
        )
    }
}
