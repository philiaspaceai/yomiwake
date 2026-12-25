#!/usr/bin/env python3
"""Soal dan penilaian.

    python3 alat/nilai.py siapkan <folder kerja> [lokal]
    python3 alat/nilai.py nilai <folder kerja> <latihan|kunci> [jumlah kesalahan yang ditampilkan]
    python3 alat/nilai.py batas <folder kerja> lokal

"siapkan" menulis <kerja>/ujian/<bagian>.tsv dan <bagian>-umum.tsv (id, kalimat), yang jawabannya ditunggu di jawab-<bagian>.tsv.
Teks manga, KWDLC, dan takarir diunduh dari sumbernya. Bagian "lokal" berisi soal latihan yang teksnya ada di repo ini, jadi tidak
mengunduh apa-apa. Soal umum dijawab tanpa aturan potong, karena kuncinya memakai cara potong lain.
"""
import collections, gzip, json, pathlib, re, sys

import unduh

AKAR = pathlib.Path(__file__).resolve().parent.parent
SOAL = ['kalimat.jsonl', 'bacaan.jsonl', 'latihan-bacaan.jsonl', 'umum.jsonl.gz']


def siapkan(kerja, lokal):
    sumber = {'manga': unduh.manga, 'bacaan': unduh.kwdlc, 'kana': unduh.takarir}
    teks = {}
    tujuan = kerja / 'ujian'
    tujuan.mkdir(parents=True, exist_ok=True)
    o = []
    for berkas in SOAL:
        for l in (gzip.open if berkas.endswith('.gz') else open)(AKAR / 'ujian' / berkas, 'rt', encoding='utf8'):
            x = json.loads(l)
            if lokal and ('sidik' in x or x['bagian'] != 'latihan'):
                continue
            if 'sidik' in x:
                j = x['jenis']
                if j not in teks:
                    teks[j] = sumber[j](kerja)
                x['teks'] = unduh.isi(teks[j], x.pop('sidik'))
            if lokal:
                x['bagian'] = 'lokal'
            o.append(x)
    for bagian in dict.fromkeys(x['bagian'] for x in o):
        X = [x for x in o if x['bagian'] == bagian]
        (tujuan / f'{bagian}.json').write_text(json.dumps(X, ensure_ascii=False), 'utf8')
        for ekor, umum in (('', False), ('-umum', True)):
            L = [x for x in X if (x['jenis'] in ('tatoeba', 'ud')) == umum]
            (tujuan / f'{bagian}{ekor}.tsv').write_text(''.join(f"{x['id']}\t{x['teks']}\n" for x in L), 'utf8')
            print(f'{bagian}{ekor}', len(L), 'kalimat')


def hira(s):
    return ''.join(chr(ord(c) - 96) if 'ァ' <= c <= 'ヶ' else c for c in s)


def kanji(c):
    return '\u3400' <= c <= '\u9fff' or c in '々〆'


def jepang(c):
    return '\u3040' <= c <= '\u30ff' or kanji(c)


def bunyi(s):
    """Bunyi panjang disamakan: とうきょう dan とーきょー."""
    s = re.sub('(?<=[おこそとのほもよろをごぞどぼぽょうくすつぬふむゆるぐずづぶぷゅ])う', 'ー', hira(s))
    return re.sub('(?<=[おこそとのほもよろごぞどぼぽ])お', 'ー', s)


Halaman = collections.namedtuple('Halaman', 'kata baca seq kelas')
Potong = collections.namedtuple('Potong', 'a z halaman rantai')


class Kamus:
    def __init__(self, kerja):
        self.h = [None]
        self.kata, self.kata_baca, self.seq_tulisan = (collections.defaultdict(list) for _ in range(3))
        for l in open(kerja / 'kamus/hal.tsv', encoding='utf8'):
            f = l.rstrip('\n').split('\t')
            i = len(self.h)
            h = Halaman(f[3], f[4], {int(q) for q in f[1].split('/')}, f[2])
            self.h.append(h)
            self.kata[h.kata].append(i)
            self.kata_baca[h.kata, h.baca].append(i)
            self.seq_tulisan[h.kata] += h.seq

    def seq(self, halaman):
        return set().union(*(self.h[i].seq for i in halaman))


def baca_jawaban(berkas, soal):
    """Potongan tanpa halaman: tanda baca dibuang, yang bersebelahan disatukan."""
    o = {}
    for l in open(berkas, encoding='utf8'):
        i, _, isi = l.rstrip('\n').partition('\t')
        if i not in soal:
            continue
        t, P = soal[i]['teks'], []
        for s in isi.split():
            a, z, h, r = s.split(',')
            p = Potong(int(a), int(z), [int(x) for x in h.split('/') if x != '0'], int(r))
            if not p.halaman:
                if not any(jepang(c) for c in t[p.a:p.z]):
                    continue
                if P and not P[-1].halaman and P[-1].z == p.a:
                    P[-1] = P[-1]._replace(z=p.z)
                    continue
            P.append(p)
        o[i] = P
    return o


