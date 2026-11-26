package com.example

import com.example.engine.BrandConstants
import com.example.engine.DolandiricilikTuru
import com.example.engine.IocAnalyzer
import com.example.engine.KvkkMasker
import com.example.engine.OlayGirdisi
import com.example.engine.SelfTestRunner
import com.example.engine.SiberPolisAI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SiberPolisEngineTest {

    @Test
    fun testLeleSoftwareMarkaEtiketi() {
        assertEquals("LeleSoftware", BrandConstants.BRAND)
        assertEquals("2.0.0", BrandConstants.VERSION)
        assertTrue(BrandConstants.PRODUCER_TAG.contains("LeleSoftware"))
    }

    @Test
    fun testTrIbanDogrulama() {
        assertTrue(IocAnalyzer.trIbanDogrula("TR330006100519786457841326"))
        assertFalse(IocAnalyzer.trIbanDogrula("TR000000000000000000000000"))
    }

    @Test
    fun testKvkkMaskeleme() {
        val metin = "İletişim: 0532 123 45 67 ve ahmet.yilmaz@ornek.com"
        val maskeli = KvkkMasker.maskele(metin)
        assertFalse(maskeli.contains("123 45"))
        assertTrue(maskeli.contains("ah***@ornek.com"))
    }

    @Test
    fun testPhishingVeMevzuatEslestirme() {
        val motor = SiberPolisAI()
        val olay = OlayGirdisi(
            olayId = "TEST-001",
            kaynakKanal = "SMS",
            gonderici = "Bilinmeyen",
            icerik = "e-Devlet vergi iadesi hak kazandınız! Son gün bugün, hemen tıklayın: http://turkiye-gov-iade.xyz/giris ve kart bilgilerinizi doğrulayın."
        )
        val sonuc = motor.analizEt(olay, ihbarEsigi = 70.0)
        assertTrue(sonuc.riskSkoru >= 70.0)
        assertTrue(sonuc.otomatikIhbarGerekli)
        assertEquals(DolandiricilikTuru.OLTALAMA_KAMU, sonuc.dolandiricilikTuru)
        assertTrue(sonuc.ureticiEtiketi.contains("LeleSoftware"))
        assertTrue(sonuc.ilgiliKanunlar.any { it.kod == "TCK_158_1_E" })
        assertTrue(sonuc.ilgiliKanunlar.any { it.kod == "KANUN_5651" })
    }

    @Test
    fun testKriptoYatirimSiniflandirmasi() {
        val motor = SiberPolisAI()
        val olay = OlayGirdisi(
            olayId = "TEST-003",
            kaynakKanal = "Sosyal Medya",
            gonderici = "@vip_kripto_bot",
            icerik = "Yapay zeka bot ile günde yüzde 30 garanti kazanç! VIP grubumuza katıl, 0x742d35Cc6634C0532925a3b844Bc454e4438f44e adresine yatırım yap."
        )
        val sonuc = motor.analizEt(olay, ihbarEsigi = 70.0)
        assertEquals(DolandiricilikTuru.YATIRIM_KRIPTO, sonuc.dolandiricilikTuru)
        assertTrue(sonuc.otomatikIhbarGerekli)
    }

    @Test
    fun testMesruMesajDusukRisk() {
        val motor = SiberPolisAI()
        val olay = OlayGirdisi(
            olayId = "TEST-002",
            kaynakKanal = "E-Posta",
            gonderici = "ekip@lelesoftware.com.tr",
            icerik = "Yarın saat 14:00 toplantı notlarını paylaştım, inceleyip geri bildirim verir misiniz?"
        )
        val sonuc = motor.analizEt(olay, ihbarEsigi = 70.0)
        assertTrue(sonuc.riskSkoru < 40.0)
        assertFalse(sonuc.otomatikIhbarGerekli)
        assertEquals(DolandiricilikTuru.MESRU, sonuc.dolandiricilikTuru)
    }

    @Test
    fun testSelfTestRunnerAllPass() {
        val results = SelfTestRunner.tumTestleriCalistir(vaultIntegrityResult = true)
        assertEquals(7, results.size)
        assertTrue(results.all { it.gecti })
    }
}
