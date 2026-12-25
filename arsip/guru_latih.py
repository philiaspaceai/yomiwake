# belajar memilih bacaan dari makna yang dibaca guru; uji di Tdev, Udev, dan soal ganda setelan
import sys, json, pickle, collections, numpy as np, torch

torch.manual_seed(1)
torch.set_num_threads(4)
H = pickle.load(open('data/hal.pkl', 'rb'))
hira = lambda s: ''.join(chr(ord(c) - 96) if 'ァ' <= c <= 'ヶ' else c for c in s)
R = json.load(open('data/ramai.json'))


def pangkal(s):
    n = 0
    while n < len(s) and ('\u3400' <= s[n] <= '\u9fff' or s[n] == '々'):
        n += 1
    return s[:n] or s[:1]


def baca(f):
    return [l.rstrip('\n').split('\t') for l in open(f)]


L = baca('data/guru-latih.tsv')
X = np.load('data/guru-latih.npy').astype(np.float32)
mu = X.mean(0)
sd = X.std(0) + 1e-3
hal = {}
for x in L:
    for h in x[5].split(','):
        hal.setdefault(int(h), len(hal))
CM = 12


def susun(L, X):
    C = np.full((len(L), CM), -1)
    Y = np.zeros((len(L), CM), bool)
    for i, x in enumerate(L):
        c = [int(h) for h in x[5].split(',')]
        g = set(map(int, x[4].split(','))) if x[4] != '-' else set()
        c = [h for h in c if h in g] + [h for h in c if h not in g]
        for j, h in enumerate(c[:CM]):
            C[i, j] = hal.get(h, -1)
            Y[i, j] = h in g
    return torch.tensor((X - mu) / sd), torch.tensor(C), torch.tensor(Y)


lat = [i for i, x in enumerate(L) if x[0] in ('T', 'U', 'S', 'Sj', 'Sa', 'SA', 'Sb')]
A, C, Y = susun([L[i] for i in lat], X[lat])
W = torch.zeros(len(hal) + 1, A.shape[1], requires_grad=True)
b = torch.zeros(len(hal) + 1, requires_grad=True)


def skor(A, C):
    s = torch.einsum('nd,ncd->nc', A, W[C]) / A.shape[1] ** 0.5 + b[C]
    return s.masked_fill(C < 0, -1e9)


import os

if __name__ != '__main__' and os.path.exists('data/guru.pt'):
    q = torch.load('data/guru.pt', weights_only=False)
    W = q['W']
    b = q['b']
else:
    wd = float(sys.argv[1]) if len(sys.argv) > 1 else 3e-2
    op = torch.optim.AdamW([W, b], lr=2e-2, weight_decay=wd)
    n = len(lat)
    for e in range(12):
        p = torch.randperm(n)
        for g in op.param_groups:
            g['lr'] = 2e-2 * (1 - e / 12)
        for k in range(0, n, 256):
            i = p[k : k + 256]
            s = skor(A[i], C[i])
            l = (torch.logsumexp(s, 1) - torch.logsumexp(s.masked_fill(~Y[i], -1e9), 1)).mean()
            op.zero_grad()
            l.backward()
            op.step()
    torch.save({'W': W.detach(), 'b': b.detach(), 'hal': hal, 'mu': mu, 'sd': sd}, 'data/guru.pt')


# seberapa umum tiap bacaan (contoh latih tadi dibuat seimbang, jadi dikembalikan)
def umum(x, h):
    c = R.get(pangkal(x[1][int(x[2]) : int(x[3])]), {})
    r = hira(H[h][1])
    q = min(90, 20 + 3 * sorted(c.values())[-2]) if len(c) > 1 else 90
    v = c.get(r, 0)
    return np.log((v + 0.5) / (min(v, q) + 0.5))


def tebak(L, X, pr):
    A, C, _ = susun(L, X)
    s = skor(A, C).detach().numpy()
    o = []
    for i, x in enumerate(L):
        c = [int(h) for h in x[5].split(',')]
        g = set(x[4].split(','))
        c = [h for h in c if str(h) in g] + [h for h in c if str(h) not in g]
        c = c[:CM]
        t = s[i, : len(c)] + pr * np.array([umum(x, h) for h in c])
        j = int(np.argmax(t))
        p = np.exp(t - t.max())
        o.append((c[j], p[j] / p.sum()))
    return o


if __name__ == '__main__':
    GN = {json.loads(l)['id']: json.loads(l) for l in open('data/ganda.jsonl')}
    for pr in (0, 0.3, 0.6, 1):
        s = f'umum {pr}: '
        for j in ('Tdev', 'Udev'):
            I = [i for i, x in enumerate(L) if x[0] == j]
            o = tebak([L[i] for i in I], X[I], pr)
            s += f"{j} {sum(str(h) in L[i][4].split(',') for i,(h,_) in zip(I,o))}/{len(I)}  "
        I = [i for i, x in enumerate(L) if x[0][0] == 'G']
        o = tebak([L[i] for i in I], X[I], pr)
        b_ = 0
        n_ = 0
        sl = []
        for i, (h, p) in zip(I, o):
            g = GN[L[i][0]]
            k = g.get('k') or g.get('kata')
            if not (int(L[i][2]) <= g['a'] < int(L[i][3])):
                continue
            n_ += 1
            ok = hira(H[h][1]) == hira(g['b'])
            b_ += ok
            if not ok:
                sl.append((g['b'], H[h][1], round(float(p), 2), L[i][1]))
        print(s + f'G {b_}/{n_}')
    for x in sl:
        print(x)
