# terima.py <ragu.tsv> <tampil.txt> <koreksi.txt> <keluar.tsv>: yang tidak dikoreksi dianggap sah; hasil bentuk 'l' (koreksi) dan 'k' (sah)
import sys, re, pickle, collections, os, subprocess

H = pickle.load(open('data/hal.pkl', 'rb'))
idk = collections.defaultdict(list)
for i, h in enumerate(H):
    if h:
        idk[(h[0], h[1])].append(i)
jp = lambda c: '\u3040' <= c <= '\u30ff' or '\u3400' <= c <= '\u9fff' or c in '々〆'
R = {l.split('\t')[0]: l.rstrip('\n').split('\t') for l in open(sys.argv[1])}
T = [l.strip() for l in open(sys.argv[2])]
K = {}
B = set()
for l in open(sys.argv[3]):
    l = l.strip()
    if not l:
        continue
    if l[0] == '!':
        B.add(l[1:])
        continue
    i, s = l.split(' ', 1)
    if s.startswith('@ '):  # ganti sebagian: lama => potongan baru ; ...
        x = R[i]
        P = [(int(q[0]), int(q[1]), int(q[2])) for q in (y.split(',') for y in x[3].split(' '))]
        ok = True
        for g in s[2:].split(' ; '):
            lm, br = [z.strip() for z in g.split('=>')]
            c = [
                n for n in range(len(x[1])) if x[1].startswith(lm, n) and any(p[0] == n for p in P) and any(p[1] == n + len(lm) for p in P)
            ]
            if not c:
                print('bagian tidak ketemu', i, lm)
                ok = False
                continue
            T_ = []
            n = c[0]
            for tok in br.split():
                m = re.fullmatch(r'([^\[]+)(?:\[([^\]]+)\])?', tok)
                h = 0
                if m[2] == '?':
                    h = -1
                elif m[2]:
                    Q = idk.get(tuple(m[2].split('/')), [])
                    h = Q[0] if Q else 0
                    if not Q:
                        print('kata tidak ada', i, m[2])
                T_.append((n, n + len(m[1]), h))
                n += len(m[1])
            if n != c[0] + len(lm):
                print('panjang beda', i, lm, br)
                ok = False
            P = [p for p in P if p[1] <= c[0] or p[0] >= c[0] + len(lm)] + T_
        if ok:
            K[i] = sorted(P)
        else:
            B.add(i)
        continue
    K[i] = s
for i in list(K) + list(B):
    if i not in R:
        print('id tidak ada', i)
o = []
cek = []
for i in dict.fromkeys(T + list(K)):
    if i in B or i not in R:
        continue
    t = R[i][1]
    if i in K and isinstance(K[i], list):
        cek.append((i, t, [p for p in K[i] if any(jp(c) and c != '・' for c in t[p[0] : p[1]])]))
    elif i in K:
        u = ''
        g = []
        for tok in K[i].split():
            m = re.fullmatch(r'([^\[]+)(?:\[([^\]]+)\])?', tok)
            a = len(u)
            u += m[1]
            if any(jp(c) and c != "・" for c in m[1]):
                h = 0
                if m[2] == '?':
                    h = -1
                elif m[2]:
                    P = idk.get(tuple(m[2].split('/')), [])
                    if not P:
                        print('kata tidak ada', i, m[2])
                        continue
                    h = P[0]
                g.append((a, len(u), h))
        if u != t:
            print('teks beda', i, u, '|', t)
            continue
        cek.append((i, t, g))
    else:
        o.append(
            f"BK{i}\t{t}\t{';'.join(','.join(y.split(',')[:3]) for y in R[i][3].split(' ') if any(jp(c) for c in t[int(y.split(',')[0]):int(y.split(',')[1])]))}\t\t\tK"
        )
open('data/_l.tsv', 'w').write(''.join(f'{i}\t{t}\n' for i, t, g in cek))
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
for i, t, g in cek:
    bad = [
        t[a:z]
        for a, z, h in g
        if h > 0 and not any(x == h or set(H[x][7]) & set(H[h][7]) and H[x][1] == H[h][1] for x in N[i].get((a, z), ()))
    ]
    if bad:
        print('simpul tidak ada', i, bad)
        continue
    o.append(f"BL{i}\t{t}\t{';'.join(f'{a},{z},{h}' for a,z,h in g)}\t\t\tl")
open(sys.argv[4], 'w').write('\n'.join(o) + '\n')
open('data/sudah.txt', 'a').write('\n'.join(T) + '\n')
print(len(o), 'label,', sum(x.endswith('\tl') for x in o), 'koreksi')
