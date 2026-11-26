package com.example.engine

import java.security.MessageDigest

/**
 * 6698 sayılı KVKK (m. 4, 5, 12) uyumlu kişisel veri maskeleyici ve SHA-256 yardımcı sınıfı.
 */
object KvkkMasker {

    private val TCKN_RE = Regex("""\b[1-9]\d{10}\b""")
    private val TEL_RE = Regex("""(?:\+90|0)?\s*\(?5\d{2}\)?[\s\-]?\d{3}[\s\-]?\d{2}[\s\-]?\d{2}""")
    private val EMAIL_RE = Regex("""\b([a-zA-Z0-9._%+-]{2})[a-zA-Z0-9._%+-]*(@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,})\b""")
    private val KART_RE = Regex("""\b(?:\d[ -]*?){13,16}\b""")

    fun tcknGecerliMi(tckn: String): Boolean {
        if (tckn.length != 11 || !tckn.all { it.isDigit() } || tckn[0] == '0') {
            return false
        }
        val rakamlar = tckn.map { it.digitToInt() }
        val tekTop = rakamlar[0] + rakamlar[2] + rakamlar[4] + rakamlar[6] + rakamlar[8]
        val ciftTop = rakamlar[1] + rakamlar[3] + rakamlar[5] + rakamlar[7]
        val h10 = Math.floorMod((tekTop * 7) - ciftTop, 10)
        val h11 = rakamlar.take(10).sum() % 10
        return rakamlar[9] == h10 && rakamlar[10] == h11
    }

    fun maskele(metin: String): String {
        var sonuc = EMAIL_RE.replace(metin) { match ->
            "${match.groupValues[1]}***${match.groupValues[2]}"
        }

        sonuc = TCKN_RE.replace(sonuc) { match ->
            val aday = match.value
            if (tcknGecerliMi(aday)) {
                "${aday.take(2)}*******${aday.takeLast(2)}"
            } else {
                aday
            }
        }

        sonuc = TEL_RE.replace(sonuc) { match ->
            val t = match.value
            "${t.take(4)}***${t.takeLast(2)}"
        }

        sonuc = KART_RE.replace(sonuc) { match ->
            val sadeceRakam = match.value.filter { it.isDigit() }
            if (sadeceRakam.length == 16) {
                "${sadeceRakam.take(4)}-****-****-${sadeceRakam.takeLast(4)}"
            } else {
                match.value
            }
        }

        return sonuc
    }

    fun sha256Hex(veri: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(veri.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
