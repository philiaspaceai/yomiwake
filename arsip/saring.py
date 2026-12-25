import pickle, random, sys, collections

H = pickle.load(open('data/hal.pkl', 'rb'))
random.seed(5)
o = []
c = collections.Counter()
angka = set('一二三四五六七八九十百千万零〇')
kn = lambda ch: '\u30a0' <= ch <= '\u30ff' or ch in '＝=・'
rebut = collections.Counter()  # tulisan yang punya contoh 'j': jumlah contoh aslinya jangan dikurangi supaya perbandingannya wajar
for f in sys.argv[2:]:
    for l in open(f):
        x = l.rstrip('\n').split('\t')
        if x[5] == 'j':
            rebut[H[int(x[4])][0]] += 1
for f in sys.argv[2:]:
    for l in open(f):
        i, t, a, z, h, j = l.rstrip('\n').split('\t')
        a = int(a)
        z = int(z)
        h = int(h)
        kt, b = H[h][:2]
        s = t[a:z]
        if j == 'k':
            if kt[0] in angka and len(kt) <= 2 and kt not in ('一緒', '一体', '一番', '二人', '一人', '十分'):
                c['angka'] += 1
                continue
            if kt in ('来る',) or kt.endswith('来る') and False:
                e = s[1:]
                if e[:1] in ('た', 'て', 'ま', 'ち', 'そ', 'と') or e.startswith('なさい') or e.startswith('な') and e in ('な', 'なよ'):
                    s = 'き' + e
                elif e[:1] in ('な', 'い', 'よ', 'ら', 'さ', 'ず'):
                    s = 'こ' + e
                t = t[:a] + s + t[z:]
            elif kt.endswith('来る') and s[:1] != 'く':
                pass
            if len(b) >= 4 and H[h][8] > 8000 and random.random() < 0.6:
                c['jarang'] += 1
                continue  # kata sulit jarang ditulis kana
        if j == 'j' and (a and kn(t[a - 1]) or z < len(t) and kn(t[z])) and t[a] in '帯新英武米生':
            c['nama'] += 1
            continue
        if j == 'a' and rebut[kt] >= 5:
            j = 'A'
        if j == 'a' and random.random() < 0.7:
            c['a'] += 1
            continue
        o.append('\t'.join([i if f == sys.argv[2] else 'S' + f[-5] + i[1:], t, str(a), str(a + len(s)) if j == 'k' else str(z), str(h), j]))
o += open('data/benih.tsv').read().splitlines()
open(sys.argv[1], 'w').write('\n'.join(o) + '\n')
print(len(o), dict(c))
