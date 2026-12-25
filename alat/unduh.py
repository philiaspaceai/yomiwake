"""Mengunduh bahan yang teksnya tidak boleh ditaruh di repo ini, langsung dari pemilik aslinya."""
import gzip, hashlib, io, json, pathlib, re, tarfile, time, urllib.request

TAKARIR = 'https://object.pouta.csc.fi/OPUS-OpenSubtitles/v2018/mono/ja.txt.gz'
MANGA = 'https://raw.githubusercontent.com/mantra-inc/open-mantra-dataset/59341ad922284a8be219b7784feb5a79779a1447/annotation.json'
KWDLC = 'https://github.com/ku-nlp/KWDLC/archive/c6ae49d29eca4e1134c6676d682adf5ed6a25f5a.tar.gz'


def sidik(s):
    return hashlib.sha1(s.encode('utf8')).hexdigest()[:12]


def isi(teks, rujukan):
    """Rujukan: sidik, atau sidik,a,z,ganti kalau satu katanya ditulis ulang (kanji jadi kana atau sebaliknya)."""
    s, *ubah = rujukan.split(',')
    if s in teks and ubah:
        a, z, ganti = ubah
        return teks[s][:int(a)] + ganti + teks[s][int(z):]
    return teks.get(s)


def ambil(url, kerja):
    simpan = pathlib.Path(kerja) / 'unduh' / hashlib.sha1(url.encode()).hexdigest()[:12]
    if not simpan.exists():
        simpan.parent.mkdir(parents=True, exist_ok=True)
        print('mengunduh', url, flush=True)
        for coba in range(4):
            try:
                isi = urllib.request.urlopen(url, timeout=300).read()
                break
            except OSError:
                if coba == 3:
                    raise
                time.sleep(2 * (coba + 1))
        simpan.write_bytes(isi)
    return simpan.read_bytes()


def takarir(kerja):
    """sidik -> kalimat, untuk baris apa adanya dan baris yang spasi serta keterangan dalam kurungnya dibuang."""
    o = {}
    for l in io.TextIOWrapper(gzip.GzipFile(fileobj=io.BytesIO(ambil(TAKARIR, kerja))), encoding='utf8'):
        s = re.sub(r'\s+', '　', l.strip().lstrip('-ー─').strip())
        polos = re.sub(r'[（(][^（）()]*[)）]', '', re.sub(r'[\s\-]', '', s))
        o[sidik(s)] = s
        o.setdefault(sidik(polos), polos)
    return o


def manga(kerja):
    o = {}
    for buku in json.loads(ambil(MANGA, kerja)):
        for halaman in buku['pages']:
            for t in halaman.get('text', []):
                s = re.sub(r'\s+', '', t['text_ja']).replace('...', '…').replace('‥', '…').replace('･･･', '…')
                o[sidik(s)] = s
    return o


def kwdlc(kerja):
    o = {}
    with tarfile.open(fileobj=io.BytesIO(ambil(KWDLC, kerja))) as tar:
        for m in tar:
            if not m.name.endswith('.knp'):
                continue
            s = ''
            for l in tar.extractfile(m).read().decode('utf8').splitlines():
                if l[:1] in '#*+' and l[1:2] in (' ', ''):
                    continue
                if l.startswith('EOS'):
                    o[sidik(s)] = s
                    s = ''
                else:
                    s += l.split(' ', 1)[0]
    return o
