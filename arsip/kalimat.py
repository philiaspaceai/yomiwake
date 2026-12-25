# kumpulkan semua kalimat: tatoeba + UD, tulis tsv (kunci, teks)
import json, glob, re

o = open('data/semua.tsv', 'w')
n = 0
for l in open('data/tatoeba.jsonl'):
    d = json.loads(l)
    if len(d['t']) <= 120 and '\t' not in d['t']:
        o.write(f"T{d['id']}\t{d['t']}\n")
        n += 1
for f in ['GSD/ja_gsd-ud-train', 'GSD/ja_gsd-ud-dev', 'GSD/ja_gsd-ud-test', 'PUD/ja_pud-ud-test']:
    for b in open(f'data/UD_Japanese-{f}.conllu').read().strip().split('\n\n'):
        i = re.search(r'# sent_id = (\S+)', b)[1]
        t = re.search(r'# text = (.*)', b)[1]
        if len(t) <= 125 and '\t' not in t:
            o.write(f"U{i}\t{t}\n")
            n += 1
print(n)
