import collections, random, pickle

random.seed(2)
H = pickle.load(open('data/hal.pkl', 'rb'))
hira = lambda s: ''.join(chr(ord(c) - 96) if 'ァ' <= c <= 'ヶ' else c for c in s)
L = [l.rstrip('\n').split('\t') for l in open('data/calon-latih.tsv')]
random.shuffle(L)


def pangkal(s):
    n = 0
    while n < len(s) and ('\u3400' <= s[n] <= '\u9fff' or s[n] == '々'):
        n += 1
    return s[:n] or s[:1]


c = collections.defaultdict(collections.Counter)
for x in L:
    if x[0] in ('Tdev', 'Udev'):
        continue
    g = x[4].split(',')[0]
    c[pangkal(x[1][int(x[2]) : int(x[3])])][hira(H[int(g)][1])] += 1
ramai = {k for k, v in c.items() if len(v) > 1 and sorted(v.values())[-2] >= 6}
print('tulisan yang benar-benar rebutan', len(ramai), sum(sum(c[k].values()) for k in ramai))
n = collections.Counter()
o = []
for x in L:
    p = pangkal(x[1][int(x[2]) : int(x[3])])
    if p not in ramai:
        continue
    if x[0] in ('Tdev', 'Udev'):
        o.append(x)
        continue
    r = hira(H[int(x[4].split(',')[0])][1])
    q = min(90, 20 + 3 * sorted(c[p].values())[-2])
    if x[0] != 'Sb' and n[p, r] >= q:
        continue
    n[p, r] += 1
    o.append(x)
G = [l.rstrip('\n').split('\t') for l in open('data/calon-ganda.tsv')]
o += [x for x in G if int(x[0][1:]) % 2 == 0]  # hanya soal setelan, yang terkunci tidak ikut
open('data/guru-latih.tsv', 'w').write('\n'.join('\t'.join(x) for x in o) + '\n')
print(len(o), collections.Counter(x[0] if x[0][0] != 'G' else 'G' for x in o))
import json

json.dump({k: dict(v) for k, v in c.items() if k in ramai}, open('data/ramai.json', 'w'), ensure_ascii=False)
print([(k, dict(c[k])) for k in list(ramai)[:25]])
