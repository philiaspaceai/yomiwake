# WikipediaAnnotatedCorpus (bacaan diperiksa manusia) -> calon bentuk sama dengan aozora.pkl
import glob, pickle, collections, sys
import aozora as A

C = collections.defaultdict(list)
S = 0
for f in glob.glob('unduh/wac/r/knp/**/*.knp', recursive=True):
    T = []
    for l in open(f):
        if l[0] in '#*+' and l[1:2] in (' ', ''):
            continue
        if l.startswith('EOS'):
            t = ''.join(x[0] for x in T)
            p = 0
            S += 1
            for x in T:
                a = p
                p += len(x[0])
                n = 0
                while n < len(x[0]) and A.kj(x[0][n]):
                    n += 1
                if n == 0 or a and A.kj(t[a - 1]) or a + n < len(t) and A.kj(t[a + n]):
                    continue
                e = A.hira(x[0][n:])
                r = A.hira(x[1])
                if e and not r.endswith(e):
                    continue
                k = x[0][:n]
                r = A.pj(r[: len(r) - len(e)] if e else r)
                if k in A.ganda and r in A.ganda[k]:
                    u = max(0, a - 28)
                    v = min(len(t), a + n + 28)
                    C[(k, r)].append((t[u:v], a - u, a - u + n, k, r))
            T = []
            continue
        if l.strip():
            T.append(l.split(' '))
print(S, 'kalimat', sum(map(len, C.values())), 'calon')
pickle.dump(dict(C), open('data/wac.pkl', 'wb'))
