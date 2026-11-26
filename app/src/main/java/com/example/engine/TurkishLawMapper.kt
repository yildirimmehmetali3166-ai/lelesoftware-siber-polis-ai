package com.example.engine

object TurkishLawMapper {

    val RESMI_KANALLAR: Map<String, ResmiKanal> = mapOf(
        "USOM_SGB" to ResmiKanal(
            kod = "USOM_SGB",
            kurum = "T.C. Siber Güvenlik Başkanlığı / USOM (Ulusal Siber Olaylara Müdahale Merkezi)",
            ihbarUrl = "https://siberguvenlik.gov.tr/ihbar",
            bilgiUrl = "https://www.usom.gov.tr/",
            kapsam = "Zararlı bağlantılar, oltalama (phishing) alan adları ve siber olay bildirimleri"
        ),
        "EGM_SIBER" to ResmiKanal(
            kod = "EGM_SIBER",
            kurum = "Emniyet Genel Müdürlüğü — Siber Suçlarla Mücadele Daire Başkanlığı",
            ihbarUrl = "https://onlineislemler.egm.gov.tr/sayfalar/ihbar.aspx",
            bilgiUrl = "https://www.egm.gov.tr/siber",
            kapsam = "TCK m. 158 bilişim yoluyla dolandırıcılık, deepfake/ses klonlama ve finansal suçlar"
        ),
        "BTK_IHBARWEB" to ResmiKanal(
            kod = "BTK_IHBARWEB",
            kurum = "BTK — İhbarWeb",
            ihbarUrl = "https://www.ihbarweb.org.tr/",
            bilgiUrl = "https://www.ihbarweb.org.tr/",
            kapsam = "5651 sayılı Kanun kapsamındaki katalog suç içerikleri"
        )
    )

    val MEVZUAT_REFERANSLARI: Map<String, MevzuatReferansi> = mapOf(
        "TCK_158_1_F" to MevzuatReferansi(
            kod = "TCK_158_1_F",
            madde = "5237 sayılı TCK m. 158/1-f",
            baslik = "Bilişim sistemlerinin, banka veya kredi kurumlarının araç olarak kullanılması suretiyle nitelikli dolandırıcılık",
            kaynakUrl = "https://mevzuat.adalet.gov.tr/ictihat/105420500"
        ),
        "TCK_158_1_E" to MevzuatReferansi(
            kod = "TCK_158_1_E",
            madde = "5237 sayılı TCK m. 158/1-e",
            baslik = "Kamu kurum ve kuruluşlarının zararına veya adını araç kılarak nitelikli dolandırıcılık",
            kaynakUrl = "https://barandogan.av.tr/blog/mevzuat/tck-madde-158-nitelikli-dolandiricilik-sucu"
        ),
        "TCK_243_245" to MevzuatReferansi(
            kod = "TCK_243_245",
            madde = "5237 sayılı TCK m. 243-245",
            baslik = "Bilişim sistemine girme, verileri bozma ve banka/kredi kartlarının kötüye kullanılması",
            kaynakUrl = "https://mevzuat.adalet.gov.tr/"
        ),
        "KANUN_5651" to MevzuatReferansi(
            kod = "KANUN_5651",
            madde = "5651 sayılı Kanun",
            baslik = "İnternet Ortamında Yapılan Yayınların Düzenlenmesi ve Bu Yayınlar Yoluyla İşlenen Suçlarla Mücadele",
            kaynakUrl = "https://mevzuat.adalet.gov.tr/mevzuat/103224?query=5651"
        ),
        "KVKK_6698" to MevzuatReferansi(
            kod = "KVKK_6698",
            madde = "6698 sayılı KVKK (m. 4, 5, 12)",
            baslik = "Kişisel Verilerin Korunması — Ölçülülük, veri minimizasyonu ve veri güvenliği",
            kaynakUrl = "https://mevzuat.adalet.gov.tr/mevzuat/104383?query=Madde%204"
        )
    )

    fun mevzuatVeKanalEslestir(
        tur: DolandiricilikTuru,
        ioc: IOCBulgular
    ): Pair<List<MevzuatReferansi>, List<ResmiKanal>> {
        if (tur == DolandiricilikTuru.MESRU) {
            return listOf(MEVZUAT_REFERANSLARI.getValue("KVKK_6698")) to emptyList()
        }

        val kanunlar = mutableListOf(
            MEVZUAT_REFERANSLARI.getValue("TCK_158_1_F"),
            MEVZUAT_REFERANSLARI.getValue("KVKK_6698")
        )
        val kanallar = mutableListOf(
            RESMI_KANALLAR.getValue("EGM_SIBER")
        )

        if (tur == DolandiricilikTuru.OLTALAMA_KAMU) {
            kanunlar.add(MEVZUAT_REFERANSLARI.getValue("TCK_158_1_E"))
        }
        if (tur == DolandiricilikTuru.OLTALAMA_BANKA) {
            kanunlar.add(MEVZUAT_REFERANSLARI.getValue("TCK_243_245"))
        }
        if (ioc.supheliUrller.isNotEmpty()) {
            kanunlar.add(MEVZUAT_REFERANSLARI.getValue("KANUN_5651"))
            kanallar.add(0, RESMI_KANALLAR.getValue("USOM_SGB"))
            kanallar.add(RESMI_KANALLAR.getValue("BTK_IHBARWEB"))
        }

        return kanunlar to kanallar
    }
}
