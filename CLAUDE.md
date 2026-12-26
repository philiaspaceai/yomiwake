# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Yomiwake adalah model pemotong kalimat Jepang yang sekaligus memilih kata kamus dan bacaannya. Nama di kode, komentar, dokumen, dan pesan commit berbahasa Indonesia.

**Repo ini berdiri sendiri.** Jangan memakai kode, data, atau kunci dari repo Philia Space lain. Kamusnya hanya diambil dari rilis publik `jitendex-jp-id` lewat `index.json`.

## Perintah

Butuh JDK 21, Python 3.10 (tanpa paket tambahan), CMake, Ninja, dan GCC 14 (`CC`/`CXX` untuk kompilator lain).

```sh
./yomiwake siapkan                 # rakit C++ dan Java, unduh kamus terbaru ke kerja/kamus
./yomiwake rakit                   # rakit ulang saja; wajib setelah mengubah kode Java atau C++
./yomiwake baca 今日は早く帰る        # coba satu kalimat
./yomiwake uji                     # uji otomatis, sama dengan CI (sekitar satu menit)
./yomiwake nilai latihan 20        # nilai lengkap + 20 kesalahan pertama tiap jenis soal
./yomiwake latih kerja/baru.bin    # latih ulang, sekitar setengah jam dengan 4 inti dan 14 GB memori
YOMIWAKE_MODEL=kerja/baru.bin ./yomiwake nilai latihan   # nilai model lain
```

Semua hasil sementara ada di `kerja/` (tidak ikut commit; pindahkan dengan `YOMIWAKE_KERJA`). `nilai` dan `latih` mengunduh teks soal dan takarir saat pertama dipakai; `uji` hanya memakai yang ada di repo, selain kamusnya. Uji bentuk kalimat adalah baris di `uji/aturan.tsv` (jumlah potongan) dan `uji/lisan.tsv` (kata kamusnya), jadi menambah uji cukup menambah baris.

## Susunan besar

```
rilis kamus + bahan/jpdb  →  alat/kamus.py  →  kerja/kamus (hal.tsv + berkas mesin)
kalimat  →  Kisi (Mesin C++)  →  Pemilih (Model)  →  Rangkai  →  potongan
bahan/latih  →  alat/bahan.py  →  Latih kisi  →  Contoh  →  Latih latih  →  model
```

- `Kisi` mengumpulkan semua potongan yang mungkin. Kata yang tidak ada di sini tidak akan pernah terpilih, jadi bentuk lisan baru ditambahkan di sini.
- `Pemilih` adalah CRF: ciri di-hash ke 2^23 bobot, dipakai untuk menjawab (Viterbi) dan belajar (maju-mundur + AdaGrad).
- `Contoh` menerjemahkan kunci bahan latih menjadi simpul emas. Bentuk kuncinya ada di `bahan/README.md`.
- `Rangkai` adalah aturan potong yang disepakati, dijalankan sesudah model memilih. Soal umum dinilai tanpa aturan ini (`mentah`).
- `Kamus`, `Rantai`, dan `Mesin` menyimpan isinya secara statis, jadi satu proses Java hanya bisa memuat satu model dan satu kamus. `Yomiwake.baca` aman dipanggil dari banyak utas; `Pemilih` tidak.
- `arsip/` berisi skrip pembuat bahan yang tidak dirawat dan tidak bisa langsung dijalankan.

## Yang mudah terlewat

- Mengubah ciri di `Pemilih`, `Model.laci`, `Huruf.jenis`, daftar `Kamus.GOLONGAN`, atau `Kamus.sidik` membuat model yang ada tidak berlaku lagi. Harus dilatih ulang.
- Mengubah `Kisi` atau kamus membuat kisi latih basi. Hapus `kerja/latih/*.bin` sebelum melatih. Kalau yang berubah bahannya, kisinya dibuat ulang sendiri.
- `nilai` tidak menyiapkan ulang soal yang sudah ada. Hapus `kerja/ujian` setelah mengubah isi `ujian/`.
- Nilai bergantung pada edisi kamus (`kerja/kamus/info.json`). Bandingkan dua model dengan edisi yang sama; `siapkan` selalu mengambil yang terbaru. Angka di README memakai edisi 2026.12.21.0.
- Kata dikenali dari tulisan + bacaan (`Kamus.sidik`). Jangan menyimpan nomor halaman di model, bahan, atau soal, karena nomornya berubah di tiap edisi kamus.
- Latihan memakai empat utas tanpa kunci, jadi hasilnya sedikit berbeda tiap kali. Melatih ulang dari bahan yang sama persis pernah memberi manga 93,6%, obrolan 94,2%, dan bacaan 89,1% di soal kunci (model resminya 94,0%, 96,7%, dan 89,4%). Selisih sekecil itu belum tentu berarti; bandingkan juga soal latihan, yang jumlahnya lebih banyak.
- Soal `kunci` hanya untuk nilai akhir, tidak untuk memilih setelan, dan tidak boleh masuk bahan latih. Soal kunci sekarang sudah dibuka; versi baru butuh yang baru (`ujian/README.md`).
- Memasang model baru berarti mengganti `model/yomiwake.bin`, menaikkan nomor versi dan tabel hasil di README, dan memeriksa `ujian/batas.json`. Aplikasi PhiLook memakai salinan model dan kodenya sendiri, jadi perubahan di sini tidak sampai ke sana dengan sendirinya. Sesudah pemotongan, PhiLook juga punya aturan sendiri untuk kata majemuk (使いきれる) dan bentuk hormat (おしめ下さい), jadi hasil keduanya memang bisa berbeda.
- Teks takarir (OPUS), OpenMantra, dan KWDLC tidak boleh ditaruh di repo, juga di contoh atau uji. Simpan sidiknya saja. OpenMantra dan KWDLC juga tidak boleh dipakai melatih.
- Baris bertanda `belum` di `uji/` adalah kekurangan yang sudah diketahui. Uji gagal kalau ternyata sudah bisa, supaya tandanya dihapus.
- `mesin/cari.cpp` adalah salinan `lookup.cpp` dari hoshidicts yang diubah. Periksa lagi waktu submodulnya diperbarui.
