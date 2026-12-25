# kunci-*.txt + soal-mentah.tsv -> soal2.jsonl. spasi = batas wajib, + = boleh, ~ = harus menyatu menurut aturan baru, <> = tidak dinilai, [kata/baca] = kata kamusnya
import json, re, pickle, collections

D = 'kerja/data/'
H = pickle.load(open(D + 'hal.pkl', 'rb'))
ada = collections.defaultdict(list)
for i, h in enumerate(H):
    if h:
        ada[(h[0], h[1])].append(i)
M = {int(a): (b, c, d) for a, b, c, d in (l.rstrip('\n').split('\t') for l in open('data/soal-mentah.tsv'))}
o = []
salah = 0
ada_id = set()
for f in ('data/kunci-a.txt', 'data/kunci-b.txt'):
    for l in open(f):
        i, k = l.rstrip('\n').split(' ', 1)
        i = int(i)
        bg, jn, t0 = M[i]
        ada_id.add(i)
        t = ''
        w = set()
        b = set()
        sm = set()
        n = []
        g = []
        for tok in k.split():
            a = len(t)
            q = 0
            while q < len(tok):
                c = tok[q]
                if c == '+':
                    b.add(len(t))
                elif c == '~':
                    sm.add(len(t))
                elif c == '<':
                    m = len(t)
                elif c == '>':
                    n.append([m, len(t)])
                elif c == '[':
                    z = tok.index(']', q)
                    x = tok[q + 1 : z].split('/')
                    g.append([a, len(t), x[0], x[1]])
                    q = z
                else:
                    t += c
                q += 1
            w.add(len(t))
        t1 = re.sub(r'\s', '', t0)
        if t != t1:
            print('TEKS BEDA', i, t, '|', t1)
            salah += 1
        for x in g:
            if (x[2], x[3]) not in ada:
                print('kata tidak ada', i, x[2], x[3], [(H[j][0], H[j][1]) for j in range(1, len(H)) if H[j] and H[j][1] == x[3]][:8])
                salah += 1
        o.append(
            {
                'id': f'M{i}' if jn == 'manga' else f'C{i}',
                'jenis': jn,
                'bagi': bg,
                't': t,
                'w': sorted(w),
                'b': sorted(b - w),
                's': sorted(sm),
                'n': n,
                'g': g,
            }
        )
print(len(o), 'soal, salah', salah, '| dilewati', [i for i in M if i not in ada_id])
print(collections.Counter((x['bagi'], x['jenis']) for x in o))
json.dump(o, open('data/soal2.json', 'w'), ensure_ascii=False)
