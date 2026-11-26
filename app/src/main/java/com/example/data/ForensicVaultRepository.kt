package com.example.data

import com.example.engine.AnalizSonucu
import com.example.engine.BrandConstants
import com.example.engine.KvkkMasker
import com.example.engine.ReportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ChainVerificationReport(
    val isValid: Boolean,
    val checkedCount: Int,
    val brokenRecordOlayId: String? = null,
    val checkedAtTrt: String = BrandConstants.currentTrtIsoTimestamp()
)

class ForensicVaultRepository(private val dao: EvidenceDao) {

    private val chainMutex = Mutex()

    val evidenceFlow: Flow<List<EvidenceEntity>> = dao.observeAllDesc()

    suspend fun kaydet(sonuc: AnalizSonucu): String = chainMutex.withLock {
        withContext(Dispatchers.IO) {
            val oncekiHash = dao.getLatestHash() ?: "0".repeat(64)
            val raporJson = ReportManager.ihbarJsonOlustur(sonuc, prettyPrint = false)
            val zincirVerisi = "$oncekiHash|${sonuc.olayId}|${sonuc.analizZamani}|$raporJson"
            val yeniHash = KvkkMasker.sha256Hex(zincirVerisi)

            val entity = EvidenceEntity(
                olayId = sonuc.olayId,
                ureticiEtiketi = sonuc.ureticiEtiketi,
                kaynakKanal = sonuc.kaynakKanal,
                kayitZamani = sonuc.analizZamani,
                riskSkoru = sonuc.riskSkoru,
                riskSeviyesi = sonuc.riskSeviyesi.etiket,
                dolandiricilikTuru = sonuc.dolandiricilikTuru.kod,
                oncekiHash = oncekiHash,
                delilHash = yeniHash,
                maskeliOzet = sonuc.maskeliIcerik.take(140),
                raporJson = raporJson
            )
            dao.insert(entity)
            yeniHash
        }
    }

    suspend fun zincirDogrula(): ChainVerificationReport = withContext(Dispatchers.IO) {
        val satirlar = dao.getAllOrderedAsc()
        var beklenenOnceki = "0".repeat(64)

        for (satir in satirlar) {
            if (satir.oncekiHash != beklenenOnceki) {
                return@withContext ChainVerificationReport(
                    isValid = false,
                    checkedCount = satirlar.size,
                    brokenRecordOlayId = satir.olayId
                )
            }
            val hesaplanan = KvkkMasker.sha256Hex(
                "${satir.oncekiHash}|${satir.olayId}|${satir.kayitZamani}|${satir.raporJson}"
            )
            if (hesaplanan != satir.delilHash) {
                return@withContext ChainVerificationReport(
                    isValid = false,
                    checkedCount = satirlar.size,
                    brokenRecordOlayId = satir.olayId
                )
            }
            beklenenOnceki = satir.delilHash
        }

        ChainVerificationReport(
            isValid = true,
            checkedCount = satirlar.size
        )
    }

    suspend fun kasaTemizle() = withContext(Dispatchers.IO) {
        dao.clearAll()
    }

    fun kasaJsonDisaAktar(kayitlar: List<EvidenceEntity>, zincirGecerli: Boolean): String {
        val root = JSONObject().apply {
            put("uretici", BrandConstants.BRAND)
            put("yazilim", "${BrandConstants.PRODUCT} v${BrandConstants.VERSION}")
            put("disa_aktarim_zamani_trt", BrandConstants.currentTrtIsoTimestamp())
            put("toplam_kayit", kayitlar.size)
            put("zincir_butunlugu", if (zincirGecerli) "BAŞARILI" else "BOZULMUŞ")
            put("delil_zinciri", JSONArray().apply {
                kayitlar.reversed().forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("olay_id", item.olayId)
                        put("uretici_etiketi", item.ureticiEtiketi)
                        put("kaynak_kanal", item.kaynakKanal)
                        put("kayit_zamani", item.kayitZamani)
                        put("risk_skoru", item.riskSkoru)
                        put("risk_seviyesi", item.riskSeviyesi)
                        put("dolandiricilik_turu", item.dolandiricilikTuru)
                        put("onceki_hash", item.oncekiHash)
                        put("delil_hash", item.delilHash)
                        put("rapor", runCatching { JSONObject(item.raporJson) }.getOrElse { item.raporJson })
                    })
                }
            })
        }
        return root.toString(2)
    }
}
