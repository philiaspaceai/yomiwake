# bacaan asli dari korpus furigana NDL -> calon contoh bacaan ganda. keluar: teks, a, z(kanji), bacaan pangkal
import glob, re, pickle, collections, random, sys, zlib
from multiprocessing import Pool

R = {}
P = collections.defaultdict(lambda: collections.defaultdict(set))
kj = lambda c: '\u3400' <= c <= '\u9fff' or c == '々'
hira = lambda s: ''.join(chr(ord(c) - 96) if 'ァ' <= c <= 'ヶ' else c for c in s)


def pj(s):  # たいしょう -> たいしょー, supaya sama dengan ejaan braille
    s = hira(s)
    s = re.sub('(?<=[おこそとのほもよろをごぞどぼぽょ])う', 'ー', s)
    s = re.sub('(?<=[うくすつぬふむゆるぐずづぶぷゅ])う', 'ー', s)
    s = re.sub('(?<=[おこそとのほもよろごぞどぼぽ])お(?=.|$)', 'ー', s)
    return s


for l in open('data/hal.tsv'):
    f = l.rstrip('\n').split('\t')
    k, b, r = f[3], f[4], int(f[5])
    if r > 60000:
        continue
    n = 0
    while n < len(k) and kj(k[n]):
        n += 1
    if n == 0:
        continue
    o = hira(k[n:])
    if o and not hira(b).endswith(o):
        continue
    if any(kj(c) for c in k[n:]):
        continue
    P[(k[:n], o)][pj(b[: len(b) - len(o)] if o else b)] |= set(f[1].split('/'))
ganda = collections.defaultdict(set)  # kanji -> bacaan pangkal yang benar-benar beda kata
for (k, o), v in P.items():
    b = list(v)
    for x in b:
        for y in b:
            if x != y and not v[x] & v[y]:
                ganda[k] |= {x, y}


def kerja(fs):
    o = []
    for f in fs:
        rng = random.Random(zlib.crc32(f.encode()))
        try:
            L = open(f, encoding='utf8').read().split('\n')
        except Exception:
            continue
        t = ''
        K = []

        def tutup():
            if t and not re.search('[ゐゑヰヱ]', t):
                b = [0] + [m.end() for m in re.finditer('[。！？!?]+[」』）]*|[「」『』]', t)] + [len(t)]
                for a, z, r in K:
                    x = max(q for q in b if q <= a)
                    y = min(q for q in b if q >= z)
                    if x == y or y - x < 5:
                        continue
                    if y - x > 60:
                        x = max(x, a - 28)
                        y = min(y, z + 28)
                    o.append((t[x:y], a - x, z - x, t[a:z], r))

        for l in L:
            c = l.split('\t')
            if l.startswith('行番号'):
                tutup()
                t = ''
                K = []
                continue
            if len(c) < 3 or c[2].startswith('[入力') or c[2] == '分かち書き':
                continue
            if c[2] == '漢字' and c[0] in ganda:
                r = pj(c[1])
                if r in ganda[c[0]]:
                    K.append((len(t), len(t) + len(c[0]), r))
            t += c[0]
        tutup()
    return o


if __name__ == '__main__':
    F = sorted(glob.glob('unduh/hurigana/isi/**/*.txt', recursive=True))
    random.seed(3)
    random.shuffle(F)
    bg = [F[i::64] for i in range(64)]
    C = collections.defaultdict(list)
    n = 0
    with Pool(4) as p:
        for o in p.imap_unordered(kerja, bg):
            for x in o:
                n += 1
                C[(x[3], x[4])].append(x)
    print(len(F), 'karya', n, 'calon', len(ganda), 'kanji ganda')
    K = collections.defaultdict(dict)
    for (k, r), v in C.items():
        K[k][r] = len(v)
    print(
        ' '.join(
            f"{k}:{','.join(f'{b}{n}' for b,n in sorted(v.items(),key=lambda x:-x[1]))}"
            for k, v in sorted(K.items(), key=lambda x: -sum(x[1].values()))[:70]
        )
    )
    pickle.dump(dict(C), open('data/aozora.pkl', 'wb'))
