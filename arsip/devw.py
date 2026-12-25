# sisihkan 1500 contoh alami (Wikipedia) + 1000 seimbang (judul buku + sastra) dari bahan latih, jadi soal latihan bacaan tambahan
import pickle, random, json, re

random.seed(77)
W = pickle.load(open('data/wac.pkl', 'rb'))
w = [x for v in W.values() for x in v]
teks = sorted({x[0] for x in w})
random.shuffle(teks)
th = set(teks[:1700])
D = [x for x in w if x[0] in th]
random.shuffle(D)
D = D[:1500]
o = []
S = set()
for i, x in enumerate(D):
    o.append({'id': f'W{i}', 't': x[0], 'a': x[1], 'z': x[2], 'r': x[4]})
    S.add(x[0])
L = []
for f, n in (('sY', 500), ('sZ', 500)):
    R = [l.rstrip('\n').split('\t') for l in open(f'data/{f}.tsv')]
    idx = [i for i, x in enumerate(R) if x[1] not in S and not (f == 'sY' and x[1] in teks[1700:])]
    random.shuffle(idx)
    for i in idx[:n]:
        x = R[i]
        o.append({'id': f'Z{len(o)}', 't': x[1], 'a': int(x[2]), 'z': int(x[3]), 'r': x[4]})
        S.add(x[1])
for f in ('sY', 'sZ'):
    R = [l.rstrip('\n').split('\t') for l in open(f'data/{f}.tsv')]
    n = 0
    for x in R:
        if x[1] in S or x[1] in th:
            x[5] = 'x'
            n += 1
    open(f'data/{f}h.tsv', 'w').write('\n'.join('\t'.join(x) for x in R) + '\n')
    print(f, 'disisihkan', n)
json.dump(o, open('data/devw.json', 'w'), ensure_ascii=False)
open('data/devw.tsv', 'w').write(''.join(f"{x['id']}\t{x['t']}\n" for x in o))
print(len(o))
