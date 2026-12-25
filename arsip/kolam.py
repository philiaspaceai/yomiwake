import json, re, random, glob

random.seed(21)
jp = re.compile(r'[\u3040-\u30ff\u3400-\u9fff々]')
U = 'kerja/'
polos = lambda s: re.sub(r'[^\u3040-\u30ff\u3400-\u9fff々]', '', s)
uji = (
    {polos(x['t']) for x in json.load(open('data/soal2.json'))}
    | {polos(json.loads(l)['t']) for l in open(U + 'data/nyata.jsonl')}
    | {polos(l.split('\t')[1]) for b in ('dev', 'kunci') for l in open(f'data/gd2-{b}.tsv')}
    | {polos(l.split('\t')[1]) for l in open(U + 'data/ganda.tsv')}
)
buang = re.compile('...')  # daftar kata kasar dan dewasa yang dihindari, tidak dimuat di sini
o = {}
F = open('data/obrolan-latih.txt').read().split('\n')
random.shuffle(F)
for f in F[:5000]:
    for x in json.load(open(f))['utterances']:
        for k in re.findall(r'[^。！？!?]+[。！？!?]*', x['text']):
            k = re.sub(r'\s', '', k)
            if 8 <= len(jp.findall(k)) <= 34 and polos(k) not in uji and not buang.search(k) and not re.search('[@#]|http', k):
                o.setdefault(k, 'chat')
A = list(o)
random.shuffle(A)
A = A[:24000]
lis = re.compile(
    'ー[^ァ-ヶー]|[ぁぃぅぇぉっッ][!！?？…。、」]|ねえ|ねぇ|だぜ|だぞ|かよ|じゃん|ちゃ|じゃっ|ちまっ|やが|てめ|とけ|って|んだ|んな|すげ|やべ|うる|さっさ|まじ|マジ|なきゃ|くれ|だろ|でしょ|かしら|わよ|のよ|もん|っけ'
)
B = {}
for f in ('subs-0', 'subs-1'):
    for l in open(U + f'teks/{f}.txt'):
        k = re.sub(r'[\s\-]', '', l.rstrip('\n'))
        k = re.sub(r'[（(][^（）()]*[)）]', '', k)
        if (
            7 <= len(jp.findall(k)) <= 30
            and lis.search(k)
            and not buang.search(k)
            and polos(k) not in uji
            and not re.search('[A-Za-z<>{}♪]', k)
        ):
            B.setdefault(k, 1)
B = list(B)
random.shuffle(B)
B = B[:36000]
with open('data/kolam.tsv', 'w') as f:
    for i, k in enumerate(A):
        f.write(f'PC{i}\t{k}\n')
    for i, k in enumerate(B):
        f.write(f'PS{i}\t{k}\n')
print(len(A), len(B))
print(random.sample(A, 5), random.sample(B, 8))
