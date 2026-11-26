#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
==============================================================================
  LELESOFTWARE — SİBER POLİS AI (v2.0.0)
  Yapay Zeka Destekli İnternet Dolandırıcılığı Tespit ve
  T.C. Mevzuatına Uyumlu Otomatik İhbar Hazırlama / Yönlendirme Yazılımı
==============================================================================
  Geliştirici / Marka : LeleSoftware
  Ürün Adı            : LeleSoftware Siber Polis AI
  Sürüm               : 2.0.0

Özellikler:
  1. Hibrit Yapay Zeka Tespit Motoru (Multinomial Naive Bayes + N-Gram + Kural/Heuristik)
  2. Phishing / Typosquatting URL ve Alan Adı Analizörü (Levenshtein + Punycode)
  3. IOC (Gösterge) Çıkarımı: TR IBAN (ISO 7064 Mod-97), Kripto Cüzdan, URL, Telefon
  4. T.C. Mevzuatı Eşleştirme: 5237 sayılı TCK (m. 158, 243-245), 5651 sayılı Kanun, 6698 sayılı KVKK
  5. KVKK Uyumlu Veri Maskeleme ve SHA-256 Delil Bütünlüğü Zinciri (SQLite)
  6. İnsan Onaylı (HITL) Otomatik İhbar Paketi Üretici ve Yetkili SOME/SOC Webhook Desteği

Not: Bu yazılım yalnızca savunma, tespit ve yetkili ihbar hazırlığı amaçlıdır.
Kamu portallarına izinsiz otomatik bot gönderimi yapmaz; resmi başvuru
paketlerini üretir veya yetkili kurum webhook'larına kontrollü aktarım sağlar.

Gereksinimler: Yalnızca Python 3.9+ standart kütüphanesi (harici paket gerekmez).
Kullanım:
  python3 siber_polis_ai.py --demo
  python3 siber_polis_ai.py --test
  python3 siber_polis_ai.py --analiz "Şüpheli mesaj metni buraya..."
"""

from __future__ import annotations

import argparse
import dataclasses
import datetime
import enum
import hashlib
import json
import math
import pathlib
import re
import sqlite3
import sys
import tempfile
import unittest
import urllib.error
import urllib.parse
import urllib.request
from typing import Any, Dict, List, Optional, Sequence, Tuple


# ---------------------------------------------------------------------------
# LeleSoftware Marka ve Yazılım Etiketi Sabitleri
# ---------------------------------------------------------------------------

__brand__ = "LeleSoftware"
__product__ = "LeleSoftware Siber Polis AI"
__version__ = "2.0.0"

LELESOFTWARE_BANNER = r"""
======================================================================
   _     _____ _     _____ ____   ___  _____ _______        ___    ____  _____
  | |   | ____| |   | ____/ ___| / _ \|  ___|_   _\ \      / / \  |  _ \| ____|
  | |   |  _| | |   |  _| \___ \| | | | |_    | |  \ \ /\ / / _ \ | |_) |  _|
  | |___| |___| |___| |___ ___) | |_| |  _|   | |   \ V  V / ___ \|  _ <| |___
  |_____|_____|_____|_____|____/ \___/|_|     |_|    \_/\_/_/   \_\_| \_\_____|

         LELESOFTWARE GURURLA SUNAR — SİBER POLİS AI v2.0.0
     T.C. Mevzuatına Uyumlu Yapay Zeka Dolandırıcılık Tespit Motoru
