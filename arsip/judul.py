import zipfile, re, pickle, collections, random, io
from multiprocessing import Pool
import aozora as A

Z = 'unduh/ndlbib/shosi.zip'


def kerja(n):
    o = {}
    z = zipfile.ZipFile(Z)
    t = ''
    K = []

    def tutup():
        s = t.rstrip('.:;,= ')
        if K and 8 <= len(s) <= 70 and re.search('[\u3041-\u309f]', s):
            for a, q, r in K:
                o.setdefault((s[max(0, a - 5) : q + 5], r), (s[max(0, a - 28) : q + 28], a - max(0, a - 28), q - max(0, a - 28), s[a:q], r))

    for l in io.TextIOWrapper(z.open(n), encoding='utf8', errors='replace'):
        c = l.rstrip('\n').split('\t')
        if l.startswith('行番号'):
            tutup()
            t = ''
            K = []
            continue
        if len(c) < 3 or c[2].startswith('[入力') or c[2] == '分かち書き':
            continue
        if c[2] == '漢字' and c[0] in A.ganda:
            r = A.pj(c[1])
            if r in A.ganda[c[0]]:
                K.append((len(t), len(t) + len(c[0]), r))
        t += c[0]
    tutup()
    C = collections.defaultdict(list)
    for x in o.values():
        C[(x[3], x[4])].append(x)
    return {k: random.Random(5).sample(v, min(len(v), 40)) for k, v in C.items()}


if __name__ == '__main__':
    F = [n for n in zipfile.ZipFile(Z).namelist() if n.endswith('.txt')]
    random.seed(4)
    random.shuffle(F)
    C = collections.defaultdict(list)
    with Pool(4) as p:
        for d in p.imap_unordered(kerja, F[:64]):
            for k, v in d.items():
                C[k] += v
    K = collections.defaultdict(dict)
    for (k, r), v in C.items():
        K[k][r] = len(v)
    print(sum(map(len, C.values())), 'calon', len(C))
    print(
        ' '.join(
            f"{k}:{','.join(f'{b}{n}' for b,n in sorted(v.items(),key=lambda x:-x[1]))}"
            for k, v in sorted(K.items(), key=lambda x: -sum(x[1].values()))[:60]
        )
    )
    pickle.dump(dict(C), open('data/judul.pkl', 'wb'))
