# label dari guru -> contoh latih murid (jenis 'p'), hanya yang gurunya yakin
import sys, random, collections, numpy as np

sys.argv = [sys.argv[0]] + sys.argv[1:]
import guru_latih as g

Q = sys.argv[1]
K = sys.argv[2]
P = g.baca('data/guru-kolam' + Q + '.tsv')
X = np.load('data/guru-kolam' + Q + '.npy').astype(np.float32)
o = []
c = collections.Counter()
beda = 0
H = g.H
for x, (h, p) in zip(P, g.tebak(P, X, 0.6)):
    if p < 0.85:
        c['ragu'] += 1
        continue
    o.append(f"P{len(o)}\t{x[1]}\t{x[2]}\t{x[3]}\t{h}\tp")
    c['yakin'] += 1
    beda += g.hira(H[h][1]) != g.hira(H[int(x[4])][1])
print(c, 'beda bacaan dengan murid', beda)
random.seed(1)
D = [l for l in o if True]
for l in random.sample(D, 14):
    x = l.split('\t')
    print(x[1][: int(x[2])] + '[' + x[1][int(x[2]) : int(x[3])] + ']' + x[1][int(x[3]) :], H[int(x[4])][1])
B = [(x, h) for x, (h, p) in zip(P, g.tebak(P, X, 0.6)) if p >= 0.85 and g.hira(H[h][1]) != g.hira(H[int(x[4])][1])]
print('--- beda dengan murid')
for x, h in random.sample(B, min(30, len(B))):
    print(x[1][: int(x[2])] + '[' + x[1][int(x[2]) : int(x[3])] + ']' + x[1][int(x[3]) :], 'guru', H[h][1], 'murid', H[int(x[4])][1])
open('data/' + K + '.tsv', 'w').write('\n'.join(o) + '\n')
