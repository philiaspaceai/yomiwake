import collections, json, pickle, random

H = pickle.load(open('data/hal.pkl', 'rb'))
R = json.load(open('data/ramai.json'))
random.seed(4)


def pangkal(s):
    n = 0
    while n < len(s) and ('\u3400' <= s[n] <= '\u9fff' or s[n] == '々'):
        n += 1
    return s[:n] or s[:1]


c = collections.defaultdict(collections.Counter)
for f in ('data/semuC.tsv',):
    for l in open(f):
        x = l.rstrip('\n').split('\t')
        c[pangkal(x[1][int(x[2]) : int(x[3])])][H[int(x[4])][1]] += 1
K = [k for k, v in c.items() if len(v) > 1 and 1 - max(v.values()) / sum(v.values()) > 0.03 and k in R]
for l in open('data/benih.txt'):
    k = pangkal(l.split('/')[0])
    if k in R and k not in K:
        K.append(k)
print(len(K), ''.join(k + ' ' for k in K))
K.sort(key=len, reverse=True)
lama = {l.rstrip('\n') for l in open('teks/kolam.txt')}
satu = collections.defaultdict(list)
n = collections.Counter()
o = []
for k in K:
    satu[k[0]].append(k)
for f in ('teks/subs-0.txt', 'teks/subs-1.txt'):
    for l in open(f):
        l = l.rstrip('\n')
        m = False
        if l in lama:
            continue
        for i, ch in enumerate(l):
            for k in satu.get(ch, ()):
                if l.startswith(k, i):
                    if n[k] < 560:
                        n[k] += 1
                        m = True
                    break
        if m:
            o.append(l)
open('teks/kolam2.txt', 'w').write('\n'.join(o) + '\n')
print(len(o))
json.dump(K, open('data/rebutan2.json', 'w'), ensure_ascii=False)
