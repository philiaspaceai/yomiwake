# bahan bacaan manusia dalam jumlah besar, dipotong pendek di sekitar kata sasarannya
import pickle, random, json, sys

random.seed(31)
DV = {x['t'] for x in json.load(open('data/devw.json'))}
W0 = pickle.load(open('data/wac.pkl', 'rb'))
w = [x for v in W0.values() for x in v]
teks = sorted({x[0] for x in w})
random.seed(77)
random.shuffle(teks)
th = set(teks[:1700])
random.seed(31)


def ambil(C, cap, ident):
    K = {}
    o = []
    for k, r in C:
        K.setdefault(k, []).append(r)
    for (k, r), v in C.items():
        if len(v) < 10 or not any(len(C[(k, x)]) >= 10 for x in K[k] if x != r):
            continue
        s = {}
        random.shuffle(v)
        for t, a, z, _, _ in v:
            if t in DV or t in th:
                continue
            u = max(0, a - 14)
            q = min(len(t), z + 14)
            x = t[u:q]
            key = t[max(0, a - 3) : z + 3]
            if key in s:
                continue
            s[key] = (x, a - u, z - u, r)
            if len(s) >= cap:
                break
        o += s.values()
    random.shuffle(o)
    return o


A = ambil(pickle.load(open('data/aozora.pkl', 'rb')), int(sys.argv[1]), 0)
J = ambil(pickle.load(open('data/judul.pkl', 'rb')), int(sys.argv[2]), 1)
W = [(t[max(0, a - 14) : z + 14], a - max(0, a - 14), z - max(0, a - 14), r) for t, a, z, _, r in w if t not in th and t not in DV]
o = A + J + W
random.shuffle(o)
print(len(A), len(J), len(W), len(o))
n = len(o) // 2
for f, L, b in (('sP', o[:n], 1000000), ('sQ', o[n:], 2000000)):
    open(f'data/{f}.tsv', 'w').write(''.join(f'BA{b+i}\t{t}\t{a}\t{z}\t{r}\tz\n' for i, (t, a, z, r) in enumerate(L)))
