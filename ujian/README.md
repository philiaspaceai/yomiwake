# Soal

| Berkas | Isi |
| --- | --- |
| `kalimat.jsonl` | Manga (OpenMantra) dan obrolan (RealPersonaChat), kunci potongannya ditulis tangan |
| `bacaan.jsonl` | Bacaan ganda dari KWDLC |
| `latihan-bacaan.jsonl` | Bacaan ganda dari Wikipedia, sastra, dan judul buku, serta kata yang ditulis kana |
| `umum.jsonl.gz` | Kalimat Tatoeba dan Universal Dependencies |
| `batas.json` | Nilai terendah yang diterima `./yomiwake uji` |

Tiap soal punya `bagian`:

- **latihan** boleh dibuka kapan saja, dilihat salahnya, dan dipakai memilih setelan.
- **kunci** hanya untuk nilai akhir. Bagian ini sudah dibuka sekali untuk Yomiwake 2, dan kesalahannya sudah dilihat. Untuk membandingkan versi baru dengan Yomiwake 2 masih bisa dipakai, tapi angka resmi versi baru butuh soal kunci yang baru.

Soal yang teksnya tidak boleh disebar ulang hanya menyimpan `sidik` (12 huruf pertama SHA-1 kalimatnya). Teksnya diunduh dari sumbernya oleh `./yomiwake nilai`.

Kolom di `kalimat.jsonl`: `wajib` batas yang harus ada, `boleh` batas yang boleh ada, `lama` batas yang hanya benar menurut aturan potong lama, `lewat` rentang yang tidak dinilai (nama), dan `kata` kata kamus yang harus terpilih.

Di `umum.jsonl.gz`, nomor entri yang diawali `~` berarti kamus tidak punya kata itu persis di rentang tersebut.