======================================================================
""".strip("\n")


# ---------------------------------------------------------------------------
# Sabitler ve Resmi Kaynaklar (Türkiye Cumhuriyeti Mevzuat & İhbar Kanalları)
# ---------------------------------------------------------------------------

IST_TZ = datetime.timezone(datetime.timedelta(hours=3), name="TRT")

RESMI_KANALLAR: Dict[str, Dict[str, str]] = {
    "USOM_SGB": {
        "kurum": "T.C. Siber Güvenlik Başkanlığı / USOM (Ulusal Siber Olaylara Müdahale Merkezi)",
        "ihbar_url": "https://siberguvenlik.gov.tr/ihbar",
        "bilgi_url": "https://www.usom.gov.tr/",
        "kapsam": "Zararlı bağlantılar, oltalama (phishing) alan adları ve siber olay bildirimleri",
    },
    "EGM_SIBER": {
        "kurum": "Emniyet Genel Müdürlüğü — Siber Suçlarla Mücadele Daire Başkanlığı",
        "ihbar_url": "https://onlineislemler.egm.gov.tr/sayfalar/ihbar.aspx",
        "bilgi_url": "https://www.egm.gov.tr/siber",
        "kapsam": "TCK m. 158 bilişim yoluyla dolandırıcılık, deepfake/ses klonlama ve finansal suçlar",
    },
    "BTK_IHBARWEB": {
        "kurum": "BTK — İhbarWeb",
        "ihbar_url": "https://www.ihbarweb.org.tr/",
        "bilgi_url": "https://www.ihbarweb.org.tr/",
        "kapsam": "5651 sayılı Kanun kapsamındaki katalog suç içerikleri",
    },
}

MEVZUAT_REFERANSLARI: Dict[str, Dict[str, str]] = {
    "TCK_158_1_F": {
        "madde": "5237 sayılı TCK m. 158/1-f",
        "baslik": "Bilişim sistemlerinin, banka veya kredi kurumlarının araç olarak kullanılması suretiyle nitelikli dolandırıcılık",
        "kaynak_url": "https://mevzuat.adalet.gov.tr/ictihat/105420500",
    },
    "TCK_158_1_E": {
        "madde": "5237 sayılı TCK m. 158/1-e",
        "baslik": "Kamu kurum ve kuruluşlarının zararına veya adını araç kılarak nitelikli dolandırıcılık",
        "kaynak_url": "https://barandogan.av.tr/blog/mevzuat/tck-madde-158-nitelikli-dolandiricilik-sucu",
    },
    "TCK_243_245": {
        "madde": "5237 sayılı TCK m. 243-245",
        "baslik": "Bilişim sistemine girme, verileri bozma ve banka/kredi kartlarının kötüye kullanılması",
        "kaynak_url": "https://mevzuat.adalet.gov.tr/",
    },
    "KANUN_5651": {
        "madde": "5651 sayılı Kanun",
        "baslik": "İnternet Ortamında Yapılan Yayınların Düzenlenmesi ve Bu Yayınlar Yoluyla İşlenen Suçlarla Mücadele",
        "kaynak_url": "https://mevzuat.adalet.gov.tr/mevzuat/103224?query=5651",
    },
    "KVKK_6698": {
        "madde": "6698 sayılı KVKK (m. 4, 5, 12)",
        "baslik": "Kişisel Verilerin Korunması — Ölçülülük, veri minimizasyonu ve veri güvenliği",
        "kaynak_url": "https://mevzuat.adalet.gov.tr/mevzuat/104383?query=Madde%204",
    },
}

# Taklit edilme olasılığı yüksek resmi/finansal alan adları (Typosquatting kontrolü)
KORUNAN_ALAN_ADLARI: Tuple[str, ...] = (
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
    "vakifbank.com.tr",
)

SUPHELI_TLDLER: Tuple[str, ...] = (
    ".xyz", ".top", ".click", ".tk", ".ml", ".ga", ".cf",
    ".vip", ".icu", ".buzz", ".work", ".loan", ".shop", ".site",
)


# ---------------------------------------------------------------------------
# Veri Modelleri
# ---------------------------------------------------------------------------

class RiskSeviyesi(str, enum.Enum):
    DUSUK = "DÜŞÜK"
    ORTA = "ORTA"
    YUKSEK = "YÜKSEK"
    KRITIK = "KRİTİK"


class DolandiricilikTuru(str, enum.Enum):
    MESRU = "MEŞRU_ICERIK"
    OLTALAMA_KAMU = "OLTALAMA_KAMU_TAKLIDI"
    OLTALAMA_BANKA = "OLTALAMA_BANKA_FINANS"
    YAPAY_ZEKA_DEEPFAKE = "YAPAY_ZEKA_SES_GORUNTU_KLONLAMA"
    YATIRIM_KRIPTO = "SAHTE_YATIRIM_KRIPTO"
    GENEL_DOLANDIRICILIK = "GENEL_INTERNET_DOLANDIRICILIGI"


@dataclasses.dataclass
class OlayGirdisi:
    olay_id: str
    kaynak_kanal: str  # Örn: "SMS", "WhatsApp", "E-Posta", "Sosyal Medya", "Web"
    gonderici: str
    icerik: str
    url_listesi: List[str] = dataclasses.field(default_factory=list)
    tespit_zamani: str = dataclasses.field(
        default_factory=lambda: datetime.datetime.now(IST_TZ).isoformat()
    )


@dataclasses.dataclass
class IOCBulgular:
    urller: List[str]
    supheli_urller: List[Dict[str, Any]]
    ibanlar: List[str]
    kripto_adresleri: List[str]
    telefonlar_maskeli: List[str]


@dataclasses.dataclass
class AnalizSonucu:
    olay_id: str
    risk_skoru: float
    risk_seviyesi: RiskSeviyesi
    dolandiricilik_turu: DolandiricilikTuru
    ml_olasilik: float
    nedenler: List[str]
    ioc: IOCBulgular
    ilgili_kanunlar: List[Dict[str, str]]
    hedef_ihbar_kanallari: List[Dict[str, str]]
    maskeli_icerik: str
    delil_sha256: str
    otomatik_ihbar_gerekli: bool
    analiz_zamani: str
    uretici_etiketi: str = f"{__brand__} | {__product__} v{__version__}"


# ---------------------------------------------------------------------------
# Yardımcı Fonksiyonlar: Türkçe Metin Normalizasyonu & Levenshtein Mesafesi
# ---------------------------------------------------------------------------

def turkce_kucult(metin: str) -> str:
    """Türkçe büyük/küçük harf dönüşümünü (I/ı, İ/i) doğru yapar."""
    return metin.replace("I", "ı").replace("İ", "i").lower()


def metin_tokenize(metin: str) -> List[str]:
    """Metni kelimelere ve ikili kelime gruplarına (bigram) böler."""
    temiz = re.sub(r"https?://\S+", " __url__ ", turkce_kucult(metin))
    kelimeler = re.findall(r"[a-zçğıöşü0-9_]{2,}", temiz)
    bigramlar = [f"{kelimeler[i]}_{kelimeler[i + 1]}" for i in range(len(kelimeler) - 1)]
    return kelimeler + bigramlar


def levenshtein_mesafesi(s1: str, s2: str) -> int:
    """İki metin arasındaki düzenleme mesafesini hesaplar (typosquatting tespiti için)."""
    if len(s1) < len(s2):
        return levenshtein_mesafesi(s2, s1)
    if not s2:
        return len(s1)
    onceki = list(range(len(s2) + 1))
    for i, c1 in enumerate(s1, start=1):
        simdiki = [i]
        for j, c2 in enumerate(s2, start=1):
            ekleme = onceki[j] + 1
            silme = simdiki[j - 1] + 1
            degistirme = onceki[j - 1] + (0 if c1 == c2 else 1)
            simdiki.append(min(ekleme, silme, degistirme))
        onceki = simdiki
    return onceki[-1]


def tr_iban_dogrula(iban: str) -> bool:
    """ISO 7064 Mod-97 algoritması ile Türkiye (TR) IBAN geçerliliğini doğrular."""
    temiz = re.sub(r"\s+", "", iban.upper())
    if not re.fullmatch(r"TR\d{24}", temiz):
        return False
    yeniden = temiz[4:] + temiz[:4]
    sayisal = "".join(str(ord(ch) - 55) if ch.isalpha() else ch for ch in yeniden)
    return int(sayisal) % 97 == 1


# ---------------------------------------------------------------------------
# 1. KVKK (6698 sayılı Kanun) Uyumlu Kişisel Veri Maskeleme
# ---------------------------------------------------------------------------

class KVKKMaskeleyici:
    """Log ve ihbar taslaklarında gereksiz kişisel verileri KVKK m. 4 & 12 uyarınca maskeler."""

    _TCKN_RE = re.compile(r"\b[1-9]\d{10}\b")
    _TEL_RE = re.compile(r"(?:\+90|0)?\s*\(?5\d{2}\)?[\s\-]?\d{3}[\s\-]?\d{2}[\s\-]?\d{2}")
    _EMAIL_RE = re.compile(r"\b([a-zA-Z0-9._%+-]{2})[a-zA-Z0-9._%+-]*(@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,})\b")
    _KART_RE = re.compile(r"\b(?:\d[ -]*?){13,16}\b")

    @classmethod
    def tckn_gecerli_mi(cls, tckn: str) -> bool:
        if len(tckn) != 11 or not tckn.isdigit() or tckn[0] == "0":
            return False
        rakamlar = [int(c) for c in tckn]
        tek_top = sum(rakamlar[0:9:2])
        cift_top = sum(rakamlar[1:8:2])
        h10 = ((tek_top * 7) - cift_top) % 10
        h11 = sum(rakamlar[:10]) % 10
        return rakamlar[9] == h10 and rakamlar[10] == h11

    @classmethod
    def maskele(cls, metin: str) -> str:
        sonuc = cls._EMAIL_RE.sub(r"\1***\2", metin)

        def _tckn_degistir(m: re.Match[str]) -> str:
            aday = m.group(0)
            return f"{aday[:2]}*******{aday[-2:]}" if cls.tckn_gecerli_mi(aday) else aday

        sonuc = cls._TCKN_RE.sub(_tckn_degistir, sonuc)
        sonuc = cls._TEL_RE.sub(lambda m: f"{m.group(0)[:4]}***{m.group(0)[-2:]}", sonuc)

        def _kart_degistir(m: re.Match[str]) -> str:
            sadece_rakam = re.sub(r"\D", "", m.group(0))
            if len(sadece_rakam) == 16:
                return f"{sadece_rakam[:4]}-****-****-{sadece_rakam[-4:]}"
            return m.group(0)

        sonuc = cls._KART_RE.sub(_kart_degistir, sonuc)
        return sonuc


# ---------------------------------------------------------------------------
# 2. Makine Öğrenmesi Tabanlı Türkçe Dolandırıcılık Sınıflandırıcısı
# ---------------------------------------------------------------------------

class NaiveBayesDolandiricilikModeli:
    """LeleSoftware Laplace yumuşatmalı Multinomial Naive Bayes metin sınıflandırıcısı."""

    VARSAYILAN_EGITIM_VERISI: List[Tuple[str, int]] = [
        # Dolandırıcılık (1)
        ("e-devlet vergi iadesi hak kazandınız hemen linke tıklayın kart bilgilerinizi girin", 1),
        ("hakkınızda icra takibi başlatılmıştır uzlaşma için hemen verilen ibana ödeme yapın", 1),
        ("hesabınız bloke edildi kimlik doğrulama için şifrenizi ve sms kodunu paylaşın", 1),
        ("yapay zeka destekli kripto yatırım botu ile günde yüzde 30 garanti kazanç hemen katıl", 1),
        ("anne telefonum kırıldı bu yeni numaram acil bu ibana para gönder lütfen kimseye söyleme", 1),
        ("ptt kargo adres hatası teslimat için 14 tl gümrük ücreti ödeyin tıklayın", 1),
        ("savcılık soruşturması adınız terör örgütüne karıştı güvenlik için altın ve parayı teslim edin", 1),
        ("borsa tüyosu vip whatsapp grubu yüksek getiri garantisi hemen üye ol para yatır", 1),
        ("banka promosyon iadesi tanımlandı kredi kartı numaranızı ve cvv kodunu doğrulayın", 1),
        ("sesli arama yaptım ulaşamadım acil ameliyat parası lazım bu hesaba fast ile at", 1),
        ("çekilişten telefon kazandınız vergi harcı ödeyerek hemen teslim alın", 1),
        ("e-devlet hgs borcunuz var son gün bugün haciz gelmeden hemen öde", 1),
        # Meşru (0)
        ("yarın saat 14:00 toplantı notlarını paylaştım inceleyip geri bildirim verir misiniz", 0),
        ("siparişiniz kargoya verildi takip numaranız ile resmi uygulamadan izleyebilirsiniz", 0),
        ("doğum günün kutlu olsun akşam yemekte görüşmek üzere", 0),
        ("faturanızın son ödeme tarihi 28 kasım otomatik ödeme talimatınız bulunmaktadır", 0),
        ("proje sunum dosyasını güncelledim ekte paylaşıyorum iyi çalışmalar", 0),
        ("randevunuz yarın sabah 10:30 olarak onaylanmıştır iyi günler dileriz", 0),
        ("kütüphane kitap iade süreniz 3 gün sonra dolacaktır uzatmak için sisteme girebilirsiniz", 0),
        ("hafta sonu istanbul hava durumu güneşli olacak yürüyüş planı yapalım mı", 0),
        ("aylık bültenimize hoş geldiniz yeni makalelerimizi web sitemizden okuyabilirsiniz", 0),
        ("elektrik kesintisi bakım çalışması nedeniyle saat 13:00 ile 15:00 arası planlanmıştır", 0),
    ]

    def __init__(self, alpha: float = 1.0) -> None:
        self.alpha = alpha
        self.sinif_sayilari: Dict[int, int] = {0: 0, 1: 0}
        self.kelime_sayilari: Dict[int, Dict[str, int]] = {0: {}, 1: {}}
        self.toplam_kelime: Dict[int, int] = {0: 0, 1: 0}
        self.sozluk: set[str] = set()
        self.egit(self.VARSAYILAN_EGITIM_VERISI)

    def egit(self, veri_seti: Sequence[Tuple[str, int]]) -> None:
        for metin, etiket in veri_seti:
            self.sinif_sayilari[etiket] += 1
            for token in metin_tokenize(metin):
                self.sozluk.add(token)
                self.kelime_sayilari[etiket][token] = self.kelime_sayilari[etiket].get(token, 0) + 1
                self.toplam_kelime[etiket] += 1

    def olasilik_tahmin_et(self, metin: str) -> float:
        """Metnin dolandırıcılık olma olasılığını [0.0, 1.0] aralığında döndürür."""
        toplam_belge = self.sinif_sayilari[0] + self.sinif_sayilari[1]
        if toplam_belge == 0:
            return 0.5

        tokenlar = metin_tokenize(metin)
        sozluk_boyutu = max(len(self.sozluk), 1)

        log_olasiliklar: Dict[int, float] = {}
        for sinif in (0, 1):
            log_p = math.log((self.sinif_sayilari[sinif] + self.alpha) / (toplam_belge + 2 * self.alpha))
            payda = self.toplam_kelime[sinif] + self.alpha * sozluk_boyutu
            for token in tokenlar:
                sayim = self.kelime_sayilari[sinif].get(token, 0)
                log_p += math.log((sayim + self.alpha) / payda)
            log_olasiliklar[sinif] = log_p

        maks_log = max(log_olasiliklar[0], log_olasiliklar[1])
        p0 = math.exp(log_olasiliklar[0] - maks_log)
        p1 = math.exp(log_olasiliklar[1] - maks_log)
        return p1 / (p0 + p1)


# ---------------------------------------------------------------------------
# 3. URL & IOC Analizörü
# ---------------------------------------------------------------------------

class URLveIOCAnalizoru:
    """URL oltalama analizi, typosquatting tespiti ve IOC çıkarımı yapar."""

    _URL_RE = re.compile(r"https?://[^\s<>\"'()]+", re.IGNORECASE)
    _IBAN_RE = re.compile(r"\bTR\d{2}(?:\s?\d{4}){5}\s?\d{2}\b", re.IGNORECASE)
    _BTC_RE = re.compile(r"\b(?:bc1[a-z0-9]{25,59}|[13][a-km-zA-HJ-NP-Z1-9]{25,34})\b")
    _ETH_RE = re.compile(r"\b0x[a-fA-F0-9]{40}\b")
    _TRC20_RE = re.compile(r"\bT[A-Za-z1-9]{33}\b")
    _TEL_RE = re.compile(r"(?:\+90|0)?\s*\(?5\d{2}\)?[\s\-]?\d{3}[\s\-]?\d{2}[\s\-]?\d{2}")
    _IP_HOST_RE = re.compile(r"^\d{1,3}(?:\.\d{1,3}){3}$")

    @classmethod
    def url_analiz_et(cls, url: str) -> Dict[str, Any]:
        ayrisik = urllib.parse.urlparse(url)
        host = (ayrisik.hostname or "").lower()
        puan = 0.0
        bulgular: List[str] = []

        if not host:
            return {"url": url, "puan": 25.0, "bulgular": ["Geçersiz veya ayrıştırılamayan URL"]}

        if ayrisik.scheme != "https":
            puan += 12.0
            bulgular.append("HTTPS şifrelemesi kullanılmıyor")

        if cls._IP_HOST_RE.match(host):
            puan += 35.0
            bulgular.append("Alan adı yerine doğrudan IP adresi kullanılıyor")

        if "xn--" in host:
            puan += 30.0
            bulgular.append("Punycode/IDN homograf saldırı şüphesi (xn--)")

        if any(host.endswith(tld) for tld in SUPHELI_TLDLER):
            puan += 25.0
            bulgular.append("Yüksek riskli / oltalama yaygın TLD uzantısı")

        if host.count(".") >= 3 and not host.endswith(".gov.tr"):
            puan += 15.0
            bulgular.append("Aşırı alt alan adı (subdomain) katmanı")

        for resmi in KORUNAN_ALAN_ADLARI:
            if host == resmi or host.endswith("." + resmi):
                break
            kok_resmi = resmi.split(".")[0]
            if kok_resmi in host and resmi not in host:
                puan += 40.0
                bulgular.append(f"Kurum marka taklidi tespit edildi ({resmi})")
                break
            if levenshtein_mesafesi(host, resmi) <= 2:
                puan += 45.0
                bulgular.append(f"Typosquatting şüphesi: '{host}' -> '{resmi}'")
                break

        yol_ve_sorgu = f"{ayrisik.path} {ayrisik.query}".lower()
        if any(k in yol_ve_sorgu for k in ("giris", "login", "verify", "dogrula", "iade", "odeme", "hgs", "icra")):
            puan += 15.0
            bulgular.append("URL yolunda oltalama/ödeme anahtar kelimesi")

        return {"url": url, "host": host, "puan": min(puan, 100.0), "bulgular": bulgular}

    @classmethod
    def ioc_cikar(cls, metin: str, ek_urller: Optional[Sequence[str]] = None) -> IOCBulgular:
        urller = list(dict.fromkeys(cls._URL_RE.findall(metin) + list(ek_urller or [])))
        supheli_urller = []
        for u in urller:
            analiz = cls.url_analiz_et(u)
            if analiz["puan"] >= 20.0:
                supheli_urller.append(analiz)

        ham_ibanlar = cls._IBAN_RE.findall(metin)
        gecerli_ibanlar = list(
            dict.fromkeys(re.sub(r"\s+", "", i.upper()) for i in ham_ibanlar if tr_iban_dogrula(i))
        )

        kripto = list(
            dict.fromkeys(
                cls._BTC_RE.findall(metin) + cls._ETH_RE.findall(metin) + cls._TRC20_RE.findall(metin)
            )
        )

        telefonlar_maskeli = [
            f"{t[:4]}***{t[-2:]}" for t in dict.fromkeys(cls._TEL_RE.findall(metin))
        ]

        return IOCBulgular(
            urller=urller,
            supheli_urller=supheli_urller,
            ibanlar=gecerli_ibanlar,
            kripto_adresleri=kripto,
            telefonlar_maskeli=telefonlar_maskeli,
        )


# ---------------------------------------------------------------------------
# 4. Adli Bilişim Delil Kasası (SHA-256 Hash Zinciri + SQLite)
# ---------------------------------------------------------------------------

class AdliDelilKasasi:
    """LeleSoftware adli delil bütünlüğü için SHA-256 zinciri tutan SQLite kasası."""

    def __init__(self, db_yolu: pathlib.Path) -> None:
        self.db_yolu = db_yolu
        self._tablo_hazirla()

    def _baglan(self) -> sqlite3.Connection:
        return sqlite3.connect(str(self.db_yolu))

    def _tablo_hazirla(self) -> None:
        with self._baglan() as conn:
            conn.execute(
                """
                CREATE TABLE IF NOT EXISTS delil_zinciri (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    olay_id TEXT UNIQUE NOT NULL,
                    uretici_etiketi TEXT NOT NULL,
                    kayit_zamani TEXT NOT NULL,
                    risk_skoru REAL NOT NULL,
                    dolandiricilik_turu TEXT NOT NULL,
                    onceki_hash TEXT NOT NULL,
                    delil_hash TEXT NOT NULL,
                    rapor_json TEXT NOT NULL
                )
                """
            )

    def son_hash_getir(self) -> str:
        with self._baglan() as conn:
            satir = conn.execute(
                "SELECT delil_hash FROM delil_zinciri ORDER BY id DESC LIMIT 1"
            ).fetchone()
            return satir[0] if satir else ("0" * 64)

    def kaydet(self, sonuc: AnalizSonucu) -> str:
        onceki_hash = self.son_hash_getir()
        rapor_sozluk = dataclasses.asdict(sonuc)
        rapor_json = json.dumps(rapor_sozluk, ensure_ascii=False, sort_keys=True)
        zincir_verisi = f"{onceki_hash}|{sonuc.olay_id}|{sonuc.analiz_zamani}|{rapor_json}"
        yeni_hash = hashlib.sha256(zincir_verisi.encode("utf-8")).hexdigest()

        with self._baglan() as conn:
            conn.execute(
                """
                INSERT OR REPLACE INTO delil_zinciri
                (olay_id, uretici_etiketi, kayit_zamani, risk_skoru, dolandiricilik_turu, onceki_hash, delil_hash, rapor_json)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    sonuc.olay_id,
                    sonuc.uretici_etiketi,
                    sonuc.analiz_zamani,
                    sonuc.risk_skoru,
                    sonuc.dolandiricilik_turu.value,
                    onceki_hash,
                    yeni_hash,
                    rapor_json,
                ),
            )
        return yeni_hash

    def zincir_dogrula(self) -> bool:
        """Kasadaki tüm kayıtların hash zinciri bütünlüğünü doğrular."""
        with self._baglan() as conn:
            satirlar = conn.execute(
                "SELECT olay_id, kayit_zamani, onceki_hash, delil_hash, rapor_json "
                "FROM delil_zinciri ORDER BY id ASC"
            ).fetchall()

        beklenen_onceki = "0" * 64
        for olay_id, kayit_zamani, onceki_hash, delil_hash, rapor_json in satirlar:
            if onceki_hash != beklenen_onceki:
                return False
            hesaplanan = hashlib.sha256(
                f"{onceki_hash}|{olay_id}|{kayit_zamani}|{rapor_json}".encode("utf-8")
            ).hexdigest()
            if hesaplanan != delil_hash:
                return False
            beklenen_onceki = delil_hash
        return True


