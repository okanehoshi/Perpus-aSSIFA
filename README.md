# Perpus Assifa

Aplikasi perpustakaan digital Android dengan antarmuka gelap, aksen ungu, dan dukungan aksesibilitas TalkBack.

## Status saat ini

Versi awal menyediakan dua halaman yang dapat digeser secara horizontal:

- **Diagnosis**: kolom keluhan pasien dan kerangka keluaran analisis.
- **Perpustakaan**: kategori Anatomi, Fisiologi, Refleksi, Shiatsu, Meridian, Massage, dan Patologi.

Koleksi buku belum dimasukkan. Karena itu, aplikasi belum membuat kesimpulan anatomi atau rekomendasi terapi. Analisis klinis harus ditautkan ke materi sumber dan tidak boleh mengarang titik atau teknik.

## Build

Buka proyek dengan Android Studio atau jalankan:

```bash
gradle assembleDebug
```

GitHub Actions menjalankan build debug setiap ada push ke `main`, pull request, atau pemicu manual.

## Tahap berikutnya

1. Impor dua arsip materi buku milik pengguna.
2. Ekstrak dan indeks judul, kategori, isi, serta nomor halaman bila tersedia.
3. Bangun pencarian lokal yang menampilkan sumber.
4. Hubungkan analisis keluhan dengan materi yang ditemukan, termasuk batasan dan tanda bahaya.
5. Uji TalkBack, navigasi, serta perilaku geser di perangkat nyata.

Initial Android project scaffold committed. CI build is the next verification gate.
