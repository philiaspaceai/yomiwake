#!/usr/bin/env python3
"""Merakit kamus kerja dari rilis Jitendex JP-ID terbaru.

    python3 alat/kamus.py <folder kerja> <program impor>

Rilisnya dicari seperti di Yomitan: index.json menyebut nomor revisi dan alamat unduhannya.
Hasil: kamus/hal.tsv (satu baris per halaman kata), kamus/mesin/ (berkas mesin cari), kamus/info.json.
"""
import collections, gzip, io, json, pathlib, re, subprocess, sys, time, urllib.parse, urllib.request, zipfile

INDEKS = 'https://github.com/philiaspaceai/jitendex-jp-id/releases/latest/download/index.json'
AKAR = pathlib.Path(__file__).resolve().parent.parent


def ambil(url):
    for coba in range(4):
        try:
            return urllib.request.urlopen(url, timeout=120).read()
        except OSError as e:
            if coba == 3:
                raise SystemExit(f'Gagal mengunduh {url}: {e}')
            time.sleep(2 * (coba + 1))


def pastikan(syarat, pesan):
    if not syarat:
        raise SystemExit(f'Data ditolak: {pesan}')


def daftar(x):
    return x if isinstance(x, list) else [] if x is None or x == '' else [x]


def jenis(x):
    return (x.get('data') or {}).get('content', '') if isinstance(x, dict) else ''


def teks(x):
    if isinstance(x, str):
        return x
    if isinstance(x, list):
        return ''.join(map(teks, x))
    if not x or x.get('tag') == 'rt':
        return ''
    if x.get('tag') == 'img':
        return x.get('alt') or ''
    return teks(x.get('content') or '')


def telusuri(x):
    for y in daftar(x):
        if isinstance(y, dict):
            yield y
            yield from telusuri(y.get('content'))


def baca_isi(glosarium):
    """(alih, kelas, arti). alih terisi kalau entri ini hanya menunjuk ke ejaan lain."""
    kelas, arti, grup = [], [], 0
    for g in glosarium:
        if isinstance(g, list):
            continue
        for x in telusuri(g.get('content')):
            j = jenis(x)
            if j == 'redirect-glossary':
                q = urllib.parse.parse_qs(next(y for y in daftar(x['content']) if isinstance(y, dict) and y.get('tag') == 'a')['href'][1:])
                return (q['query'][0], q.get('primary_reading', q['query'])[0]), None, None
            if j == 'sense-group':
                grup += 1
                if grup == 1:
                    kelas = [(y.get('title') or teks(y.get('content'))).strip() for y in daftar(x.get('content')) if jenis(y) == 'part-of-speech-info']
            if j == 'glossary' and len(arti) < 2:
                for li in daftar(x.get('content')):
                    s = teks(li).strip()
                    if s:
                        arti.append(s)
                        break
    return None, '|'.join(kelas), '; '.join(arti)