# ---------------------------------------------------------------------------
# 5. Ana LeleSoftware Siber Polis AI Motoru & T.C. Mevzuat Eşleştirici
# ---------------------------------------------------------------------------

class SiberPolisAI:
    """
    LeleSoftware Siber Polis AI — Yapay zeka destekli internet dolandırıcılığı
    tespit, hukuki sınıflandırma ve T.C. mevzuatına uygun ihbar hazırlama motoru.
    """

    MARKA = __brand__
    URUN = __product__
    SURUM = __version__

    _AI_DEEPFAKE_DESENLERI = (
        r"ses(ini|imi)\s+duy", r"telefonum\s+kırıldı", r"yeni\s+numaram",
        r"acil\s+(para|ameliyat|kefalet|destek)", r"kimseye\s+söyleme",
        r"görüntülü\s+aramada", r"ses\s+klon",
    )
    _KAMU_TAKLIDI_DESENLERI = (
        r"e-?devlet", r"vergi\s+iadesi", r"icra\s+takibi", r"savcılık",
        r"emniyet", r"hgs\s+borc", r"mahkeme\s+dosya", r"ptt\s+kargo",
    )
    _BANKA_FINANS_DESENLERI = (
        r"kredi\s+kart", r"cvv", r"sms\s+kod", r"hesabınız\s+bloke",
        r"promosyon\s+iadesi", r"fast\s+ile", r"iban",
    )
    _YATIRIM_KRIPTO_DESENLERI = (
        r"garanti\s+kazanç", r"yüzde\s+\d+\s+kâr", r"yüksek\s+getiri",
        r"kripto", r"borsa\s+tüyo", r"vip\s+gru[bp]", r"kaldıraçlı",
        r"yapay\s+zeka\s+bot", r"yatırım\s+yap",
    )
    _ACILIYET_DESENLERI = (
        r"hemen\s+tıkla", r"son\s+gün", r"acil", r"derhal", r"dakika\s+içinde", r"bloke\s+edilecek",
    )

    def __init__(self, ihbar_esigi: float = 70.0, db_yolu: Optional[pathlib.Path] = None) -> None:
        self.ihbar_esigi = ihbar_esigi
        self.ml_model = NaiveBayesDolandiricilikModeli()
        self.delil_kasasi = AdliDelilKasasi(db_yolu) if db_yolu else None

    def analiz_et(self, olay: OlayGirdisi) -> AnalizSonucu:
        metin_kucuk = turkce_kucult(olay.icerik)
        ml_olasilik = self.ml_model.olasilik_tahmin_et(olay.icerik)
        ioc = URLveIOCAnalizoru.ioc_cikar(olay.icerik, olay.url_listesi)

        nedenler: List[str] = []
        kural_puani = 0.0

        deepfake_eslesme = sum(1 for p in self._AI_DEEPFAKE_DESENLERI if re.search(p, metin_kucuk))
        kamu_eslesme = sum(1 for p in self._KAMU_TAKLIDI_DESENLERI if re.search(p, metin_kucuk))
        banka_eslesme = sum(1 for p in self._BANKA_FINANS_DESENLERI if re.search(p, metin_kucuk))
        yatirim_eslesme = sum(1 for p in self._YATIRIM_KRIPTO_DESENLERI if re.search(p, metin_kucuk))
        aciliyet_eslesme = sum(1 for p in self._ACILIYET_DESENLERI if re.search(p, metin_kucuk))

        if deepfake_eslesme:
            kural_puani += min(deepfake_eslesme * 20.0, 45.0)
            nedenler.append(f"Yapay zeka / sosyal mühendislik acil para veya kimlik taklidi göstergesi ({deepfake_eslesme} eşleşme)")
        if kamu_eslesme:
            kural_puani += min(kamu_eslesme * 18.0, 40.0)
            nedenler.append(f"Kamu kurumu / adli makam taklidi göstergesi ({kamu_eslesme} eşleşme)")
        if banka_eslesme:
            kural_puani += min(banka_eslesme * 15.0, 35.0)
            nedenler.append(f"Banka / finansal kimlik bilgisi talebi ({banka_eslesme} eşleşme)")
        if yatirim_eslesme:
            kural_puani += min(yatirim_eslesme * 18.0, 40.0)
            nedenler.append(f"Sahte yatırım / kripto yüksek kazanç vaadi ({yatirim_eslesme} eşleşme)")
        if aciliyet_eslesme:
            kural_puani += min(aciliyet_eslesme * 10.0, 20.0)
            nedenler.append("Yapay aciliyet ve baskı dili tespit edildi")

        if ioc.supheli_urller:
            maks_url_puan = max(u["puan"] for u in ioc.supheli_urller)
            kural_puani += maks_url_puan * 0.55
            nedenler.append(f"{len(ioc.supheli_urller)} adet şüpheli/oltalama URL tespit edildi")
        if ioc.ibanlar:
            kural_puani += 15.0
            nedenler.append(f"Doğrulanmış TR IBAN numarası içeriyor ({len(ioc.ibanlar)} adet)")
        if ioc.kripto_adresleri:
            kural_puani += 20.0
            yatirim_eslesme += 1
            nedenler.append(f"Kripto para cüzdan adresi içeriyor ({len(ioc.kripto_adresleri)} adet)")

        hibrit_skor = min(round((ml_olasilik * 40.0) + min(kural_puani, 60.0), 2), 100.0)

        if ml_olasilik >= 0.70:
            nedenler.append(f"Yapay zeka metin sınıflandırıcısı yüksek dolandırıcılık olasılığı verdi (%{ml_olasilik * 100:.1f})")

        if hibrit_skor >= 85.0:
            seviye = RiskSeviyesi.KRITIK
        elif hibrit_skor >= 70.0:
            seviye = RiskSeviyesi.YUKSEK
        elif hibrit_skor >= 40.0:
            seviye = RiskSeviyesi.ORTA
        else:
            seviye = RiskSeviyesi.DUSUK

        tur = self._tur_belirle(
            hibrit_skor, deepfake_eslesme, kamu_eslesme, banka_eslesme, yatirim_eslesme, bool(ioc.supheli_urller)
        )
        kanunlar, kanallar = self._mevzuat_ve_kanal_eslestir(tur, ioc)

        maskeli = KVKKMaskeleyici.maskele(olay.icerik)
        delil_ozeti = f"{__brand__}|{olay.olay_id}|{olay.tespit_zamani}|{olay.kaynak_kanal}|{olay.icerik}"
        delil_sha256 = hashlib.sha256(delil_ozeti.encode("utf-8")).hexdigest()

        sonuc = AnalizSonucu(
            olay_id=olay.olay_id,
            risk_skoru=hibrit_skor,
            risk_seviyesi=seviye,
            dolandiricilik_turu=tur,
            ml_olasilik=round(ml_olasilik, 4),
            nedenler=nedenler or ["Belirgin dolandırıcılık göstergesi tespit edilmedi"],
            ioc=ioc,
            ilgili_kanunlar=kanunlar,
            hedef_ihbar_kanallari=kanallar,
            maskeli_icerik=maskeli,
            delil_sha256=delil_sha256,
            otomatik_ihbar_gerekli=hibrit_skor >= self.ihbar_esigi,
            analiz_zamani=datetime.datetime.now(IST_TZ).isoformat(),
        )

        if self.delil_kasasi is not None:
            self.delil_kasasi.kaydet(sonuc)

        return sonuc

    @staticmethod
    def _tur_belirle(
        skor: float,
        deepfake: int,
        kamu: int,
        banka: int,
        yatirim: int,
        supheli_url: bool,
    ) -> DolandiricilikTuru:
        if skor < 40.0:
            return DolandiricilikTuru.MESRU
        kategoriler = [
            (deepfake, DolandiricilikTuru.YAPAY_ZEKA_DEEPFAKE),
            (kamu, DolandiricilikTuru.OLTALAMA_KAMU),
            (yatirim, DolandiricilikTuru.YATIRIM_KRIPTO),
            (banka, DolandiricilikTuru.OLTALAMA_BANKA),
        ]
        en_yuksek = max(kategoriler, key=lambda x: x[0])
        if en_yuksek[0] > 0:
            return en_yuksek[1]
        if supheli_url:
            return DolandiricilikTuru.OLTALAMA_BANKA
        return DolandiricilikTuru.GENEL_DOLANDIRICILIK

    @staticmethod
    def _mevzuat_ve_kanal_eslestir(
        tur: DolandiricilikTuru, ioc: IOCBulgular
    ) -> Tuple[List[Dict[str, str]], List[Dict[str, str]]]:
        if tur == DolandiricilikTuru.MESRU:
            return [MEVZUAT_REFERANSLARI["KVKK_6698"]], []

        kanunlar = [MEVZUAT_REFERANSLARI["TCK_158_1_F"], MEVZUAT_REFERANSLARI["KVKK_6698"]]
        kanallar = [RESMI_KANALLAR["EGM_SIBER"]]

        if tur == DolandiricilikTuru.OLTALAMA_KAMU:
            kanunlar.append(MEVZUAT_REFERANSLARI["TCK_158_1_E"])
        if tur == DolandiricilikTuru.OLTALAMA_BANKA:
            kanunlar.append(MEVZUAT_REFERANSLARI["TCK_243_245"])
        if ioc.supheli_urller:
            kanunlar.append(MEVZUAT_REFERANSLARI["KANUN_5651"])
            kanallar.insert(0, RESMI_KANALLAR["USOM_SGB"])

        return kanunlar, kanallar


