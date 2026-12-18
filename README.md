# MYDataHub

**Hab Data Terbuka Malaysia / Malaysia Open Data Hub**

Aplikasi Android bebas (Kotlin + Jetpack Compose Material 3 + Rust JNI) yang menghimpunkan 10 kategori data terbuka awam Malaysia dalam satu antara muka dwibahasa (**Bahasa Melayu & English**).

---

## Penafian Rasmi / Disclaimer

> **BUKAN APLIKASI RASMI KERAJAAN / NOT AN OFFICIAL GOVERNMENT APP**
>
> **MYDataHub** ialah projek bebas pihak ketiga yang dibangunkan untuk memudahkan orang awam mencapai data terbuka Malaysia. Aplikasi ini **bukan** aplikasi rasmi, **tidak** mewakili, **tidak** bergabung dengan, dan **tidak** disokong oleh Kerajaan Malaysia atau mana-mana kementerian, jabatan, mahupun agensi kerajaan.

* Semua data dipaparkan **seadanya (*as-is*)** berdasarkan respons API awam dan mungkin menggunakan *cache* tempatan untuk mematuhi had kadar pelayan (*rate limit*).
* **Peringatan Kecemasan:** Bagi amaran cuaca buruk, gempa bumi, bencana, kesihatan, atau keselamatan awam, pengguna dinasihatkan sentiasa merujuk saluran rasmi **MET Malaysia**, **NADMA**, **KKM**, dan **PDRM**.

---

## Sumber Data & Lesen (CC BY 4.0)

Semua set data dalam aplikasi ini diperoleh daripada API terbuka awam rasmi di bawah lesen **Creative Commons Attribution 4.0 International (CC BY 4.0)** serta terma penggunaan portal sumber masing-masing:

| Kategori / Data | Agensi Sumber | Portal Rasmi |
|---|---|---|
| Portal Data Terbuka Utama | Jabatan Digital Negara (JDN) / Data Terbuka Malaysia | [data.gov.my](https://data.gov.my) |
| Cuaca, Amaran & Gempa Bumi | Jabatan Meteorologi Malaysia (MET Malaysia) | [met.gov.my](https://www.met.gov.my) |
| Harga Minyak & PriceCatcher | Kementerian Kewangan (MOF) & KPDN | [data.gov.my](https://data.gov.my) |
| Kadar Pertukaran Mata Wang & OPR | Bank Negara Malaysia (BNM Open API) | [api.bnm.gov.my](https://api.bnm.gov.my) |
| CPI, Tenaga Buruh, Demografi, Utiliti, ICT & Kamus MSIC/MCOICOP | Jabatan Perangkaan Malaysia (DOSM / OpenDOSM) | [open.dosm.gov.my](https://open.dosm.gov.my) |
| Pendaftaran Kenderaan & Pengangkutan Awam (GTFS) | JPJ, APAD & Pengendali Pengangkutan Awam | [data.gov.my](https://data.gov.my) |
| Statistik Keselamatan Awam | Polis Diraja Malaysia (PDRM) | [data.gov.my](https://data.gov.my) |
| Kesihatan (Derma Darah & Fasiliti) | Kementerian Kesihatan Malaysia (KKM / KKMNOW) | [data.moh.gov.my](https://data.moh.gov.my) |
| Pendidikan (Sekolah & Enrolmen) | Kementerian Pendidikan Malaysia (KPM) | [data.gov.my](https://data.gov.my) |

Lesen data terbuka: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)

---

## Privasi & Keselamatan (PDPA 2010)

* **Tiada Pengumpulan Data Peribadi:** MYDataHub tidak mengumpul, menghantar, menjejak, atau menjual sebarang maklumat peribadi pengguna.
* **Storan Tempatan Sahaja:** Pilihan lokasi sejagat (negeri/daerah), bahasa, tema, senarai pantau (*watchlist*), dan *cache* data termampat disimpan sepenuhnya di dalam peranti pengguna.
* **Etika Akses API:** Semua permintaan rangkaian menggunakan HTTPS (`usesCleartextTraffic="false"`), pengehad kadar tetingkap gelangsar Rust (*rate limiter*), dan *cache* tempatan termampat (zlib) bagi mengelakkan bebanan ke atas pelayan awam.

---

## 10 Kategori Data Aktif

1. **Cuaca & Gempa Bumi (MET):** Ramalan 7 hari, amaran cuaca berstruktur, dan senarai gempa bumi dengan kiraan jarak Haversine (Rust).
2. **Pengangkutan Awam (GTFS Realtime):** Penyahkod Protobuf Rust untuk taburan GPS kenderaan masa nyata.
3. **Harga & Kos Sara Hidup:** Harga minyak mingguan (RON95, RON97, Diesel Semenanjung & Sabah/Sarawak/Labuan) serta indeks pantas **PriceCatcher** KPDN di peranti.
4. **Kewangan, Ekonomi & Buruh:** Kadar tukaran MYR & OPR (BNM), inflasi CPI teras, dan kadar pengangguran.
5. **Pengangkutan & Kenderaan:** Statistik penumpang rel/bas harian serta analisis CSV pendaftaran kenderaan **JPJ** oleh Rust JNI.
6. **Demografi & Isi Rumah:** Populasi negeri/daerah, pendapatan/perbelanjaan isi rumah, Gini/kemiskinan, dan kelahiran harian.
7. **Keselamatan Awam (PDRM):** Ringkasan, trend tahunan, dan pecahan jenayah indeks mengikut daerah polis.
8. **Kesihatan (KKM) & Pendidikan (KPM):** Trend derma darah harian, fasiliti kesihatan negeri, serta jumlah sekolah & enrolmen murid mengikut daerah.
9. **Alam Sekitar & Utiliti:** Penggunaan/pengeluaran bekalan air (MLD), penggunaan elektrik (GWh), dan purata bahan pencemar udara.
10. **Sains, Digital & Kamus Kod:** Indikator akses ICT isi rumah serta carian pantas kamus kod **MSIC** & **MCOICOP**.

---

## Seni Bina Teknikal

* **Antaramuka:** Kotlin, Jetpack Compose (Material 3), dwibahasa BM/EN.
* **Enjin Teras:** Rust JNI (`mydatahub_core`) untuk pemampatan *cache* zlib, had kadar API, kiraan Haversine, penyahkodan GTFS Protobuf, serta pengindeksan pantas CSV PriceCatcher dan JPJ.
* **Kemas Kini Aplikasi:** Sistem semakan dan muat turun kemas kini manual dalam aplikasi melalui GitHub Releases.

---

## Lesen Kod Sumber

Kod sumber aplikasi ini dilesenkan di bawah **MIT License** — lihat fail [LICENSE](LICENSE) untuk butiran penuh termasuk klausa penafian jaminan (*"AS IS"*) dan had liabiliti. Lesen ini terpakai kepada kod sumber aplikasi sahaja; set data awam kekal tertakluk kepada lesen **CC BY 4.0** dan terma agensi sumber masing-masing.

---

## Pembangun

Dibangunkan oleh **Musa Bin Sarudin (MuzRC)**.