def main():
    kerja, impor = pathlib.Path(sys.argv[1]), sys.argv[2]
    tujuan = kerja / 'kamus'
    (tujuan / 'mesin').mkdir(parents=True, exist_ok=True)
    indeks = json.loads(ambil(INDEKS))
    zip_ = zipfile.ZipFile(io.BytesIO(ambil(indeks['downloadUrl'])))
    pastikan(json.loads(zip_.read('index.json'))['revision'] == indeks['revision'], 'isi zip tidak sama dengan index.json')
    print('Jitendex JP-ID', indeks['revision'])

    entri, alih, unik = [], [], {}
    for nama in [n for n in zip_.namelist() if re.fullmatch(r'term_bank_\d+\.json', n)]:
        for kata, baca, tanda, aturan, skor, glosarium, seq, *_ in json.loads(zip_.read(nama)):
            ke, kelas, arti = baca_isi(glosarium)
            if ke:
                alih.append((kata, *ke))
            else:
                entri.append(dict(kata=kata, baca=baca or kata, umum='★' in tanda, aturan=aturan, skor=skor, seq=seq, kelas=kelas, arti=arti))
    pastikan(len(entri) > 250_000 and len(alih) > 100_000, 'jumlah entri jauh di bawah normal')

    # Satu halaman untuk tiap pasangan tulisan + bacaan.
    halaman, per_seq = {}, collections.defaultdict(list)
    for e in entri:
        h = halaman.setdefault((e['kata'], e['baca']), dict(id=len(halaman) + 1, kata=e['kata'], baca=e['baca'], entri=[]))
        e['hal'] = h
        h['entri'].append(e)
        per_seq[e['seq']].append(e)
    hira = lambda s: ''.join(chr(ord(c) - 96) if 'ァ' <= c <= 'ヶ' else c for c in s)
    sering = {}
    for baris in gzip.open(AKAR / 'bahan/jpdb.tsv.gz', 'rt', encoding='utf8'):
        kata, baca, biasa, kana = baris.rstrip('\n').split('\t')
        sering[kata, baca] = (int(biasa) if biasa else None, int(kana) if kana else None)
    for h in halaman.values():
        h['entri'].sort(key=lambda e: (-e['skor'], e['seq']))
        biasa, kana = sering.get((h['kata'], hira(h['baca'])), (None, None))
        h['jpdb'] = (kana or biasa) if h['kata'] == h['baca'] else (biasa or kana)
        h['umum'] = any(e['umum'] for e in h['entri'])
    # Ejaan yang paling lazim dari kata yang sama; ejaan lainnya dianggap tiga kali lebih jarang.
    for h in halaman.values():
        h['utama'] = min(per_seq[h['entri'][0]['seq']], key=lambda e: (-e['skor'], e['hal']['jpdb'] or 1e9))['hal']
    for h in halaman.values():
        if h['utama']['utama'] is not h['utama']:
            h['utama'] = h
    istilah = []
    with open(tujuan / 'hal.tsv', 'w', encoding='utf8') as f:
        for h in halaman.values():
            peringkat = (h['jpdb'] or (30000 if h['umum'] else 400000)) * (1 if h['utama'] is h else 3)
            pertama = h['entri'][0]
            f.write('\t'.join([str(h['id']), '/'.join(str(e['seq']) for e in h['entri']), pertama['kelas'] or '', h['kata'], h['baca'], str(peringkat),
                               re.sub(r'\s+', ' ', pertama['arti'] or '')]) + '\n')
            aturan = ' '.join(dict.fromkeys(a for e in h['entri'] for a in e['aturan'].split()))
            istilah.append([h['kata'], '' if h['kata'] == h['baca'] else h['baca'], '', aturan, 0, h['id'], h['id'], ''])
    for kata, ke, baca in alih:
        h = halaman.get((ke, baca))
        if h and kata != ke:
            aturan = ' '.join(dict.fromkeys(a for e in h['entri'] for a in e['aturan'].split()))
            istilah.append([kata, baca, '', aturan, 0, -h['id'], h['id'], ''])

    bank = tujuan / 'bank.zip'
    with zipfile.ZipFile(bank, 'w', zipfile.ZIP_DEFLATED) as z:
        z.writestr('index.json', json.dumps({'title': 'yomiwake', 'format': 3, 'revision': indeks['revision']}))
        for n, i in enumerate(range(0, len(istilah), 10000), 1):
            z.writestr(f'term_bank_{n}.json', json.dumps(istilah[i:i + 10000], ensure_ascii=False))
    subprocess.run([impor, str(bank), str(tujuan / 'mesin')], check=True)
    bank.unlink()
    json.dump({'revisi': indeks['revision'], 'halaman': len(halaman)}, open(tujuan / 'info.json', 'w'))
    print(len(halaman), 'halaman kata,', len(alih), 'ejaan alihan')


main()
