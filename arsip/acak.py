# Bagi soal: terkunci, dev, latihan. Kalimat latihan yang mirip kalimat soal dibuang.
import json, random, collections, re

random.seed(20261225)
D = [json.loads(l) for l in open('data/tatoeba.jsonl')]
D = [d for d in D if len(d['t']) <= 120 and '\t' not in d['t']]


def big(t):
    t = re.sub(r'[^\u3040-\u30ff\u3400-\u9fff々ー0-9a-zA-Z０-９]', '', t)
    return {t[i : i + 2] for i in range(len(t) - 1)}


layak = [i for i, d in enumerate(D) if d['b'] == 0 and len(d['g']) >= 4 and all(g[2] for g in d['g'])]
random.shuffle(layak)
kunci = layak[:3000]
dev = layak[3000:5000]
soal = set(kunci) | set(dev)
idx = collections.defaultdict(list)
B = [big(d['t']) for d in D]
# kalimat UD test/dev juga ikut dijauhkan
ud = []
for f in ['GSD/ja_gsd-ud-dev', 'GSD/ja_gsd-ud-test', 'PUD/ja_pud-ud-test']:
    ud += [big(x) for x in re.findall(r'# text = (.*)', open(f'data/UD_Japanese-{f}.conllu').read())]
ny = []
for l in open('data/nyata.txt'):
    l = l.strip()
    if l and l[0] != '#':
        ny.append(big(re.sub(r'\[[^\]]*\]|[ +<>]', '', l)))
Q = [B[i] for i in soal] + ud + ny
for q, s in enumerate(Q):
    for b in s:
        idx[b].append(q)


def mirip(s):
    c = collections.Counter()
    for b in s:
        if len(idx.get(b, ())) < 1500:
            c.update(idx.get(b, ()))
    return max((n / max(1, len(s | Q[q])) for q, n in c.most_common(12)), default=0)


o = collections.Counter()
bagi = {}
for i, d in enumerate(D):
    if i in soal:
        continue
    m = mirip(B[i])
    k = 'latih' if m < 0.5 else 'buang'
    o[k] += 1
    bagi['T' + d['id']] = k
for i in kunci:
    bagi['T' + D[i]['id']] = 'kunci'
for i in dev:
    bagi['T' + D[i]['id']] = 'dev'
json.dump(bagi, open('data/bagi.json', 'w'))
print(len(D), o, len(kunci), len(dev))
