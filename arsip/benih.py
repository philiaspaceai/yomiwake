import pickle, collections, re

H = pickle.load(open('data/hal.pkl', 'rb'))
idk = collections.defaultdict(list)
for i, h in enumerate(H):
    if h:
        idk[h[0], h[1]].append(i)
o = []
n = 0
skip = 0
teks = set()
for l in open('data/benih.txt'):
    k, r = l.rstrip('\n').split(': ', 1)
    kt, bc = k.split('/')
    P = idk.get((kt, bc))
    if not P:
        print('tidak ada halaman', k)
        continue
    h = min(P, key=lambda i: H[i][8])
    for s in r.split('|'):
        a = s.index('[')
        z = s.index(']')
        t = s.replace('[', '').replace(']', '')
        o.append(f"B{n}\t{t}\t{a}\t{z-1}\t{h}\tb")
        n += 1
open('data/benih.tsv', 'w').write('\n'.join(o) + '\n')
print(n)
