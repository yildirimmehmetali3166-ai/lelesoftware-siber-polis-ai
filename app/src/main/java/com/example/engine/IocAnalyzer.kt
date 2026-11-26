package com.example.engine

import java.math.BigInteger
import java.net.URI
import java.util.Locale

object IocAnalyzer {

    private val TR_LOCALE = Locale("tr", "TR")

    val KORUNAN_ALAN_ADLARI: List<String> = listOf(
        "turkiye.gov.tr",
        "gib.gov.tr",
        "egm.gov.tr",
        "uyap.gov.tr",
        "ptt.gov.tr",
        "ziraatbank.com.tr",
        "garantibbva.com.tr",
        "isbank.com.tr",
        "akbank.com",
        "yapikredi.com.tr",
        "halkbank.com.tr",
        "vakifbank.com.tr"
    )

    val SUPHELI_TLDLER: List<String> = listOf(
        ".xyz", ".top", ".click", ".tk", ".ml", ".ga", ".cf",
        ".vip", ".icu", ".buzz", ".work", ".loan", ".shop", ".site"
    )

    private val URL_RE = Regex("""https?://[^\s<>"'()]+""", RegexOption.IGNORE_CASE)
    private val TOKEN_URL_RE = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
    private val TOKEN_WORD_RE = Regex("""[a-zçğıöşü0-9_]{2,}""")
    private val IBAN_RE = Regex("""\bTR\d{2}(?:\s?\d{4}){5}\s?\d{2}\b""", RegexOption.IGNORE_CASE)
    private val BTC_RE = Regex("""\b(?:bc1[a-z0-9]{25,59}|[13][a-km-zA-HJ-NP-Z1-9]{25,34})\b""")
    private val ETH_RE = Regex("""\b0x[a-fA-F0-9]{40}\b""")
    private val TRC20_RE = Regex("""\bT[A-Za-z1-9]{33}\b""")
    private val TEL_RE = Regex("""(?:\+90|0)?\s*\(?5\d{2}\)?[\s\-]?\d{3}[\s\-]?\d{2}[\s\-]?\d{2}""")
    private val IP_HOST_RE = Regex("""^\d{1,3}(?:\.\d{1,3}){3}$""")
    private val PHISHING_PATH_KEYWORDS = listOf(
        "giris", "login", "verify", "dogrula", "iade", "odeme", "hgs", "icra"
    )

    /**
     * Türkçe büyük/küçük harf dönüşümünü (I/ı, İ/i) doğru yapar.
     */
    fun turkceKucult(metin: String): String {
        return metin
            .replace("I", "ı")
            .replace("İ", "i")
            .lowercase(TR_LOCALE)
    }

    /**
     * Metni kelimelere ve ikili kelime gruplarına (bigram) böler.
     */
    fun metinTokenize(metin: String): List<String> {
        val temiz = TOKEN_URL_RE.replace(turkceKucult(metin), " __url__ ")
        val kelimeler = TOKEN_WORD_RE.findAll(temiz).map { it.value }.toList()
        val bigramlar = if (kelimeler.size >= 2) {
            (0 until kelimeler.size - 1).map { i -> "${kelimeler[i]}_${kelimeler[i + 1]}" }
        } else {
            emptyList()
        }
        return kelimeler + bigramlar
    }

    /**
     * İki metin arasındaki düzenleme mesafesini hesaplar (typosquatting tespiti için).
     */
    fun levenshteinMesafesi(s1: String, s2: String): Int {
        if (s1.length < s2.length) return levenshteinMesafesi(s2, s1)
        if (s2.isEmpty()) return s1.length
        var onceki = IntArray(s2.length + 1) { it }
        for (i in 1..s1.length) {
            val c1 = s1[i - 1]
            val simdiki = IntArray(s2.length + 1)
            simdiki[0] = i
            for (j in 1..s2.length) {
                val c2 = s2[j - 1]
                val ekleme = onceki[j] + 1
                val silme = simdiki[j - 1] + 1
                val degistirme = onceki[j - 1] + if (c1 == c2) 0 else 1
                simdiki[j] = minOf(ekleme, silme, degistirme)
            }
            onceki = simdiki
        }
        return onceki[s2.length]
    }

