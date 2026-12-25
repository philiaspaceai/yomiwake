#!/usr/bin/env python3
"""Menyiapkan bahan latih: bahan/latih/* -> <kerja>/latih/*.tsv dengan teks lengkap.

    python3 alat/bahan.py <folder kerja>

Teks takarir film tidak ada di repo ini. Di sini barisnya diunduh dari OPUS lalu dicocokkan dengan sidiknya.
"""
import gzip, pathlib, re, sys

import unduh

AKAR = pathlib.Path(__file__).resolve().parent.parent
kerja = pathlib.Path(sys.argv[1])
tujuan = kerja / 'latih'
tujuan.mkdir(parents=True, exist_ok=True)
teks = unduh.takarir(kerja)
hilang = 0
for berkas in sorted((AKAR / 'bahan/latih').glob('*.tsv*')):
    keluar = []
    for l in (gzip.open if berkas.suffix == '.gz' else open)(berkas, 'rt', encoding='utf8'):
        jenis, t, kunci = l.rstrip('\n').split('\t')
        if re.match('#[0-9a-f]{12}(,|$)', t):
            t = unduh.isi(teks, t[1:])
            if t is None:
                hilang += 1
                continue
        keluar.append(f'{jenis}\t{t}\t{kunci}\n')
    nama = berkas.name.removesuffix('.gz')
    baru = ''.join(keluar)
    if not (tujuan / nama).exists() or (tujuan / nama).read_text('utf8') != baru:
        (tujuan / nama).write_text(baru, 'utf8')
        (tujuan / (nama + '.bin')).unlink(missing_ok=True)
    print(nama, len(keluar), 'contoh')
if hilang:
    print(hilang, 'baris takarir tidak ketemu di unduhannya')
