#!/usr/bin/env python3
"""Uji bentuk kalimat: python3 alat/uji.py <siapkan|periksa> <folder kerja>

uji/aturan.tsv  kalimat dan banyaknya potongan menurut aturan potong (tanpa tanda baca).
uji/lisan.tsv   bentuk lisan dan kata kamusnya (boleh lebih dari satu, dipisah /). Potongan yang diperiksa ditandai [ ].
Baris yang diakhiri "belum" adalah kekurangan yang sudah diketahui. Kalau sudah bisa, hapus tandanya.
"""
import pathlib, sys

from nilai import Kamus, baca_jawaban

AKAR = pathlib.Path(__file__).resolve().parent.parent
kerja = pathlib.Path(sys.argv[2])


def baris(nama):
    for n, l in enumerate(open(AKAR / 'uji' / f'{nama}.tsv', encoding='utf8'), 1):
        kalimat, kunci, *tanda = l.rstrip('\n').split('\t')
        yield f'{nama}{n}', kalimat, kunci, tanda == ['belum']


soal = [(i, t.replace('[', '').replace(']', ''), t, k, b) for nama in ('aturan', 'lisan') for i, t, k, b in baris(nama)]
if sys.argv[1] == 'siapkan':
    (kerja / 'uji/bentuk.tsv').write_text(''.join(f'{i}\t{t}\n' for i, t, *_ in soal), 'utf8')
    raise SystemExit
K = Kamus(kerja)
J = baca_jawaban(kerja / 'uji/jawab.tsv', {i: {'teks': t} for i, t, *_ in soal})
gagal = 0
for i, t, bertanda, kunci, belum in soal:
    P = J[i]
    if i.startswith('aturan'):
        benar = len(P) == int(kunci)
    else:
        a = bertanda.index('[')
        q = K.seq(i for k in kunci.split('/') for i in K.kata[k])
        benar = any((p.a, p.z) == (a, bertanda.index(']') - 1) and K.seq(p.halaman) & q for p in P)
    if benar == belum:
        gagal += 1
        potong = '|'.join(t[p.a:p.z] + ('[' + '+'.join(K.h[h].kata for h in p.halaman) + ']' if p.halaman else '') for p in P)
        print('SUDAH BISA, hapus tanda belum:' if benar else 'GAGAL:', bertanda, kunci, '->', potong)
print(len(soal), 'bentuk,', gagal, 'tidak sesuai')
sys.exit(gagal > 0)
