# KWDLC (bacaan ditulis ahli bahasa) -> calon soal bacaan ganda: id, teks, a, z, kata, baca
import glob, re, pickle, collections, json, random

D = 'kerja/data/'
H = pickle.load(open(D + 'hal.pkl', 'rb'))
P = collections.defaultdict(list)
for i, h in enumerate(H):
    if h:
        P[h[0]].append(i)
hira = lambda s: ''.join(chr(ord(c) - 96) if 'ァ' <= c <= 'ヶ' else c for c in s)
kj = lambda c: '\u3400' <= c <= '\u9fff' or c == '々'
print(H[1])
R = {int(l.split('\t')[0]): int(l.rstrip('\n').split('\t')[5]) for l in open(D + 'hal.tsv')}


def ekor(s):
    n = len(s)
    while n and not kj(s[n - 1]):
        n -= 1
    return s[n:]


C = collections.Counter()
O = []
S = 0
for f in sorted(glob.glob('unduh/kwdlc/r/knp/*/*.knp')):
    d = f.split('/')[-1][:-4]
    T = []
    for l in open(f):
        if l[0] in '#*+' and l[1:2] in (' ', ''):
            continue
        if l.startswith('EOS'):
            S += 1
            t = ''.join(x[0] for x in T)
            p = 0
            if 6 <= len(t) <= 90:
                for x in T:
                    a = p
                    p += len(x[0])
                    s, r, k = x[:3]
                    if (
                        not any(kj(c) for c in s)
                        or x[3] in ('特殊', '接尾辞', '接頭辞')
                        or x[5] in ('人名', '地名', '組織名', '数詞', '固有名詞')
                    ):
                        continue
                    es, ek = ekor(s), ekor(k)
                    if not kj(k[0]) or es and not hira(r).endswith(hira(es)):
                        continue
                    b = hira(r)[: len(r) - len(es)] + hira(ek)
                    Q = [i for i in P.get(k, ()) if R[i] < 60000]
                    B = {hira(H[i][1]) for i in Q}
                    if len(B) < 2 or b not in B:
                        continue
                    e = set().union(*[set(H[i][7]) for i in Q if hira(H[i][1]) == b])
                    lain = [i for i in Q if hira(H[i][1]) != b and not set(H[i][7]) & e]
                    if not lain:
                        continue  # cuma beda cara baca dari kata yang sama
                    C[(k, b)] += 1
                    O.append((d, t, a, p, k, b))
            T = []
            continue
        T.append(l.split(' ')) if l.strip() else None
print(S, 'kalimat', len(O), 'calon')
K = collections.defaultdict(dict)
for (k, b), n in C.items():
    K[k][b] = n
print(
    ' '.join(
        f"{k}:{','.join(f'{b}{n}' for b,n in sorted(v.items(),key=lambda x:-x[1]))}"
        for k, v in sorted(K.items(), key=lambda x: -sum(x[1].values()))[:330]
    )
)
json.dump(O, open('data/ganda2-calon.json', 'w'), ensure_ascii=False)
