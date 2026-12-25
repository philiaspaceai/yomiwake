# nama.py: ganti トム, メアリー, dst. di kalimat berkunci dengan nama katakana lain yang tidak ada di kamus sebagai katakana -> bentuk 'u'
import re, random, collections, pickle

random.seed(44)
U = 'kerja/'
H = pickle.load(open('data/hal.pkl', 'rb'))
kata = {h[0] for h in H if h}
hira = lambda s: ''.join(chr(ord(c) - 96) if 'ァ' <= c <= 'ヶ' else c for c in s)
baca = collections.defaultdict(int)
for h in H:
    if h:
        baca[hira(h[1])] += 1
C = collections.Counter()
C2 = collections.Counter()
for f in ('subs-0', 'subs-1'):
    for l in open(U + f'teks/{f}.txt'):
        for m in re.finditer(
            '(?<![ァ-ヴー])([ァ-ヴ][ァ-ヴー]{1,7})(?=(・|さん|くん|君|ちゃん|は|が|を|に|と|の|、|！|？|!|\\?|$))', l.strip()
        ):
            C[m[1]] += 1
            C2[m[1]] += m[2] in ('さん', 'くん', 'ちゃん', '・')
N = [(w, c) for w, c in C.items() if c >= 4 and C2[w] >= 2 and C2[w] / c > 0.04 and w not in kata and w.replace('・', '') not in kata]
jebak = [w for w, c in N if baca[hira(w).replace('ー', '')] or baca[hira(w)]]
print(len(N), 'nama, menjebak', len(jebak), jebak[:20])
semua = [w for w, _ in N]
ASAL = [
    'トム',
    'メアリー',
    'ジョン',
    'ボブ',
    'ナンシー',
    'マイク',
    'ビル',
    'ジム',
    'ケン',
    'ベティ',
    'ルーシー',
    'ジェーン',
    'ジャック',
    'メグ',
    'スミス',
    'ブラウン',
    'ヘレン',
    'アン',
    'ジョージ',
    'エミ',
    'ディック',
]
o = []
pola = re.compile('(?<![ァ-ヴー])(' + '|'.join(sorted(ASAL, key=len, reverse=True)) + ')(?![ァ-ヴー])')
for l in open('data/emas.tsv'):
    k, b, t, g = l.rstrip('\n').split('\t')
    if b != 'latih' or k[0] != 'T' or len(t) > 45:
        continue
    M = list(pola.finditer(t))
    if not M:
        continue
    G = [x.split(',') for x in g.split(' ')] if g else []
    G = [[int(a), int(z), q, r] for a, z, q, r in G if not any(int(a) < m.end() and int(z) > m.start() for m in M)]
    peta = []
    s = ''
    p = 0
    ganti = {}
    for m in M:
        s += t[p : m.start()]
        n = ganti.setdefault(m[1], random.choice(jebak if random.random() < 0.6 else semua))
        peta.append((m.start(), m.end(), len(s), len(s) + len(n)))
        s += n
        p = m.end()
    s += t[p:]

    def pd(c):
        d = 0
        for a, z, u, v in peta:
            if c >= z:
                d = v - z
        return c + d

    T = [(pd(a), pd(z), q, r) for a, z, q, r in G] + [(u, v, '?', '') for a, z, u, v in peta]
    T.sort()
    o.append((s, ' '.join(f'{a},{z},{q},{r}' for a, z, q, r in T)))
random.shuffle(o)
o = o[:9000]
open('data/sN.tsv', 'w').write(''.join(f'BU{900000+i}\t{s}\t{g}\t\t\tu\n' for i, (s, g) in enumerate(o)))
print(len(o))
print(*o[:3], sep='\n')
