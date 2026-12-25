# Arsip

Skrip yang dipakai membuat bahan latih dan soal Yomiwake 2, disimpan supaya cara pembuatannya bisa ditelusuri atau diulang. Isinya catatan kerja: tidak dirawat, dan tidak bisa langsung dijalankan karena masih memakai berkas perantara (`data/hal.pkl`, kisi lama) dan nomor halaman kamus edisi 2026.12.21.

| Skrip | Kerjanya |
| --- | --- |
| `jajar.py`, `kalimat.py`, `emas.py`, `acak.py` | Tatoeba dan UD menjadi kunci, lalu dibagi latih, latihan, dan kunci. Kalimat latih yang mirip soal dibuang |
| `Semu.java`, `saring.py`, `benih.py` | Contoh bacaan otomatis dari takarir: kata yang tulisannya jelas ditulis ulang supaya ambigu (`k`, `j`, `A`, `a`), ditambah contoh kunci (`b`) |
| `ganda.py`, `kolam2.py`, `guru_*.py` | Guru: makna kalimat dari ModernBERT-Ja-130M dipakai memilih bacaan, dan jawaban yang yakin jadi bahan latih (`p`) |
| `aozora.py`, `judul.py`, `wac.py`, `pilih3.py`, `devw.py` | Furigana buatan manusia (`z`) dan soal latihannya |
| `melar.py`, `nama.py` | Kalimat Tatoeba ke gaya lisan dan nama orang (`u`) |
| `kolam.py`, `Ragu.java`, `label.py`, `terima.py` | Kalimat yang paling diragukan model dikumpulkan, dibaca, lalu dikoreksi (`l`, `K`) |
| `ambil_soal.py`, `kunci.py`, `ganda2.py`, `ganda3.py` | Soal manga, obrolan, dan bacaan ganda |