# ---------------------------------------------------------------------------
# 6. Otomatik İhbar Paketi Üretici ve Kontrollü Gönderim Yöneticisi
# ---------------------------------------------------------------------------

class OtomatikIhbarYoneticisi:
    """
    LeleSoftware Siber Polis AI tarafından tespit edilen yüksek riskli olaylar
    için resmi ihbar paketi (JSON + Türkçe ihbar metni) üretir ve yetkili
    SOME/SOC webhook'una insan onaylı (HITL) aktarım gerçekleştirir.
    """

    def __init__(
        self,
        cikti_klasoru: pathlib.Path,
        webhook_url: Optional[str] = None,
        simulasyon_modu: bool = True,
    ) -> None:
        self.cikti_klasoru = cikti_klasoru
        self.cikti_klasoru.mkdir(parents=True, exist_ok=True)
        self.webhook_url = webhook_url
        self.simulasyon_modu = simulasyon_modu

    def resmi_ihbar_metni_olustur(self, sonuc: AnalizSonucu) -> str:
        kanun_satirlari = "\n".join(
            f"  - {k['madde']}: {k['baslik']}" for k in sonuc.ilgili_kanunlar
        )
        kanal_satirlari = "\n".join(
            f"  - {k['kurum']} ({k['ihbar_url']})" for k in sonuc.hedef_ihbar_kanallari
        )
        neden_satirlari = "\n".join(f"  - {n}" for n in sonuc.nedenler)

        return (
            "======================================================================\n"
            f"  {__brand__.upper()} — SİBER POLİS AI v{__version__}\n"
            "  SİBER OLAY VE DOLANDIRICILIK İHBAR BİLDİRİM TASLAĞI\n"
            "======================================================================\n"
            f"Üretici Yazılım    : {sonuc.uretici_etiketi}\n"
            f"Olay Kimliği       : {sonuc.olay_id}\n"
            f"Analiz Zamanı (TRT): {sonuc.analiz_zamani}\n"
            f"Risk Skoru / Düzey : {sonuc.risk_skoru}/100 ({sonuc.risk_seviyesi.value})\n"
            f"Sınıflandırma      : {sonuc.dolandiricilik_turu.value}\n"
            f"Delil SHA-256 Özeti: {sonuc.delil_sha256}\n\n"
            "1. İLGİLİ TÜRKİYE CUMHURİYETİ MEVZUATI:\n"
            f"{kanun_satirlari}\n\n"
            "2. ÖNERİLEN RESMİ İHBAR KANALLARI:\n"
            f"{kanal_satirlari}\n\n"
            "3. TEKNİK BULGULAR VE RİSK NEDENLERİ:\n"
            f"{neden_satirlari}\n\n"
            "4. ÇIKARILAN TEKNİK GÖSTERGELER (IOC):\n"
            f"  - Şüpheli URL'ler : {[u['url'] for u in sonuc.ioc.supheli_urller]}\n"
            f"  - Doğrulanmış IBAN: {sonuc.ioc.ibanlar}\n"
            f"  - Kripto Adresleri: {sonuc.ioc.kripto_adresleri}\n\n"
            "5. KVKK (6698 SAYILI KANUN) UYARINCA MASKELENMİŞ İÇERİK:\n"
            f"  \"{sonuc.maskeli_icerik}\"\n\n"
            f"NOT: Bu belge {__product__} tarafından üretilmiş ön analiz taslağıdır.\n"
            "Resmi başvuru öncesinde yetkili kişi tarafından doğrulanarak ilgili\n"
            "devlet portalına iletilmelidir.\n"
            f"© {datetime.datetime.now(IST_TZ).year} {__brand__} — Tüm Hakları Saklıdır.\n"
            "======================================================================\n"
        )

    def ihbar_hazirla_ve_gonder(
        self, sonuc: AnalizSonucu, insan_onayi: bool = False
    ) -> Dict[str, Any]:
        if not sonuc.otomatik_ihbar_gerekli:
            return {"durum": "ATLANDI", "neden": "Risk skoru ihbar eşiğinin altında."}

        paket = {
            "uretici": __brand__,
            "yazilim": f"{__product__} v{__version__}",
            "olay_id": sonuc.olay_id,
            "analiz_zamani": sonuc.analiz_zamani,
            "risk_skoru": sonuc.risk_skoru,
            "risk_seviyesi": sonuc.risk_seviyesi.value,
            "dolandiricilik_turu": sonuc.dolandiricilik_turu.value,
            "delil_sha256": sonuc.delil_sha256,
            "ioc": dataclasses.asdict(sonuc.ioc),
            "ilgili_kanunlar": sonuc.ilgili_kanunlar,
            "hedef_ihbar_kanallari": sonuc.hedef_ihbar_kanallari,
            "maskeli_icerik": sonuc.maskeli_icerik,
        }

        json_yol = self.cikti_klasoru / f"lelesoftware_ihbar_{sonuc.olay_id}.json"
        txt_yol = self.cikti_klasoru / f"lelesoftware_ihbar_{sonuc.olay_id}.txt"
        json_yol.write_text(json.dumps(paket, ensure_ascii=False, indent=2), encoding="utf-8")
        txt_yol.write_text(self.resmi_ihbar_metni_olustur(sonuc), encoding="utf-8")

        if self.simulasyon_modu or not self.webhook_url:
            return {
                "durum": "TASLAK_HAZIRLANDI",
                "uretici": __brand__,
                "json_dosyasi": str(json_yol),
                "metin_dosyasi": str(txt_yol),
                "webhook_gonderildi": False,
                "mesaj": f"{__brand__} resmi ihbar paketi oluşturuldu (Simülasyon / İnsan incelemesi bekleniyor).",
            }

        if not insan_onayi:
            return {
                "durum": "ONAY_BEKLENIYOR",
                "uretici": __brand__,
                "json_dosyasi": str(json_yol),
                "metin_dosyasi": str(txt_yol),
                "webhook_gonderildi": False,
                "mesaj": "Yetkili webhook gönderimi için insan_onayi=True gereklidir.",
            }

        istek = urllib.request.Request(
            self.webhook_url,
            data=json.dumps(paket, ensure_ascii=False).encode("utf-8"),
            headers={
                "Content-Type": "application/json; charset=utf-8",
                "User-Agent": f"LeleSoftware-SiberPolisAI/{__version__}",
                "X-Powered-By": __brand__,
            },
            method="POST",
        )
        try:
            with urllib.request.urlopen(istek, timeout=10) as yanit:
                return {
                    "durum": "WEBHOOK_GONDERILDI",
                    "uretici": __brand__,
                    "http_kodu": yanit.status,
                    "json_dosyasi": str(json_yol),
                    "metin_dosyasi": str(txt_yol),
                    "webhook_gonderildi": True,
                }
        except urllib.error.URLError as hata:
            return {
                "durum": "WEBHOOK_HATASI",
                "uretici": __brand__,
                "hata": str(hata),
                "json_dosyasi": str(json_yol),
                "metin_dosyasi": str(txt_yol),
                "webhook_gonderildi": False,
            }


