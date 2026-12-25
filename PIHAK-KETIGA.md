# Karya pihak ketiga

| Karya | Dipakai untuk | Lisensi |
| --- | --- | --- |
| [Jitendex JP-ID](https://github.com/philiaspaceai/jitendex-jp-id) oleh Philia Space | Kamus, diunduh saat menyiapkan | CC BY-SA 4.0 |
| [Jitendex](https://jitendex.org) © Stephen Kraus | Struktur entri kamus | CC BY-SA 4.0 |
| [JMdict](https://www.edrdg.org/jmdict/j_jmdict.html) © Electronic Dictionary Research and Development Group | Data kata dan nomor entri di kunci | CC BY-SA 4.0 |
| [JPDB](https://jpdb.io) v2.2, disusun Kuuube | `bahan/jpdb.tsv.gz`, seberapa sering tiap kata dipakai | |
| [hoshidicts](https://github.com/Manhhao/hoshidicts) oleh Manhhao | Mesin cari kamus dan konjugasi. `mesin/cari.cpp` adalah salinan yang diubah | GPL-3.0 |
| [Tatoeba](https://tatoeba.org) beserta indeks kata dari proyek Tanaka Corpus/JMdict | `bahan/latih/tatoeba.tsv.gz`, `ujian/umum.jsonl.gz` | CC BY 2.0 FR |
| [UD Japanese-GSD](https://github.com/UniversalDependencies/UD_Japanese-GSD) dan versi LUW-nya | `bahan/latih/ud.tsv.gz`, `ujian/umum.jsonl.gz` | CC BY-SA 4.0 |
| [UD Japanese-PUD](https://github.com/UniversalDependencies/UD_Japanese-PUD) dan versi LUW-nya | `ujian/umum.jsonl.gz` | CC BY-SA 3.0 |
| [振り仮名注釈コーパス 青空文庫](https://github.com/ndl-lab/huriganacorpus-aozora) oleh National Diet Library Jepang | `bahan/latih/bacaan-aozora.tsv.gz`, `ujian/latihan-bacaan.jsonl` | Tanpa hak cipta |
| [振り仮名注釈コーパス 全国書誌](https://github.com/ndl-lab/huriganacorpus-ndlbib) oleh National Diet Library Jepang | `bahan/latih/bacaan-judul.tsv.gz`, `ujian/latihan-bacaan.jsonl` | CC BY 4.0 |
| [Wikipedia Annotated Corpus](https://github.com/ku-nlp/WikipediaAnnotatedCorpus) oleh Universitas Kyoto | `bahan/latih/bacaan-wiki.tsv.gz`, `ujian/latihan-bacaan.jsonl` | CC BY-SA 4.0 |
| [RealPersonaChat](https://github.com/nu-dialogue/real-persona-chat) oleh Universitas Nagoya | `bahan/latih/obrolan.tsv`, soal obrolan di `ujian/kalimat.jsonl` | CC BY-SA 4.0 |
| [OpenSubtitles](https://www.opensubtitles.org) lewat [OPUS](https://opus.nlpl.eu) | Bahan latih gaya percakapan. Teksnya tidak dimuat di sini, hanya sidiknya | |
| [OpenMantra](https://github.com/mantra-inc/open-mantra-dataset) oleh Mantra Inc. | Soal manga. Teksnya tidak dimuat di sini dan tidak dipakai melatih | CC BY-NC 4.0 |
| [KWDLC](https://github.com/ku-nlp/KWDLC) oleh Universitas Kyoto | Soal bacaan ganda. Teksnya tidak dimuat di sini dan tidak dipakai melatih | |
| [ModernBERT-Ja-130M](https://huggingface.co/sbintuitions/modernbert-ja-130m) oleh SB Intuitions | Model guru saat membuat bahan latih | MIT |

Yang diubah: kalimatnya dipilih, dipotong pendek di sekitar kata sasaran, dan diberi kunci. Sebagian kalimat Tatoeba ditulis ulang ke gaya lisan atau diganti nama orangnya, dan sebagian kata di takarir ditulis ulang dari kanji ke kana atau sebaliknya.
