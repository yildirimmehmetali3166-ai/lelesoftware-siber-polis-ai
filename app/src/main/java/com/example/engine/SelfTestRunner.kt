package com.example.engine

/**
 * siber_polis_ai.py içindeki tüm birim testlerini gerçek zamanlı olarak
 * uygulama içinde çalıştıran LeleSoftware Sistem Öz-Tanılama (Self-Test) modülü.
 */
object SelfTestRunner {

    fun tumTestleriCalistir(vaultIntegrityResult: Boolean? = null): List<SelfTestSonucu> {
        val sonuclar = mutableListOf<SelfTestSonucu>()

        // 1. Marka Etiketi Testi
        sonuclar.add(runTest("LeleSoftware Marka & Sürüm Etiketi") {
            val ok = BrandConstants.BRAND == "LeleSoftware" &&
                BrandConstants.VERSION == "2.0.0" &&
                BrandConstants.PRODUCER_TAG.contains("LeleSoftware")
            ok to if (ok) "Üretici: ${BrandConstants.PRODUCER_TAG}" else "Marka sabiti uyuşmuyor"
        })

        // 2. TR IBAN ISO 7064 Mod-97 Doğrulama
        sonuclar.add(runTest("TR IBAN ISO 7064 Mod-97 Doğrulama") {
            val gecerli = IocAnalyzer.trIbanDogrula("TR330006100519786457841326")
            val gecersiz = !IocAnalyzer.trIbanDogrula("TR000000000000000000000000")
            val ok = gecerli && gecersiz
            ok to if (ok) "Geçerli TR IBAN kabul, geçersiz IBAN reddedildi" else "Mod-97 doğrulaması başarısız"
        })

        // 3. KVKK Veri Maskeleme
        sonuclar.add(runTest("6698 KVKK Veri Maskeleme (Tel/E-Posta/Kart)") {
            val metin = "İletişim: 0532 123 45 67, ahmet.yilmaz@ornek.com ve kart 4543 1234 5678 9012"
            val maskeli = KvkkMasker.maskele(metin)
            val ok = !maskeli.contains("123 45") &&
                maskeli.contains("ah***@ornek.com") &&
                maskeli.contains("4543-****-****-9012")
            ok to "Çıktı: $maskeli"
        })

        // 4. Oltalama, Typosquatting & Mevzuat Eşleştirme
        sonuclar.add(runTest("Oltalama (e-Devlet) + Typosquatting + Mevzuat") {
            val motor = SiberPolisAI()
            val olay = OlayGirdisi(
                olayId = "SELFTEST-001",
                kaynakKanal = "SMS",
                gonderici = "Bilinmeyen",
                icerik = "e-Devlet vergi iadesi hak kazandınız! Son gün bugün, hemen tıklayın: http://turkiye-gov-iade.xyz/giris ve kart bilgilerinizi doğrulayın."
            )
            val sonuc = motor.analizEt(olay, ihbarEsigi = 70.0)
            val ok = sonuc.riskSkoru >= 70.0 &&
                sonuc.otomatikIhbarGerekli &&
                sonuc.dolandiricilikTuru == DolandiricilikTuru.OLTALAMA_KAMU &&
                sonuc.ilgiliKanunlar.any { it.kod == "TCK_158_1_E" } &&
                sonuc.ioc.supheliUrller.isNotEmpty()
            ok to "Skor: ${sonuc.riskSkoru}/100 (${sonuc.riskSeviyesi.etiket}) · Tür: ${sonuc.dolandiricilikTuru.kod}"
        })

        // 5. Kripto / Sahte Yatırım Sınıflandırması
        sonuclar.add(runTest("Sahte Kripto / Yatırım Bot Sınıflandırması") {
            val motor = SiberPolisAI()
            val olay = OlayGirdisi(
                olayId = "SELFTEST-002",
                kaynakKanal = "Sosyal Medya",
                gonderici = "@vip_kripto_bot",
                icerik = "Yapay zeka bot ile günde yüzde 30 garanti kazanç! VIP grubumuza katıl, 0x742d35Cc6634C0532925a3b844Bc454e4438f44e adresine yatırım yap."
            )
            val sonuc = motor.analizEt(olay, ihbarEsigi = 70.0)
            val ok = sonuc.dolandiricilikTuru == DolandiricilikTuru.YATIRIM_KRIPTO &&
                sonuc.otomatikIhbarGerekli &&
                sonuc.ioc.kriptoAdresleri.isNotEmpty()
            ok to "Skor: ${sonuc.riskSkoru}/100 · ETH IOC: ${sonuc.ioc.kriptoAdresleri.size} adet"
        })

        // 6. Meşru Mesaj Düşük Risk Testi
        sonuclar.add(runTest("Meşru Mesaj Düşük Risk Kontrolü") {
            val motor = SiberPolisAI()
            val olay = OlayGirdisi(
                olayId = "SELFTEST-003",
                kaynakKanal = "E-Posta",
                gonderici = "ekip@lelesoftware.com.tr",
                icerik = "Yarın saat 14:00 toplantı notlarını paylaştım, inceleyip geri bildirim verir misiniz?"
            )
            val sonuc = motor.analizEt(olay, ihbarEsigi = 70.0)
            val ok = sonuc.riskSkoru < 40.0 &&
                !sonuc.otomatikIhbarGerekli &&
                sonuc.dolandiricilikTuru == DolandiricilikTuru.MESRU
            ok to "Skor: ${sonuc.riskSkoru}/100 (${sonuc.riskSeviyesi.etiket}) · Yanlış pozitif yok"
        })

        // 7. SHA-256 Delil Zinciri Bütünlüğü Testi
        sonuclar.add(runTest("SHA-256 Adli Delil Zinciri Doğrulaması") {
            val h0 = "0".repeat(64)
            val h1 = KvkkMasker.sha256Hex("$h0|ST-1|2026-11-26T00:00:00+03:00|{\"test\":1}")
            val h2 = KvkkMasker.sha256Hex("$h1|ST-2|2026-11-26T00:01:00+03:00|{\"test\":2}")
            val h2Check = KvkkMasker.sha256Hex("$h1|ST-2|2026-11-26T00:01:00+03:00|{\"test\":2}")
            val kriptoOk = h1.length == 64 && h2 == h2Check && h1 != h2
            val kasaOk = vaultIntegrityResult ?: true
            val ok = kriptoOk && kasaOk
            val kasaMetin = when (vaultIntegrityResult) {
                true -> "Aktif kasa zinciri: BAŞARILI"
                false -> "Aktif kasa zinciri: BOZULMUŞ!"
                null -> "Zincir algoritması doğrulandı"
            }
            ok to "$kasaMetin · 256-bit digest (${h2.take(12)}...)"
        })

        return sonuclar
    }

    private inline fun runTest(ad: String, blok: () -> Pair<Boolean, String>): SelfTestSonucu {
        val baslangic = System.nanoTime()
        return try {
            val (gecti, detay) = blok()
            val sureMs = (System.nanoTime() - baslangic) / 1_000_000L
            SelfTestSonucu(ad = ad, gecti = gecti, detay = detay, sureMs = sureMs)
        } catch (e: Exception) {
            val sureMs = (System.nanoTime() - baslangic) / 1_000_000L
            SelfTestSonucu(
                ad = ad,
                gecti = false,
                detay = "İstisna: ${e.localizedMessage ?: e.javaClass.simpleName}",
                sureMs = sureMs
            )
        }
    }
}
