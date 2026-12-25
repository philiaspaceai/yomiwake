import json, random, re, unicodedata

random.seed(20261225)
D = 'kerja/'
lama = {json.loads(l)['t'] for l in open(D + 'urai/data/nyata.jsonl')}
polos = lambda s: re.sub(r'[^\u3040-\u30ff\u3400-\u9fff々]', '', s)
lamap = {polos(x) for x in lama}
jp = lambda s: len(re.findall(r'[\u3040-\u30ff\u3400-\u9fff々]', s))


def rapi(s):
    return re.sub(r'\s+', '', s).replace('...', '…').replace('‥', '…').replace('･･･', '…')


d = json.load(open('unduh/mantra/r/annotation.json'))
M = {}
for b in d:
    x = []
    for p in b['pages']:
        for t in p.get('text', []):
            s = rapi(t['text_ja'])
            if 5 <= jp(s) <= 45 and polos(s) not in lamap and not any(polos(s) in q or q in polos(s) for q in lamap if len(q) > 5):
                x.append(s)
    M[b['book_title']] = list(dict.fromkeys(x))
print({k: len(v) for k, v in M.items()})
o = []
for j, n in (('tojime_no_siora', 80), ('tencho_isoro', 80), ('rasetugari', 80)):
    o += [('kunci', 'manga', s) for s in random.sample(M[j], n)]
for j, n in (('balloon_dream', 50), ('boureisougi', 50)):
    o += [('dev', 'manga', s) for s in random.sample(M[j], n)]
import glob

F = sorted(glob.glob('unduh/persona/r/real_persona_chat/dialogues/*.json'))
uji = F[-1500:]
C = []
for f in uji:
    u = [x['text'] for x in json.load(open(f))['utterances']]
    for s in u:
        for k in re.findall(r'[^。！？!?]+[。！？!?]*', s):
            k = k.strip()
            if 8 <= jp(k) <= 32 and '@' not in k and 'http' not in k:
                C.append(k)
C = random.sample(sorted(set(C)), 170)
o += [('kunci', 'chat', s) for s in C[:120]] + [('dev', 'chat', s) for s in C[120:]]
with open('data/soal-mentah.tsv', 'w') as f:
    for i, (b, j, s) in enumerate(o):
        f.write(f'{i}\t{b}\t{j}\t{s}\n')
print(len(o))
open('data/obrolan-latih.txt', 'w').write('\n'.join(F[:-1500]))
