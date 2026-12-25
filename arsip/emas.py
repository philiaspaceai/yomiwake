# Kunci jawaban jadi satu tsv: kunci, bagian, teks, token. T: a,z,seq/seq,baca  U: a,z,B/I bunsetsu,B/I LUW,pos,bacaLema,lema
import json, re

bagi = json.load(open('data/bagi.json'))
o = open('data/emas.tsv', 'w')
for l in open('data/tatoeba.jsonl'):
    d = json.loads(l)
    k = 'T' + d['id']
    b = bagi.get(k)
    if b in (None, 'buang'):
        continue
    G = []
    for g in d['g']:
        if g[3] == 'になる' and not g[2]:
            G += [[g[0], g[0] + 1, [2028990], 'に', '', 0], [g[0] + 1, g[1], [1375610], '成る', '', 0]]  # に + なる
        else:
            G.append(g)
    d['g'] = G
    o.write(
        f"{k}\t{b}\t{d['t']}\t"
        + ' '.join(f"{g[0]},{g[1]},{'/'.join(map(str,g[2]))},{g[4] if not g[4].startswith('#') else ''}" for g in d['g'])
        + '\n'
    )
hira = lambda s: ''.join(chr(ord(c) - 96) if 'ァ' <= c <= 'ヶ' else c for c in s)
for f, b in [
    ('GSD/ja_gsd-ud-train', 'latih'),
    ('GSD/ja_gsd-ud-dev', 'dev'),
    ('GSD/ja_gsd-ud-test', 'kunci'),
    ('PUD/ja_pud-ud-test', 'kunci'),
]:
    for x in open(f'data/UD_Japanese-{f}.conllu').read().strip().split('\n\n'):
        i = re.search(r'# sent_id = (\S+)', x)[1]
        t = re.search(r'# text = (.*)', x)[1]
        if len(t) > 125 or '\t' in t:
            continue
        p = 0
        T = []
        for r in x.split('\n'):
            if r[:1] in '#' or not r[0].isdigit():
                continue
            c = r.split('\t')
            if '-' in c[0] or '.' in c[0]:
                continue
            m = dict(y.split('=', 1) for y in c[9].split('|') if '=' in y)
            u = m.get('UnidicInfo', '').split(',')
            a = t.index(c[1], p)
            p = a + len(c[1])
            bersih = lambda s: re.sub(r'[ ,/]', '_', s)
            T.append(
                f"{a},{p},{m.get('BunsetuBILabel','B')},{m.get('LUWBILabel','B')},{bersih(c[4])},{bersih(hira(u[0]) if u else '')},{bersih(u[1].split('-')[0] if len(u)>1 else '')}"
            )
        o.write(f"U{i}\t{b}\t{t}\t" + ' '.join(T) + '\n')
