# label.py <masuk.txt> <keluar.tsv> [awalan id]: kalimat berlabel tangan -> bentuk latih 'l', diperiksa terhadap kisi
import sys, re, pickle, collections, subprocess, os

H = pickle.load(open('data/hal.pkl', 'rb'))
idk = collections.defaultdict(list)
for i, h in enumerate(H):
    if h:
        idk[(h[0], h[1])].append(i)
jp = lambda c: '\u3040' <= c <= '\u30ff' or '\u3400' <= c <= '\u9fff' or c in '々〆'
aw = sys.argv[3] if len(sys.argv) > 3 else 'BL'
X = []
for n, l in enumerate(open(sys.argv[1])):
    l = l.strip()
    if not l:
        continue
    t = ''
    g = []
    for tok in l.split():
        m = re.fullmatch(r'([^\[]+)(?:\[([^/\]]+)/([^\]]+)\])?', tok)
        a = len(t)
        t += m[1]
        if any(jp(c) and c != "・" for c in m[1]):
            h = 0
            if m[2]:
                P = idk.get((m[2], m[3]), [])
                if not P:
                    print('kata tidak ada:', n + 1, m[2], m[3])
                else:
                    h = P[0]
            g.append((a, len(t), h))
    X.append((f'{aw}{n}', t, g))
open('kerja/data/_l.tsv', 'w').write(''.join(f'{i}\t{t}\n' for i, t, g in X))
e = dict(os.environ, TANPA_KOMPILASI='1', MEM='2g')
subprocess.run(['bash', 'j.sh', 'Buang', 'data/_l.tsv', 'data/_l.txt'], env=e, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
N = {}
for l in open('data/_l.txt'):
    f = l.rstrip('\n').split('\t')
    d = collections.defaultdict(set)
    for y in f[2].rstrip(';').split(';') if len(f) > 2 and f[2] else []:
        q = y.split(',', 4)
        d[(int(q[0]), int(q[1]))].add(int(q[2]))
    N[f[0]] = d
o = []
b = 0
for i, t, g in X:
    bad = []
    for k, (a, z, h) in enumerate(g):
        c = N[i].get((a, z), set())
        if h and not any(x == h or set(H[x][7]) & set(H[h][7]) and H[x][1] == H[h][1] for x in c):
            bad.append((t[a:z], 'halaman', H[h][0]))
        elif not c and not all('ァ' <= q <= 'ー' for q in t[a:z]) and z - a > 4:
            bad.append((t[a:z], 'tidak ada simpul'))
        elif not c:
            bad.append((t[a:z], '?'))
    if bad:
        b += 1
        print(i, t, bad)
    if not [x for x in bad if x[1] != '?']:
        o.append(f"{i}\t{t}\t{';'.join(f'{a},{z},{h}' for a,z,h in g)}\t\t\tl")
open(sys.argv[2], 'w').write('\n'.join(o) + '\n')
print(len(X), 'kalimat,', len(o), 'dipakai,', b, 'dengan catatan')