# ---------------------------------------------------------------------------
# 7. Otomatik Birim Testleri (LeleSoftware Kalite Doğrulaması)
# ---------------------------------------------------------------------------

class SiberPolisTestleri(unittest.TestCase):
    def test_lelesoftware_marka_etiketi(self) -> None:
        self.assertEqual(SiberPolisAI.MARKA, "LeleSoftware")
        self.assertIn("LELESOFTWARE", LELESOFTWARE_BANNER.upper())

    def test_tr_iban_dogrulama(self) -> None:
        self.assertTrue(tr_iban_dogrula("TR330006100519786457841326"))
        self.assertFalse(tr_iban_dogrula("TR000000000000000000000000"))

    def test_kvkk_maskeleme(self) -> None:
        metin = "İletişim: 0532 123 45 67 ve ahmet.yilmaz@ornek.com"
        maskeli = KVKKMaskeleyici.maskele(metin)
        self.assertNotIn("123 45", maskeli)
        self.assertIn("ah***@ornek.com", maskeli)

    def test_phishing_ve_mevzuat_eslestirme(self) -> None:
        with tempfile.TemporaryDirectory() as gecici:
            db = pathlib.Path(gecici) / "delil.db"
            motor = SiberPolisAI(ihbar_esigi=70.0, db_yolu=db)
            olay = OlayGirdisi(
                olay_id="TEST-001",
                kaynak_kanal="SMS",
                gonderici="Bilinmeyen",
                icerik=(
                    "e-Devlet vergi iadesi hak kazandınız! Son gün bugün, hemen tıklayın: "
                    "http://turkiye-gov-iade.xyz/giris ve kart bilgilerinizi doğrulayın."
                ),
            )
            sonuc = motor.analiz_et(olay)
            self.assertGreaterEqual(sonuc.risk_skoru, 70.0)
            self.assertTrue(sonuc.otomatik_ihbar_gerekli)
            self.assertEqual(sonuc.dolandiricilik_turu, DolandiricilikTuru.OLTALAMA_KAMU)
            self.assertIn("LeleSoftware", sonuc.uretici_etiketi)
            self.assertTrue(motor.delil_kasasi.zincir_dogrula())

            ihbarci = OtomatikIhbarYoneticisi(pathlib.Path(gecici) / "ihbarlar", simulasyon_modu=True)
            cikti = ihbarci.ihbar_hazirla_ve_gonder(sonuc)
            self.assertEqual(cikti["durum"], "TASLAK_HAZIRLANDI")
            self.assertEqual(cikti["uretici"], "LeleSoftware")
            self.assertTrue(pathlib.Path(cikti["json_dosyasi"]).exists())

    def test_kripto_yatirim_siniflandirmasi(self) -> None:
        motor = SiberPolisAI(ihbar_esigi=70.0)
        olay = OlayGirdisi(
            olay_id="TEST-003",
            kaynak_kanal="Sosyal Medya",
            gonderici="@vip_kripto_bot",
            icerik=(
                "Yapay zeka bot ile günde yüzde 30 garanti kazanç! VIP grubumuza katıl, "
                "0x742d35Cc6634C0532925a3b844Bc454e4438f44e adresine yatırım yap."
            ),
        )
        sonuc = motor.analiz_et(olay)
        self.assertEqual(sonuc.dolandiricilik_turu, DolandiricilikTuru.YATIRIM_KRIPTO)
        self.assertTrue(sonuc.otomatik_ihbar_gerekli)

    def test_mesru_mesaj_dusuk_risk(self) -> None:
        motor = SiberPolisAI(ihbar_esigi=70.0)
        olay = OlayGirdisi(
            olay_id="TEST-002",
            kaynak_kanal="E-Posta",
            gonderici="ekip@lelesoftware.com.tr",
            icerik="Yarın saat 14:00 toplantı notlarını paylaştım, inceleyip geri bildirim verir misiniz?",
        )
        sonuc = motor.analiz_et(olay)
        self.assertLess(sonuc.risk_skoru, 40.0)
        self.assertFalse(sonuc.otomatik_ihbar_gerekli)
        self.assertEqual(sonuc.dolandiricilik_turu, DolandiricilikTuru.MESRU)


