# Bahan latih

`jpdb.tsv.gz` adalah peringkat JPDB: tulisan, bacaan, peringkat ejaan itu, peringkat ejaan kananya. Dipakai perakit kamus, bukan pelatih.

`latih/` berisi 735 ribu contoh. Kolomnya jenis, kalimat, dan kunci, dipisah tab. Semua letak dihitung per huruf dari nol, ujungnya tidak ikut.

| Berkas | Jenis | Contoh | Asal |
| --- | --- | --- | --- |
| `tatoeba.tsv.gz` | `T` | 144.515 | Kalimat Tatoeba dengan indeks kata JMdict |
| | `u` | 29.541 | Kalimat Tatoeba yang ditulis ulang ke gaya lisan (すごーい, 知らねー) atau diganti namanya |
| `ud.tsv.gz` | `U` | 7.011 | UD Japanese-GSD, dipotong ahli bahasa |
| `bacaan-*.tsv.gz` | `z` | 382.261 | Furigana buatan manusia: sastra Aozora, judul buku, Wikipedia |
| `takarir.tsv.gz` | `k` `j` `A` `a` `p` | 169.650 | Takarir film, dilabeli otomatis |
| `tulis.tsv` | `l` `K` `b` | 1.533 | Kalimat yang ditulis sendiri untuk kelemahan tertentu |
| `obrolan.tsv` | `l` `K` | 481 | RealPersonaChat, diperiksa satu per satu |

## Bentuk kunci

- `T`, `u`: `awal,akhir,seq/seq,bacaan` untuk tiap kata, dipisah spasi. `seq` adalah nomor entri JMdict. `?` berarti nama atau kata asing.
- `U`: `awal,akhir,awal bunsetsu,awal kata panjang,kelas kata,bacaan lema,lema`.
- `z`: `awal,akhir,bacaan` untuk satu kanji atau deretan kanji. Bunyi panjangnya ditulis ー.
- `k` `j` `A` `a` `p` `b`: `awal,akhir,tulisan,bacaan` untuk satu kata sasaran. Sisa kalimatnya bebas.
- `l` `K`: seperti di atas untuk banyak kata, dipisah `;`. `*` berarti kata kamus mana pun, `?` berarti di luar kamus.

Yang tidak disebut kunci dibiarkan bebas, dan model menjumlahkan semua jalur yang tidak bertentangan dengannya.

Bedanya tiap jenis: `k` tulisannya diubah ke kana, `j` diubah ke kanji, `A` dan `a` apa adanya, `p` dipilih model guru, `b` contoh kunci (dihitung empat kali), `l` koreksi, `K` jawaban model yang sudah dibaca dan dianggap benar. Beratnya masing-masing ada di `Latih.berat`.

## Teks takarir

Takarir film tidak boleh disebar ulang, jadi kolom kalimatnya hanya `#` + 12 huruf pertama SHA-1 barisnya. `alat/bahan.py` mengunduh korpusnya dari OPUS lalu mengisi teksnya. Bentuk `#sidik,awal,akhir,ganti` berarti satu bagiannya ditulis ulang.

## Menambah bahan

Tambahkan baris ke `tulis.tsv`, atau buat berkas baru di `latih/`; semua berkas di situ otomatis ikut dilatih. Kalimat dari `ujian/` tidak boleh masuk ke sini.
