import json, random, collections

random.seed(7)
O = json.load(open('data/ganda2-calon.json'))
kj = lambda c: '\u3400' <= c <= '\u9fff' or c == '々'
BUANG = {'私', '我', '貴女', '方々', '給う', '着', '歳'}
dk = str.maketrans('がぎぐげござじずぜぞだぢづでどばびぶべぼぱぴぷぺぽ', 'かきくけこさしすせそたちつてとはひふへほはひふへほ')
B = collections.defaultdict(set)
for d, t, a, p, k, b in O:
    B[k].add(b)
X = []
for d, t, a, p, k, b in O:
    if (
        k in BUANG
        or a
        and kj(t[a - 1])
        or p < len(t)
        and kj(t[p])
        or any(q != b and q[0] == b[0].translate(dk) and q[1:] == b[1:] and b[0] != q[0] for q in B[k])
    ):
        continue
    if a and ('0' <= t[a - 1] <= '9' or '０' <= t[a - 1] <= '９' or t[a - 1] in 'ァ-ンー' or '\u30a1' <= t[a - 1] <= '\u30ff'):
        continue
    X.append((d, t, a, p, k, b))
random.shuffle(X)
kb = collections.Counter()
kk = collections.Counter()
kd = collections.Counter()
S = []
for x in X:
    if kb[x[4:]] >= 9 or kk[x[4]] >= 14 or kd[x[0]] >= 2:
        continue
    kb[x[4:]] += 1
    kk[x[4]] += 1
    kd[x[0]] += 1
    S.append(x)
dok = sorted({x[0] for x in S})
random.shuffle(dok)
dv = set(dok[: len(dok) // 4])
o = [
    {'id': f'K{i}', 't': x[1], 'a': x[2], 'z': x[3], 'k': x[4], 'b': x[5], 'bagi': 'dev' if x[0] in dv else 'kunci'}
    for i, x in enumerate(S)
]
for b in ('dev', 'kunci'):
    L = [x for x in o if x['bagi'] == b]
    json.dump(L, open(f'data/ganda2-{b}.json', 'w'), ensure_ascii=False)
    print(b, len(L), len({x['k'] for x in L}), 'kata')
print(random.sample([(x['t'][:30], x['k'], x['b']) for x in o if x['bagi'] == 'dev'], 10))