# ---------------------------------------------------------------------------
# 8. Örnek Çalıştırma (Demo), Tekli Analiz ve CLI
# ---------------------------------------------------------------------------

def demo_calistir() -> None:
    print(LELESOFTWARE_BANNER)
    print()
    with tempfile.TemporaryDirectory(prefix="lelesoftware_siber_polis_") as calisma_dizini:
        dizin = pathlib.Path(calisma_dizini)
        motor = SiberPolisAI(ihbar_esigi=70.0, db_yolu=dizin / "lelesoftware_delil_kasasi.db")
        ihbar_yoneticisi = OtomatikIhbarYoneticisi(dizin / "ihbar_paketleri", simulasyon_modu=True)

        ornek_olaylar = [
            OlayGirdisi(
                olay_id="LS-2026-001",
                kaynak_kanal="SMS",
                gonderici="+905551112233",
                icerik=(
                    "Sayın vatandaşımız, e-Devlet vergi iadesi tanımlandı. Son gün bugün! "
                    "Hemen tıklayın: http://turkiye-gov-iade.xyz/dogrula"
                ),
            ),
            OlayGirdisi(
                olay_id="LS-2026-002",
                kaynak_kanal="WhatsApp",
                gonderici="+905441234567",
                icerik=(
                    "Anne telefonum kırıldı bu yeni numaram, acil ameliyat parası lazım. "
                    "Kimseye söyleme hemen TR330006100519786457841326 hesabına FAST ile gönder."
                ),
            ),
            OlayGirdisi(
                olay_id="LS-2026-003",
                kaynak_kanal="Sosyal Medya",
                gonderici="@vip_kripto_bot",
                icerik=(
                    "Yapay zeka bot ile günde yüzde 30 garanti kazanç! VIP grubumuza katıl, "
                    "0x742d35Cc6634C0532925a3b844Bc454e4438f44e adresine yatırım yap."
                ),
            ),
            OlayGirdisi(
                olay_id="LS-2026-004",
                kaynak_kanal="E-Posta",
                gonderici="bildirim@lelesoftware.com.tr",
                icerik="Yarın saat 10:30 toplantımız için sunum dosyasını güncelledim, iyi çalışmalar.",
            ),
        ]

        for olay in ornek_olaylar:
            sonuc = motor.analiz_et(olay)
            ihbar_sonucu = ihbar_yoneticisi.ihbar_hazirla_ve_gonder(sonuc)
            print(
                f"[{sonuc.olay_id}] Skor: {sonuc.risk_skoru}/100 ({sonuc.risk_seviyesi.value}) "
                f"| Tür: {sonuc.dolandiricilik_turu.value} | İhbar: {ihbar_sonucu['durum']}"
            )
            if sonuc.otomatik_ihbar_gerekli:
                print(f"  -> Kanunlar: {[k['madde'] for k in sonuc.ilgili_kanunlar]}")
                print(f"  -> Kanallar: {[k['kurum'] for k in sonuc.hedef_ihbar_kanallari]}")
        print(
            f"\n[{__brand__}] Adli Delil SHA-256 Zinciri Doğrulaması: "
            f"{'BAŞARILI' if motor.delil_kasasi.zincir_dogrula() else 'HATA'}"
        )


