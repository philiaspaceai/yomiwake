# melar.py: kalimat Tatoeba berkunci (bagian latih) -> gaya lisan yang dipanjangin/disingkat. keluar bentuk 'u' (label per seq)
import random, re, pickle, collections

random.seed(33)
H = pickle.load(open('data/hal.pkl', 'rb'))
kls = collections.defaultdict(str)
for h in H:
    if h:
        for s in h[7]:
            kls[s] += h[6] + '|'
hir = lambda c: '\u3041' <= c <= '\u309f'
V = {}
for v, cs in zip('ーーーーー', ('', '', '', '', '')):
    pass
vok = {}
for i, row in enumerate(
    (
        'あかがさざただなはばぱまやらわ',
        'いきぎしじちぢにひびぴみり',
        'うくぐすずつづぬふぶぷむゆる',
        'えけげせぜてでねへべぺめれ',
        'おこごそぞとどのほぼぽもよろを',
    )
):
    for c in row:
        vok[c] = i
KC = 'ぁぃぅぇぉ'
o = []
J = collections.Counter()
for l in open('data/emas.tsv'):
    k, b, t, g = l.rstrip('\n').split('\t')
    if b != 'latih' or k[0] != 'T' or not g:
        continue
    G = []
    for x in g.split(' '):
        a, z, q, r = x.split(',')
        G.append([t[int(a) : int(z)], q, int(a), int(z), r])
    if any(G[i][3] > G[i + 1][2] for i in range(len(G) - 1)):
        continue
    # rakit ulang: potongan + sela
    P = []
    p = 0
    for s, q, a, z, r in G:
        if a > p:
            P.append([t[p:a], None])
        P.append([s, q, r])
        p = z
    if p < len(t):
        P.append([t[p:], None])
    akhir = max((i for i, x in enumerate(P) if x[1]), default=-1)
    if akhir < 0:
        continue
    ujung = P[akhir + 1 :]
    ops = []
    for i, (s, q, *_) in enumerate(P):
        if not q:
            continue
        kl = ''.join(kls[int(y)] for y in q.split('/'))
        fin = i == akhir and not any(re.search('[\u3040-\u30ff\u3400-\u9fff]', x[0]) for x in ujung)
        if fin and s in ('ね', 'よ', 'な', 'さ', 'わ', 'ぞ', 'ぜ', 'か', 'の', 'ねえ', 'なあ'):
            ops.append(('p', i))
        if s.endswith('い') and not s.endswith('ない') and 'adjektiva-i' in kl and len(s) >= 3 and hir(s[-2]):
            ops.append(('a', i))
        if (
            re.search('[おこそとのほもよろごぞどぼぽょ]う$', s)
            and len(s) >= 2
            and hir(s[0] if len(s) < 3 else s[-2])
            and s not in ('よう', 'そう', 'どう', 'こう', 'もう')
        ):
            ops.append(('o', i))
        if s == 'もう' or s in ('そう', 'どう'):
            ops.append(('m', i))
        if s.endswith('ない') and len(s) >= 3 and ('verba' in kl or s in ('じゃない',)):
            ops.append(('n', i))
        if s.endswith('る') and i + 1 < len(P) and P[i + 1][1] and P[i + 1][0] in ('の', 'な', 'のか', 'なよ', 'んじゃ') and 'verba' in kl:
            ops.append(('r', i))
        if fin and hir(s[-1]) and len(s) >= 2 and 'verba' in kl and s[-1] in 'るたてろけせえめべいよ' and random.random() < 0.1:
            ops.append(('v', i))
    c0 = P[0][0][0] if P[0][1] else ''
    gagap = (
        c0
        and ('\u3041' <= c0 <= '\u3093' or '\u30a1' <= c0 <= '\u30f3')
        and c0 not in 'ぁぃぅぇぉゃゅょっんァィゥェォャュョッンをヲ'
        and len(P[0][0]) > 1
        and random.random() < 0.16
    )
    if not ops and not gagap:
        continue
    random.shuffle(ops)
    pakai = set()
    for op, i in ops[: random.choice((1, 1, 2)) if not gagap else random.choice((0, 1))]:
        if i in pakai:
            continue
        s = P[i][0]
        e = s[-1]
        r = random.random()
        n = s
        if op == 'p':
            n = s + ('ー' if r < 0.45 else 'っ' if r < 0.6 else KC[vok[e]] if e in vok and r < 0.93 else 'ーー')
        elif op == 'a':
            if r < 0.35:
                n = s[:-1] + 'ーい'
            elif r < 0.6:
                n = s[:-1] + 'いー' if r < 0.45 else s[:-1] + 'ー'
            elif all(hir(c) for c in s) and len(s) >= 3 and s[1] in 'かきくけこがぎぐげごさしすせそたちつてとばぶぼわらなま':
                n = s[0] + 'っ' + s[1:]
            else:
                n = s + 'っ'
        elif op == 'o':
            n = s[:-1] + ('ー' if r < 0.7 else 'っ' if i == akhir else 'ー')
        elif op == 'm':
            n = s[:-1] + 'ー' if r < 0.5 else s + ('っ' if i + 1 < len(P) and not P[i + 1][1] else 'ー')
        elif op == 'n':
            n = s[:-2] + ('ねえ' if r < 0.45 else 'ねー' if r < 0.8 else 'ねぇ')
        elif op == 'r':
            n = s[:-1] + 'ん'
        elif op == 'v':
            n = s + ('っ' if r < 0.5 else 'ー' if r < 0.85 else 'ーっ')
        P[i][0] = n
        pakai.add(i)
        J[op] += 1
    if P[-1][1] is None and P[-1][0] in ('。', '.'):
        P[-1][0] = random.choice(['。', '。', '!', '!!', '…', '', '?' if P[akhir][0][0] in 'かの' else '!'])
    if gagap:
        P = [[c0, '?', ''], [random.choice(['、', '、', '…', 'っ、']), None]] + P
        J['gagap'] += 1
    s = ''
    L = []
    for x, q, *r in P:
        if q:
            L.append(f"{len(s)},{len(s)+len(x)},{q},{r[0]}")
        s += x
    if len(s) <= 60:
        o.append((s, ' '.join(L)))
random.shuffle(o)
o = o[:26000]
with open('data/sU.tsv', 'w') as f:
    for i, (s, L) in enumerate(o):
        f.write(f'BU{i}\t{s}\t{L}\t\t\tu\n')
print(len(o), dict(J))
print(*random.sample([x[0] for x in o], 14), sep='\n')
