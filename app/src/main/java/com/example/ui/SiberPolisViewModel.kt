package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChainVerificationReport
import com.example.data.DeepAnalysisRepository
import com.example.data.EvidenceEntity
import com.example.data.ForensicDatabase
import com.example.data.ForensicVaultRepository
import com.example.data.PlaceholderDeepAnalysisRepository
import com.example.engine.AnalizSonucu
import com.example.engine.BrandConstants
import com.example.engine.DeepAnalysisResult
import com.example.engine.DemoSenaryo
import com.example.engine.OlayGirdisi
import com.example.engine.ReportManager
import com.example.engine.SelfTestRunner
import com.example.engine.SelfTestSonucu
import com.example.engine.SiberPolisAI
import com.example.engine.WebhookGonderimSonucu
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SocTab(val route: String, val label: String) {
    ANALYZER("analyzer", "Tehdit Analizi"),
    REPORT("report_center", "İhbar Merkezi"),
    VAULT("forensic_vault", "Delil Kasası")
}

data class SiberPolisUiState(
    val activeTab: SocTab = SocTab.ANALYZER,
    val selectedChannel: String = "SMS",
    val senderInput: String = "",
    val messageInput: String = "",
    val extraUrlInput: String = "",
    val deepAnalysisEnabled: Boolean = false,
    val ihbarThreshold: Float = 70f,
    val isAnalyzing: Boolean = false,
    val currentResult: AnalizSonucu? = null,
    val deepAnalysisResult: DeepAnalysisResult? = null,
    val draftReportText: String = "",
    val draftReportJson: String = "",
    val webhookUrl: String = "",
    val simulationMode: Boolean = true,
    val hitlApproved: Boolean = false,
    val isSendingWebhook: Boolean = false,
    val webhookResult: WebhookGonderimSonucu? = null,
    val chainVerification: ChainVerificationReport? = null,
    val customLogoUri: Uri? = null,
    val showSelfTestDialog: Boolean = false,
    val selfTestResults: List<SelfTestSonucu> = emptyList(),
    val showTrainDialog: Boolean = false,
    val mlTotalDocs: Int = 22,
    val mlVocabSize: Int = 0,
    val mlUserAddedCount: Int = 0,
    val statusBannerMessage: String? = null
)

class SiberPolisViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = SiberPolisAI()
    private val vaultRepository = ForensicVaultRepository(
        ForensicDatabase.getInstance(application).evidenceDao()
    )
    private val deepAnalysisRepository: DeepAnalysisRepository = PlaceholderDeepAnalysisRepository()

    val evidenceList: StateFlow<List<EvidenceEntity>> = vaultRepository.evidenceFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(
        SiberPolisUiState(
            mlTotalDocs = engine.mlModel.toplamBelgeSayisi(),
            mlVocabSize = engine.mlModel.sozlukBoyutu(),
            mlUserAddedCount = engine.mlModel.eklenenEgitimOrnekSayisi
        )
    )
    val uiState: StateFlow<SiberPolisUiState> = _uiState.asStateFlow()

    init {
        verifyChainIntegrity()
    }

    fun selectTab(tab: SocTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == SocTab.VAULT) {
            verifyChainIntegrity()
        }
    }

    fun updateChannel(channel: String) {
        _uiState.update { it.copy(selectedChannel = channel) }
    }

    fun updateSender(sender: String) {
        _uiState.update { it.copy(senderInput = sender) }
    }

    fun updateMessage(message: String) {
        _uiState.update { it.copy(messageInput = message) }
    }

    fun updateExtraUrl(url: String) {
        _uiState.update { it.copy(extraUrlInput = url) }
    }

    fun toggleDeepAnalysis(enabled: Boolean) {
        _uiState.update { it.copy(deepAnalysisEnabled = enabled) }
        val current = _uiState.value.currentResult
        if (enabled && current != null && _uiState.value.deepAnalysisResult == null) {
            viewModelScope.launch {
                val deep = deepAnalysisRepository.derinAnalizUret(current)
                _uiState.update { it.copy(deepAnalysisResult = deep) }
            }
        }
    }

    fun updateThreshold(value: Float) {
        val rounded = value.coerceIn(30f, 95f)
        _uiState.update { state ->
            val updatedResult = state.currentResult?.let { res ->
                res.copy(otomatikIhbarGerekli = res.riskSkoru >= rounded.toDouble())
            }
            state.copy(
                ihbarThreshold = rounded,
                currentResult = updatedResult,
                draftReportText = updatedResult?.let { ReportManager.resmiIhbarMetniOlustur(it) } ?: state.draftReportText,
                draftReportJson = updatedResult?.let { ReportManager.ihbarJsonOlustur(it, prettyPrint = true) } ?: state.draftReportJson
            )
        }
    }

    fun loadDemoScenario(senaryo: DemoSenaryo) {
        _uiState.update {
            it.copy(
                selectedChannel = senaryo.kanal,
                senderInput = senaryo.gonderici,
                messageInput = senaryo.icerik,
                extraUrlInput = "",
                statusBannerMessage = "Demo senaryosu yüklendi: ${senaryo.baslik}"
            )
        }
        analyzeCurrentInput()
    }

    fun clearInputs() {
        _uiState.update {
            it.copy(
                senderInput = "",
                messageInput = "",
                extraUrlInput = "",
                currentResult = null,
                deepAnalysisResult = null,
                draftReportText = "",
                draftReportJson = "",
                webhookResult = null,
                hitlApproved = false
            )
        }
    }

    fun analyzeCurrentInput() {
        val state = _uiState.value
        val trimmedMessage = state.messageInput.trim()
        if (trimmedMessage.isBlank()) {
            _uiState.update {
                it.copy(statusBannerMessage = "Lütfen analiz edilecek şüpheli metni girin veya bir demo seçin.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, webhookResult = null, hitlApproved = false) }
            val extraUrls = state.extraUrlInput
                .split(",", "\n", " ")
                .map { it.trim() }
                .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }

            val olay = OlayGirdisi(
                olayId = BrandConstants.generateEventId(),
                kaynakKanal = state.selectedChannel,
                gonderici = state.senderInput.trim().ifBlank { "Bilinmeyen Gönderici" },
                icerik = trimmedMessage,
                urlListesi = extraUrls
            )

            val sonuc = engine.analizEt(olay, ihbarEsigi = state.ihbarThreshold.toDouble())
            vaultRepository.kaydet(sonuc)
            val chainReport = vaultRepository.zincirDogrula()

            val deepResult = if (state.deepAnalysisEnabled) {
                deepAnalysisRepository.derinAnalizUret(sonuc)
            } else {
                null
            }

            val draftText = ReportManager.resmiIhbarMetniOlustur(sonuc)
            val draftJson = ReportManager.ihbarJsonOlustur(sonuc, prettyPrint = true)

            _uiState.update {
                it.copy(
                    isAnalyzing = false,
                    currentResult = sonuc,
                    deepAnalysisResult = deepResult,
                    draftReportText = draftText,
                    draftReportJson = draftJson,
                    chainVerification = chainReport,
                    statusBannerMessage = "Analiz tamamlandı · Adli Delil Kasasına SHA-256 ile mühürlendi."
                )
            }
        }
    }

    fun updateWebhookUrl(url: String) {
        _uiState.update { it.copy(webhookUrl = url) }
    }

    fun toggleSimulationMode(enabled: Boolean) {
        _uiState.update { it.copy(simulationMode = enabled, webhookResult = null) }
    }

    fun toggleHitlApproved(approved: Boolean) {
        _uiState.update { it.copy(hitlApproved = approved) }
    }

    fun dispatchWebhook() {
        val state = _uiState.value
        val sonuc = state.currentResult ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingWebhook = true) }
            val result = ReportManager.webhookGonder(
                sonuc = sonuc,
                webhookUrl = state.webhookUrl,
                simulasyonModu = state.simulationMode,
                insanOnayi = state.hitlApproved
            )
            _uiState.update {
                it.copy(
                    isSendingWebhook = false,
                    webhookResult = result,
                    statusBannerMessage = result.mesaj
                )
            }
        }
    }

    fun verifyChainIntegrity() {
        viewModelScope.launch {
            val report = vaultRepository.zincirDogrula()
            _uiState.update {
                it.copy(
                    chainVerification = report,
                    statusBannerMessage = if (report.isValid) {
                        "SHA-256 delil zinciri doğrulandı: BAŞARILI (${report.checkedCount} kayıt)."
                    } else {
                        "UYARI: Delil zincirinde bütünlük ihlali tespit edildi (${report.brokenRecordOlayId})!"
                    }
                )
            }
        }
    }

    fun clearVault() {
        viewModelScope.launch {
            vaultRepository.kasaTemizle()
            val report = vaultRepository.zincirDogrula()
            _uiState.update {
                it.copy(
                    chainVerification = report,
                    statusBannerMessage = "Adli delil kasası temizlendi."
                )
            }
        }
    }

    fun buildVaultExportJson(): String {
        val records = evidenceList.value
        val valid = _uiState.value.chainVerification?.isValid ?: true
        return vaultRepository.kasaJsonDisaAktar(records, valid)
    }

    fun openSelfTest() {
        viewModelScope.launch {
            val chainReport = vaultRepository.zincirDogrula()
            val results = SelfTestRunner.tumTestleriCalistir(vaultIntegrityResult = chainReport.isValid)
            _uiState.update {
                it.copy(
                    chainVerification = chainReport,
                    showSelfTestDialog = true,
                    selfTestResults = results
                )
            }
        }
    }

    fun closeSelfTest() {
        _uiState.update { it.copy(showSelfTestDialog = false) }
    }

    fun openTrainDialog() {
        _uiState.update { it.copy(showTrainDialog = true) }
    }

    fun closeTrainDialog() {
        _uiState.update { it.copy(showTrainDialog = false) }
    }

    fun addTrainingExample(text: String, isFraud: Boolean) {
        val cleaned = text.trim()
        if (cleaned.length < 5) {
            _uiState.update { it.copy(statusBannerMessage = "Eğitim metni en az 5 karakter olmalıdır.") }
            return
        }
        val label = if (isFraud) 1 else 0
        engine.mlModel.egit(listOf(cleaned to label), kullaniciOrnegi = true)
        _uiState.update {
            it.copy(
                showTrainDialog = false,
                mlTotalDocs = engine.mlModel.toplamBelgeSayisi(),
                mlVocabSize = engine.mlModel.sozlukBoyutu(),
                mlUserAddedCount = engine.mlModel.eklenenEgitimOrnekSayisi,
                statusBannerMessage = "Naive Bayes modeli yeni ${if (isFraud) "Dolandırıcılık" else "Meşru"} örneği ile güncellendi."
            )
        }
    }

    fun setCustomLogoUri(uri: Uri?) {
        _uiState.update {
            it.copy(
                customLogoUri = uri,
                statusBannerMessage = if (uri != null) {
                    "Özel LeleSoftware logosu yüklendi."
                } else {
                    "Yerleşik LeleSoftware logosuna dönüldü."
                }
            )
        }
    }

    fun consumeStatusBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    companion object {
        val CHANNELS = listOf("SMS", "WhatsApp", "E-Posta", "Sosyal Medya", "Web")
    }
}