def tekli_analiz_calistir(metin: str) -> None:
    print(LELESOFTWARE_BANNER)
    print()
    motor = SiberPolisAI(ihbar_esigi=70.0)
    olay = OlayGirdisi(
        olay_id=f"LS-{datetime.datetime.now(IST_TZ).strftime('%Y%m%d%H%M%S')}",
        kaynak_kanal="CLI",
        gonderici="KullaniciGirdisi",
        icerik=metin,
    )
    sonuc = motor.analiz_et(olay)
    with tempfile.TemporaryDirectory(prefix="lelesoftware_cli_") as gecici:
        ihbarci = OtomatikIhbarYoneticisi(pathlib.Path(gecici), simulasyon_modu=True)
        print(ihbarci.resmi_ihbar_metni_olustur(sonuc))


def main() -> None:
    parser = argparse.ArgumentParser(
        description=f"{__product__} v{__version__} — T.C. Mevzuatına Uyumlu Dolandırıcılık Tespit ve İhbar Sistemi"
    )
    parser.add_argument("--demo", action="store_true", help="Örnek senaryolarla demoyu çalıştırır")
    parser.add_argument("--test", action="store_true", help="Birim testlerini çalıştırır")
    parser.add_argument("--analiz", type=str, help="Verilen tek bir metni anlık analiz eder")
    args = parser.parse_args()

    if args.test:
        suite = unittest.defaultTestLoader.loadTestsFromTestCase(SiberPolisTestleri)
        sonuc = unittest.TextTestRunner(verbosity=2).run(suite)
        sys.exit(0 if sonuc.wasSuccessful() else 1)
    elif args.analiz:
        tekli_analiz_calistir(args.analiz)
    else:
        demo_calistir()


if __name__ == "__main__":
    main()