# ---- manga dan obrolan: kuncinya ditulis tangan menurut aturan potong

def nilai_kalimat(K, P, x, ketat):
    t, wajib = x['teks'], set(x['wajib']) | {0}
    boleh = wajib | set(x['boleh']) | (set() if ketat else set(x['lama']))
    lewat = lambda c: any(a <= c <= z for a, z in x['lewat'])
    salah = []
    for a, z, h, _ in P:
        if any(u <= a and z <= v for u, v in x['lewat']) or not any(jepang(c) for c in t[a:z]):
            continue
        if a not in boleh and not lewat(a) or z not in boleh and not lewat(z):
            salah.append(('potong', a, z))
        elif any(a < c < z and not lewat(c) for c in wajib):
            majemuk = h and K.h[h[0]].kata == t[a:z] and all(kanji(c) or 'ァ' <= c <= 'ー' for c in t[a:z])
            if not majemuk and not (h and 'ungkapan' in K.h[h[0]].kelas):
                salah.append(('gabung', a, z))
    for a, z, kata, baca in x['kata']:
        q = K.seq(K.kata_baca[kata, baca])
        kena = [p for p in P if p.a < z and p.z > a]
        if any(K.h[i].seq & q and hira(K.h[i].baca) == hira(baca) for p in kena for i in p.halaman):
            continue
        if kena and kena[0].halaman and 'ungkapan' in K.h[kena[0].halaman[0]].kelas:
            continue
        salah.append(('arti', a, z))
    return salah


# ---- bacaan ganda

def nilai_bacaan(K, P, x):
    a, z, kata, baca = x['awal'], x['akhir'], x['kata'], x['baca']
    n = len(kata)
    while n and not kanji(kata[n - 1]):
        n -= 1
    ekor = hira(kata[n:])
    pangkal = baca[:len(baca) - len(ekor)] if ekor else baca
    q = K.seq(i for i in K.kata[kata] if hira(K.h[i].baca) == baca)
    p = next((p for p in P if p.a <= a < p.z), None)
    for i in p.halaman if p else ():
        h, b = K.h[i], hira(K.h[i].baca)
        if p.a == a and h.seq & q and (b == baca or p.z == z or not K.kata[kata]):
            return True
        # Bagian dari kata yang lebih panjang.
        if (p.a != a or p.z != z) and kata[:n] in h.kata and h.kata != kata and (b.startswith(pangkal) if h.kata.startswith(kata[:n]) else pangkal in b):
            return True
    return False


def nilai_furigana(K, P, x):
    a, z, r = x['awal'], x['akhir'], x['baca']
    k = x['teks'][a:z]
    p = next((p for p in P if p.a <= a < p.z), None)
    for i in p.halaman if p else ():
        kata, b = K.h[i].kata, bunyi(K.h[i].baca)
        n = len(kata)
        while n and not kanji(kata[n - 1]):
            n -= 1
        if p.a == a and kata.startswith(k) and b.startswith(r):
            if n > len(k) or b[len(r):] == bunyi(kata[n:]) or not all(c in b for c in kata[n:]):
                return True
        if (p.a < a or p.z > z) and k in kata and r in b and kata != k and n > len(k):
            return True
    return False


def nilai_kana(K, P, x):
    q = K.seq(K.kata_baca[x['kata'], x['baca']])
    return any(p.a == x['awal'] and p.z >= x['akhir'] and K.seq(p.halaman) & q for p in P)


# ---- tulisan umum

def nilai_tatoeba(K, P, x):
    """Tatoeba memisah lebih halus dari kamus, jadi frasa yang ada di kamus tidak dihitung salah."""
    t, salah, lewat = x['teks'], [], -1
    benar = lambda p, q, b: bool(p.halaman and K.h[p.halaman[0]].seq & q and (not b or hira(K.h[p.halaman[0]].baca) == hira(b)))
    for a, z, q, b in (s.split(',') for s in x['token']):
        a, z = int(a), int(z)
        utuh = q[:1] != '~'  # ~: kamus tidak punya kata itu persis di rentang ini
        q = set(map(int, q.lstrip('~').split('/'))) if q.strip('~') else set()
        if not jepang(t[a]) or a < lewat:
            continue
        kena = [p for p in P if p.a < z and p.z > a]
        if len(kena) == 2 and kena[0].a == a and q and benar(kena[0], q, b) and kena[1].halaman and kena[1].z > z \
                and K.h[kena[1].halaman[0]].baca in ('する', 'できる', 'される'):
            lewat = kena[1].z
        elif any(p.a < a < p.z < z or a < p.a < z < p.z for p in kena):
            salah.append(('potong', a, z))
        elif len(kena) == 1 and kena[0].a <= a and kena[0].z >= z:
            p = kena[0]
            if (p.a, p.z) == (a, z):
                setara = p.halaman and q & {2089020, 2654250, 1628500, 1008340} and K.h[p.halaman[0]].kata == t[a:z]
                if q and not benar(p, q, b) and not (p.halaman and (setara or not utuh)):
                    salah.append(('arti', a, z))
            elif p.a == a:
                lewat = p.z if p.rantai and benar(p, q, b) else 0
        elif not (kena and q and kena[0].a == a and benar(kena[0], q, b)):
            salah.append(('pecah', a, z))
    return salah


