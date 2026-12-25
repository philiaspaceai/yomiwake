# Yomiwake

Yomiwake (読み分け) memotong kalimat Jepang menjadi kata, lalu memilih kata kamus dan cara baca yang tepat untuk tiap potongannya.

```
$ ./yomiwake baca 今日は早く帰らないといけない。
今日	今日【きょう】 hari ini; ...
は	は menandai topik kalimat ...
早く	早く【はやく】 lebih awal; ...
帰らないといけない	帰る【かえる】 pulang; ... + と kalau; dan + いけない buruk; ...
。
```

Modelnya berukuran 3 MB, jalan tanpa internet dan tanpa GPU, dan selalu memberi jawaban yang sama untuk kalimat yang sama. Kamusnya [Jitendex JP-ID](https://github.com/philiaspaceai/jitendex-jp-id), diambil dari rilis terbarunya lewat `index.json` seperti di Yomitan.

## Memakai

Butuh Linux, JDK 21, Python 3.10, CMake, Ninja, dan GCC 14.

```sh
git clone --recurse-submodules https://github.com/philiaspaceai/yomiwake
cd yomiwake
./yomiwake siapkan          # rakit programnya dan ambil kamus terbaru
./yomiwake baca 市場で魚を買った
```

Dari Java:

```java
Yomiwake y = new Yomiwake(Path.of("model/yomiwake.bin"), Path.of("kerja/kamus"));
for (Yomiwake.Potongan p : y.baca("すごーい、ご用意できましたか？")) System.out.println(p.teks() + " " + p.kata());
```

## Cara kerja

1. **Kisi.** Kamus dicari di tiap letak huruf, jadi semua potongan yang mungkin terkumpul, termasuk bentuk konjugasi dan bentuk lisan seperti すごーい, 行こっ, dan すんの.
2. **Memilih.** Model CRF memberi nilai ke tiap kata dan tiap sambungan antarkata berdasarkan huruf dan kata di sekitarnya, lalu mengambil jalur dengan jumlah tertinggi.
3. **Aturan potong.** Kata kerja disatukan dengan akhirannya (行かなければならない, 噛まないで), お/ご menempel ke katanya, dan bunyi panjang ikut kata di depannya.

Kata dikenali dari tulisan dan bacaannya, bukan dari nomor urut kamus. Kamus boleh diperbarui tanpa melatih ulang.

## Hasil

Yomiwake 2 diuji dengan soal yang tidak pernah dipakai selama latihan. Soalnya dibuka sekali, dan modelnya tidak diubah lagi sesudahnya.

| Soal | Yomiwake 1 | Yomiwake 2 |
| --- | --- | --- |
| Manga, 234 kalimat | 87,6% | **94,0%** |
| Obrolan, 120 kalimat | 91,7% | **96,7%** |
| Bacaan ganda, 881 kata | 87,4% | **89,4%** |

Manga dan obrolan dihitung per kalimat: satu potongan salah berarti kalimatnya salah. Kuncinya ditulis tangan menurut aturan potong di atas. Tanpa aturan itu, Yomiwake 1 dan 2 sama-sama 94,0% di manga. Bacaan ganda hanya menilai kata yang tulisannya punya beberapa bacaan, seperti 辛い (つらい/からい), dengan kunci dari korpus KWDLC.

Di tulisan biasa hasilnya hampir tidak berubah dari Yomiwake 1: 94,2% kalimat Tatoeba dan 92,8% kalimat Universal Dependencies benar.

Yang masih lemah: kata yang kedua bacaannya sama-sama masuk akal di kalimat pendek, dan bahasa sastra lama.

## Mengembangkan

```sh
./yomiwake uji                      # uji otomatis, sekitar satu menit
./yomiwake nilai latihan 20         # nilai lengkap di soal latihan, tampilkan 20 kesalahan
./yomiwake latih kerja/baru.bin     # latih ulang, sekitar setengah jam dengan 4 inti dan 14 GB memori
YOMIWAKE_MODEL=kerja/baru.bin ./yomiwake nilai latihan
```

| Folder | Isi |
| --- | --- |
| `model/` | Model jadi |
| `java/` | Kisi, pemilih, aturan potong, dan pelatih. Hanya memakai pustaka bawaan Java |
| `mesin/` | Mesin cari kamus (C++) |
| `bahan/` | Bahan latih, [asal dan bentuknya](bahan/README.md) |
| `ujian/` | Soal dan kunci, [cara menilainya](ujian/README.md) |
| `uji/` | Daftar bentuk kalimat untuk uji otomatis |
| `alat/` | Perakit kamus, penyiap bahan, dan penilai |
| `arsip/` | Catatan kerja pembuatan bahan |

Hasil latih ulang tidak persis sama tiap kali. Selisih beberapa kalimat di satu jenis soal itu wajar.

Nomor versi naik tiap kali model dilatih ulang dan lulus ujian baru.

## Lisensi

Kode dan model: [GPL-3.0](LICENSE). Bahan latih dan soal mengikuti lisensi sumbernya masing-masing, lihat [PIHAK-KETIGA.md](PIHAK-KETIGA.md).
