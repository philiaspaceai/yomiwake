import gzip, random, re, json, collections

random.seed(3)
W = '辛い 辛く 角 市場 人気 上手 方 行った 行って 開いた 開く 止めて 止める 十分 一日 今日 何 中 後 上 金 空 風 間 家 額 床 表 側 縁 通った 入った 入る 生 一時 最中 下手 汚れ 臭い 描く 他 訳 主 頭 種 実 日 君 時 人 分 数 名 米 あった いる かえる きた ついた とる かけて いった すんで よった'.split()
tol = set(l.rstrip('\n').split('\t')[1] for l in open('data/semua.tsv'))
P = collections.defaultdict(list)
n = 0
lihat = set()
for l in gzip.open('teks/subs.txt.gz', 'rt'):
    l = re.sub(r'\s+', '　', l.strip())
    if not 7 <= len(l) <= 38 or l in lihat or l in tol or re.search('[a-zA-Z♪<>{}]', l):
        continue
    lihat.add(l)
    for w in W:
        if w in l:
            i = l.index(w)
            k = lambda c: '\u4e00' <= c <= '\u9fff'
            if (
                all(k(c) for c in w)
                and (i > 0 and k(l[i - 1]) or i + len(w) < len(l) and k(l[i + len(w)]))
                and w not in ('方', '中', '後', '上', '間', '時', '人', '分', '日')
            ):
                continue
            n += 1
            q = P[w]
            if len(q) < 3000:
                q.append(l)
            elif random.random() < 3000 / (n % 100000 + 3001):
                q[random.randrange(3000)] = l
print({w: len(P[w]) for w in W})
o = open('data/ganda-calon.txt', 'w')
for w in W:
    random.shuffle(P[w])
    m = (
        9
        if w
        in ('辛い', '角', '市場', '人気', '方', '行った', '行って', '開いた', '止めて', '十分', '金', '空', '表', '生', '入る', '通った')
        else 6 if len(w) > 1 or w in '中後上間家床日時人分' else 5
    )
    for l in P[w][:m]:
        o.write(f"{w}\t{l}\n")
json.dump({w: P[w][20:] for w in W}, open('data/ganda-kolam.json', 'w'), ensure_ascii=False)