def nilai_ud(K, P, x):
    t, G = x['teks'], [s.split(',') for s in x['token']]
    batas = {int(g[i]) for g in G for i in (0, 1)}
    di = {(int(g[0]), int(g[1])): g for g in G}
    salah = []
    for p in P:
        muka = t[p.a:p.z]
        if not any(jepang(c) for c in muka):
            continue
        if p.a not in batas or p.z not in batas:
            salah.append(('potong', p.a, p.z))
            continue
        g = di.get((p.a, p.z))
        if not g or g[4][:2] in ('補助', '空白') or '固有' in g[4] or '数詞' in g[4] or not p.halaman:
            continue
        h = K.h[p.halaman[0]]
        tugas = g[4][:1] == '助' or all('ァ' <= c <= 'ー' for c in muka)
        if not (hira(h.baca) == g[5] or h.kata == g[6] or set(K.seq_tulisan[g[6]]) & h.seq or h.kata == muka and tugas):
            salah.append(('arti', p.a, p.z))
    return salah


def nilai(kerja, bagian, tampil=0):
    K = Kamus(kerja)
    soal = {x['id']: x for x in json.loads((kerja / f'ujian/{bagian}.json').read_text('utf8'))}
    J = baca_jawaban(kerja / f'ujian/jawab-{bagian}.tsv', soal) | baca_jawaban(kerja / f'ujian/jawab-{bagian}-umum.tsv', soal)
    lain = {'bacaan': nilai_bacaan, 'wiki': nilai_furigana, 'buku': nilai_furigana, 'kana': nilai_kana}
    skor = collections.defaultdict(lambda: [0, 0])
    contoh = collections.defaultdict(list)
    for i, x in soal.items():
        j = x['jenis']
        if j in lain:
            r = [] if lain[j](K, J[i], x) else [('arti', x['awal'], x['akhir'])]
        elif j == 'tatoeba':
            r = nilai_tatoeba(K, J[i], x)
        elif j == 'ud':
            r = nilai_ud(K, J[i], x)
        else:
            r = nilai_kalimat(K, J[i], x, True)
            skor[j + ' (aturan potong lama)'][0] += not nilai_kalimat(K, J[i], x, False)
            skor[j + ' (aturan potong lama)'][1] += 1
        skor[j][0] += not r
        skor[j][1] += 1
        if r:
            contoh[j].append((x, r))
    for j, (b, n) in skor.items():
        print(f'{j:32}{b:6}/{n:<6}{100 * b / n:.1f}%')
    for j, L in contoh.items() if tampil else ():
        print(f'\n{j}')
        for x, r in L[:tampil]:
            t = x['teks']
            potong = '|'.join(t[p.a:p.z] + ('[' + '+'.join(K.h[h].kata + '/' + K.h[h].baca for h in p.halaman) + ']' if any(p.a < z and p.z > a for _, a, z in r) else '') for p in J[x['id']])
            print(' ', x['id'], *(f'{s}:{t[a:z]}' for s, a, z in r[:3]), x.get('baca', ''), '|', potong[:160])
    return {j: b / n for j, (b, n) in skor.items()}


def batas(kerja, bagian):
    """Gagal kalau nilainya turun di bawah ujian/batas.json."""
    skor = nilai(kerja, bagian)
    turun = [f'{j} harus paling sedikit {100 * b:.1f}%' for j, b in json.loads((AKAR / 'ujian/batas.json').read_text('utf8')).items() if skor[j] < b]
    if turun:
        raise SystemExit('Nilai turun: ' + ', '.join(turun))


if __name__ == '__main__':
    kerja = pathlib.Path(sys.argv[2])
    if sys.argv[1] == 'siapkan':
        siapkan(kerja, sys.argv[3:] == ['lokal'])
    elif sys.argv[1] == 'batas':
        batas(kerja, sys.argv[3])
    else:
        nilai(kerja, sys.argv[3], int(sys.argv[4]) if len(sys.argv) > 4 else 0)