    /**
     * ISO 7064 Mod-97 algoritması ile Türkiye (TR) IBAN geçerliliğini doğrular.
     */
    fun trIbanDogrula(iban: String): Boolean {
        val temiz = iban.replace(Regex("""\s+"""), "").uppercase(Locale.US)
        if (!Regex("""^TR\d{24}$""").matches(temiz)) {
            return false
        }
        val yeniden = temiz.substring(4) + temiz.substring(0, 4)
        val sayisal = buildString {
            for (ch in yeniden) {
                if (ch.isLetter()) {
                    append(ch.code - 55)
                } else {
                    append(ch)
                }
            }
        }
        return BigInteger(sayisal).mod(BigInteger.valueOf(97L)) == BigInteger.ONE
    }

    fun urlAnalizEt(url: String): SupheliUrlAnalizi {
        val parsed = runCatching { URI(url) }.getOrNull()
        val scheme = parsed?.scheme?.lowercase(Locale.US) ?: ""
        val host = (parsed?.host ?: fallbackExtractHost(url)).lowercase(Locale.US)
        var puan = 0.0
        val bulgular = mutableListOf<String>()

        if (host.isBlank()) {
            return SupheliUrlAnalizi(
                url = url,
                host = "",
                puan = 25.0,
                bulgular = listOf("Geçersiz veya ayrıştırılamayan URL")
            )
        }

        if (scheme != "https") {
            puan += 12.0
            bulgular.add("HTTPS şifrelemesi kullanılmıyor")
        }

        if (IP_HOST_RE.matches(host)) {
            puan += 35.0
            bulgular.add("Alan adı yerine doğrudan IP adresi kullanılıyor")
        }

        if ("xn--" in host) {
            puan += 30.0
            bulgular.add("Punycode/IDN homograf saldırı şüphesi (xn--)")
        }

        if (SUPHELI_TLDLER.any { host.endsWith(it) }) {
            puan += 25.0
            bulgular.add("Yüksek riskli / oltalama yaygın TLD uzantısı")
        }

        if (host.count { it == '.' } >= 3 && !host.endsWith(".gov.tr")) {
            puan += 15.0
            bulgular.add("Aşırı alt alan adı (subdomain) katmanı")
        }

        for (resmi in KORUNAN_ALAN_ADLARI) {
            if (host == resmi || host.endsWith(".$resmi")) {
                break
            }
            val kokResmi = resmi.substringBefore(".")
            if (kokResmi in host && resmi !in host) {
                puan += 40.0
                bulgular.add("Kurum marka taklidi tespit edildi ($resmi)")
                break
            }
            if (levenshteinMesafesi(host, resmi) <= 2) {
                puan += 45.0
                bulgular.add("Typosquatting şüphesi: '$host' -> '$resmi'")
                break
            }
        }

        val yolVeSorgu = "${parsed?.rawPath.orEmpty()} ${parsed?.rawQuery.orEmpty()}".lowercase(Locale.US)
        if (PHISHING_PATH_KEYWORDS.any { it in yolVeSorgu }) {
            puan += 15.0
            bulgular.add("URL yolunda oltalama/ödeme anahtar kelimesi")
        }

        return SupheliUrlAnalizi(
            url = url,
            host = host,
            puan = minOf(puan, 100.0),
            bulgular = bulgular
        )
    }

    private fun fallbackExtractHost(url: String): String {
        val afterProto = url.substringAfter("://", "")
        if (afterProto.isBlank()) return ""
        return afterProto.substringBefore("/").substringBefore("?").substringBefore(":").trim()
    }

    fun iocCikar(metin: String, ekUrller: List<String> = emptyList()): IOCBulgular {
        val bulunanUrller = (URL_RE.findAll(metin).map { it.value }.toList() + ekUrller)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        val supheliUrller = bulunanUrller.map { urlAnalizEt(it) }.filter { it.puan >= 20.0 }

        val gecerliIbanlar = IBAN_RE.findAll(metin)
            .map { it.value.replace(Regex("""\s+"""), "").uppercase(Locale.US) }
            .filter { trIbanDogrula(it) }
            .distinct()
            .toList()

        val kripto = (
            BTC_RE.findAll(metin).map { it.value }.toList() +
                ETH_RE.findAll(metin).map { it.value }.toList() +
                TRC20_RE.findAll(metin).map { it.value }.toList()
            ).distinct()

        val telefonlarMaskeli = TEL_RE.findAll(metin)
            .map { it.value }
            .distinct()
            .map { t -> "${t.take(4)}***${t.takeLast(2)}" }
            .toList()

        return IOCBulgular(
            urller = bulunanUrller,
            supheliUrller = supheliUrller,
            ibanlar = gecerliIbanlar,
            kriptoAdresleri = kripto,
            telefonlarMaskeli = telefonlarMaskeli
        )
    }
}
