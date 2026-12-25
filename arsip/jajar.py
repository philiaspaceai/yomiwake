# Tatoeba + indeks JMdict -> latih.jsonl: teks dan potongan [a, z, [seq yang benar], kata, baca]
import csv, re, sqlite3, json, unicodedata, collections, hashlib

c = sqlite3.connect('kerja/kamus.db')
seqKB = collections.defaultdict(set)
seqK = collections.defaultdict(set)
hal = {}
for i, k, b in c.execute('select id,kata,baca from halaman'):
    hal[i] = (k, b or k)
for h, s in c.execute('select hal,seq from entri'):
    k, b = hal[h]
    seqKB[k, b].add(s)
    seqK[k].add(s)
seqB = collections.defaultdict(set)
for (k, b), s in seqKB.items():
    seqB[b] |= s
semua = set().union(*seqKB.values())
teks = {}
for l in open('data/tatoeba/jpn_sentences.tsv'):
    i, _, t = l.rstrip('\n').split('\t')
    teks[i] = t
P = re.compile(r'^([^\(\[\{~|]+)(?:\|\d+)?(?:\(([^)]*)\))?(?:\[(\d+)\])?(?:\{([^}]*)\})?(~?)$')
hira = lambda s: ''.join(chr(ord(x) - 96) if 'ァ' <= x <= 'ヶ' else x for x in s)
st = collections.Counter()
out = open('data/tatoeba.jsonl', 'w')
lihat = set()
for l in open('data/tatoeba/jpn_indices.csv'):
    f = l.rstrip('\n').split('\t')
    t = teks.get(f[0])
    if not t:
        st['tanpa teks'] += 1
        continue
    if t in lihat:
        st['kembar'] += 1
        continue
    lihat.add(t)
    p = 0
    g = []
    bolong = 0
    gagal = False
    for w in f[2].split():
        m = P.match(w)
        if not m:
            st['bentuk aneh'] += 1
            continue
        kata, baca, _, muka, cek = m.groups()
        muka = muka or kata
        st['potong'] += 1
        a = t.find(muka, p)
        if a < 0:
            st['tak ketemu'] += 1
            gagal = True
            break
        if baca and baca[0] == '#':
            s = {int(baca[1:])}
        elif baca:
            s = seqKB.get((kata, baca)) or seqB.get(baca, set()) & seqK.get(kata, set())
        else:
            s = seqKB.get((kata, kata)) if all('\u3040' <= x <= '\u30ff' for x in kata) and (kata, kata) in seqKB else seqK.get(kata)
        s = {x for x in (s or ()) if x in semua}
        if not s:
            st['tanpa seq'] += 1
        g.append([a, a + len(muka), sorted(s), kata, baca or '', 1 if cek else 0])
        p = a + len(muka)
    if gagal:
        continue
    # sisa yang tidak tertutup: jumlah huruf Jepang di luar potongan
    tutup = [0] * len(t)
    for a, z, *_ in g:
        for i in range(a, z):
            tutup[i] = 1
    b = sum(1 for i, x in enumerate(t) if not tutup[i] and ('\u3040' <= x <= '\u309f' or '\u3400' <= x <= '\u9fff'))
    st['kalimat'] += 1
    st['bolong'] += b > 0
    out.write(json.dumps({'id': f[0], 't': t, 'g': g, 'b': b}, ensure_ascii=False) + '\n')
print(st)
