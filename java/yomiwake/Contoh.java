package yomiwake;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mengubah satu baris bahan latih menjadi {@link Kalimat} yang simpul emasnya sudah ditandai. Bentuk barisnya dijelaskan di
 * bahan/README.md.
 *
 * <p>Kunci jarang menentukan satu jalur saja. Simpul yang tidak dibahas kuncinya dibiarkan boleh, supaya model menjumlahkan
 * semua jalur yang tidak bertentangan dengan kunci itu.
 */
final class Contoh {
  /** Ejaan yang lebih langka dari ini tidak dipakai untuk menilai bacaan. */
  private static final int LANGKA = 60_000;

  private static final Set<String> PARTIKEL = Set.of("から", "まで", "より", "だけ", "ほど", "など", "って", "です", "ない", "のに", "ので", "でも", "には", "とは", "ても",
      "では", "ます", "する", "した", "して");

  private final Kalimat k;
  private final int l;

  /** Huruf yang tidak dibahas kunci. */
  private final boolean[] bebas;

  /** Simpul yang harus utuh; pecahannya tidak boleh ikut jadi kunci. */
  private final List<Integer> utuh = new ArrayList<>();

  private Contoh(Kalimat k) {
    this.k = k;
    l = k.t.length();
    bebas = new boolean[l];
    Arrays.fill(bebas, true);
  }

  /** Menandai simpul emas. False kalau kuncinya tidak bisa dipenuhi kisinya, atau contohnya tidak berguna. */
  static boolean tandai(Kalimat k, String kunci) {
    Contoh c = new Contoh(k);
    boolean jadi = switch (k.asal) {
      case 'T', 'u' -> c.tatoeba(kunci);
      case 'U' -> c.ud(kunci);
      case 'z' -> c.bacaan(kunci);
      case 'l', 'K' -> c.label(kunci);
      default -> c.sasaran(kunci);
    };
    return jadi && k.sambung();
  }

  private boolean di(int j, int a, int z) {
    return k.a[j] == a && k.z[j] == z;
  }

  private boolean bit(int j, int b) {
    return (k.o[j] & b) != 0;
  }

  private boolean konjugasi(int j) {
    return Rantai.panjang[k.rantai(j)] > 0;
  }

  private String baca(int j) {
    return Huruf.hira(Kamus.baca[k.h[j]]);
  }

  private static int halaman(String kata, String baca) {
    Integer h = Kamus.nomor.get(kata + "\t" + baca);
    return h == null ? 0 : h;
  }

  /** Kata yang sama: halaman itu juga, atau ejaan lain dari entri yang sama dengan bacaan yang sama. */
  private boolean kataSama(int j, int h) {
    return k.h[j] == h || k.h[j] > 0 && Kamus.punya(k.h[j], Kamus.seq[h]) && baca(j).equals(Huruf.hira(Kamus.baca[h]));
  }

  // ---- k, A, j, a, p, b: satu kata sasaran, sisanya bebas

  private boolean sasaran(String kunci) {
    String[] f = kunci.split(",");
    int a = Integer.parseInt(f[0]), z = Integer.parseInt(f[1]), h = halaman(f[2], f[3]);
    if (h == 0) return false;
    boolean ada = false, benih = k.asal == 'b';
    if (benih) {
      // Sudah menjadi bagian dari kata lain yang lebih panjang di kamus.
      for (int j = 0; j < k.m; j++) {
        if (k.h[j] <= 0 || !bit(j, Kalimat.SAMA) || k.a[j] > a || k.z[j] < z || k.z[j] - k.a[j] <= z - a) continue;
        if (Kamus.kata[k.h[j]].equals(Kamus.kata[h]) || Kamus.peringkat[k.h[j]] >= 100_000) continue;
        if (Huruf.adaKanji(k.t.substring(k.a[j], a) + k.t.substring(z, k.z[j]))) return false;
      }
    }
    for (int j = 0; j < k.m; j++) {
      if (k.z[j] <= a || k.a[j] >= z) {
        k.emas[j] = true;
      } else if (k.h[j] > 0 && k.a[j] == a && (benih ? k.z[j] >= z && k.h[j] == h : k.z[j] == z && kataSama(j, h))) {
        k.emas[j] = ada = true;
      }
    }
    return ada;
  }

  // ---- l, K: kalimat yang diperiksa per potongan

  private boolean label(String kunci) {
    boolean[] kena = new boolean[l];
    for (String s : kunci.split(";")) {
      if (s.isEmpty()) continue;
      String[] f = s.split(",");
      int a = Integer.parseInt(f[0]), z = Integer.parseInt(f[1]);
      Arrays.fill(kena, a, z, true);
      int h = f.length > 3 ? halaman(f[2], f[3]) : 0;
      if (f.length > 3 && h == 0) return false;
      boolean kamus = false, ada = false;
      for (int j = 0; j < k.m; j++) kamus |= di(j, a, z) && k.h[j] > 0;
      for (int j = 0; j < k.m; j++) {
        if (!di(j, a, z)) continue;
        boolean cocok = h > 0 ? kataSama(j, h) : f[2].equals("?") ? k.h[j] < 0 : kamus ? k.h[j] > 0 : k.h[j] != -1;
        if (cocok) k.emas[j] = ada = true;
      }
      if (!ada) return false;
    }
    for (int j = 0; j < k.m; j++) {
      boolean b = true;
      for (int c = k.a[j]; c < k.z[j]; c++) b &= !kena[c];
      if (b) k.emas[j] = true;
    }
    return true;
  }

  // ---- z: furigana yang ditulis orang

  /** Bunyi panjang disamakan: とうきょう dan とーきょー. */
  static String bunyi(String s) {
    s = Huruf.hira(s);
    StringBuilder o = new StringBuilder();
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i), q = i > 0 ? s.charAt(i - 1) : ' ';
      boolean o1 = "おこそとのほもよろごぞどぼぽ".indexOf(q) >= 0, u = "をょうくすつぬふむゆるぐずづぶぷゅ".indexOf(q) >= 0;
      o.append(c == 'う' && (o1 || u) || c == 'お' && o1 ? 'ー' : c);
    }
    return o.toString();
  }

  /** Tulisannya diawali kanji itu dan kanjinya dibaca begitu: 開く/ひらく untuk 開 = ひら. */
  private static boolean pangkal(int h, String kanji, String bacaan) {
    if (!Kamus.kata[h].startsWith(kanji)) return false;
    String ekor = Kamus.kata[h].substring(kanji.length()), b = Huruf.hira(Kamus.baca[h]);
    if (Huruf.adaKanji(ekor)) return false;
    ekor = Huruf.hira(ekor);
    return b.endsWith(ekor) && bunyi(b.substring(0, b.length() - ekor.length())).equals(bacaan);
  }

  private boolean bacaan(String kunci) {
    String[] f = kunci.split(",");
    int a = Integer.parseInt(f[0]), z = Integer.parseInt(f[1]), ujung = -1;
    String kanji = k.t.substring(a, z);
    for (int j = 0; j < k.m; j++)
      if (k.h[j] > 0 && k.a[j] == a && k.z[j] >= z && k.z[j] > ujung && Kamus.peringkat[k.h[j]] < LANGKA && pangkal(k.h[j], kanji, f[2])) ujung = k.z[j];
    if (ujung < 0) return false;
    boolean pesaing = false;
    for (int j = 0; j < k.m; j++) {
      int h = k.h[j];
      if (h <= 0) continue;
      if (di(j, a, ujung) && Kamus.peringkat[h] < LANGKA && Kamus.kata[h].startsWith(kanji) && !pangkal(h, kanji, f[2])) pesaing = true;
      // Kanjinya bagian dari kata yang lebih besar, jadi furigananya bukan untuk kata ini.
      boolean lebihBesar = k.a[j] < a && k.z[j] >= z || k.a[j] == a && k.z[j] > ujung;
      if (lebihBesar && bit(j, Kalimat.SAMA) && !bit(j, Kalimat.ALIHAN | Kalimat.LONGGAR) && Kamus.peringkat[h] < 100_000) return false;
    }
    if (!pesaing) return false;
    k.ruang = new boolean[k.m];
    for (int j = 0; j < k.m; j++) {
      boolean luar = k.z[j] <= a || k.a[j] >= ujung, kata = di(j, a, ujung) && k.h[j] > 0;
      k.ruang[j] = luar || kata;
      k.emas[j] = luar || kata && pangkal(k.h[j], kanji, f[2]);
    }
    return true;
  }

  // ---- T, u: indeks JMdict dari Tatoeba

  private record Token(int a, int z, String[] f) {
    static Token[] urai(String kunci) {
      return Arrays.stream(kunci.split(" ")).map(s -> s.split(",", -1)).map(f -> new Token(Integer.parseInt(f[0]), Integer.parseInt(f[1]), f)).toArray(Token[]::new);
    }

    /** Hanya untuk Tatoeba. Nama dan kata tak dikenal ditulis "?". */
    boolean asing() {
      return f[2].equals("?");
    }

    int[] seq() {
      return f[2].isEmpty() || asing() ? new int[0] : Arrays.stream(f[2].split("/")).mapToInt(Integer::parseInt).toArray();
    }
  }

  private boolean tatoeba(String kunci) {
    if (kunci.isEmpty()) return true;
    Token[] t = Token.urai(kunci);
    for (Token x : t) Arrays.fill(bebas, x.a, x.z, false);
    for (int i = 0; i < t.length; i++) {
      int a = t[i].a, z = t[i].z;
      if (t[i].asing()) {
        for (int j = 0; j < k.m; j++) {
          if (!di(j, a, z)) continue;
          boolean sama = bit(j, Kalimat.SAMA) && !bit(j, Kalimat.ALIHAN | Kalimat.LONGGAR);
          if (k.h[j] < 0 || sama && Kamus.kata[k.h[j]].equals(k.potong(j))) k.emas[j] = true;
        }
        continue;
      }
      int[] q = t[i].seq();
      String bacaan = t[i].f[3];
      boolean ada = false, bacaanAda = false, tulisanSama = false;
      for (int j = 0; j < k.m; j++) {
        if (!di(j, a, z) || k.h[j] <= 0) continue;
        tulisanSama |= bit(j, Kalimat.SAMA);
        if (!Kamus.punya(k.h[j], q)) continue;
        ada = true;
        bacaanAda |= Kamus.baca[k.h[j]].equals(bacaan);
      }
      if (ada) {
        for (int j = 0; j < k.m; j++)
          if (di(j, a, z) && k.h[j] > 0 && Kamus.punya(k.h[j], q) && (!bacaanAda || Kamus.baca[k.h[j]].equals(bacaan))) k.emas[j] = true;
      } else {
        lebihPendek(a, z, q, tulisanSama);
      }
      // Konjugasi yang di indeksnya dipisah (行って + きた) boleh jadi satu potong.
      for (int g = i + 1; q.length > 0 && g < Math.min(t.length, i + 4) && t[g].a == t[g - 1].z; g++) {
        for (int j = 0; j < k.m; j++) {
          if (!di(j, a, t[g].z) || k.h[j] <= 0 || !konjugasi(j) || !Kamus.punya(k.h[j], q)) continue;
          k.emas[j] = true;
          utuh.add(j);
        }
      }
    }
    majemuk(t);
    bebaskan();
    return true;
  }

  /** Kata kuncinya tidak ada persis di rentang itu: cari yang lebih pendek, lalu yang tulisannya sama, lalu menyerah. */
  private void lebihPendek(int a, int z, int[] q, boolean tulisanSama) {
    int ujung = 0;
    for (int j = 0; j < k.m; j++)
      if (k.a[j] == a && k.z[j] < z && k.z[j] > ujung && k.h[j] > 0 && Kamus.punya(k.h[j], q)) ujung = k.z[j];
    for (int j = 0; j < k.m; j++) {
      if (k.a[j] != a || k.h[j] <= 0) continue;
      if (ujung > 0 && k.z[j] == ujung && Kamus.punya(k.h[j], q)) k.emas[j] = true;
      if (tulisanSama && k.z[j] == z && (ujung > 0 ? Kamus.baca[k.h[j]].length() >= z - a : bit(j, Kalimat.SAMA))) k.emas[j] = true;
    }
    if (ujung > 0) Arrays.fill(bebas, ujung, z, true);
    else if (!tulisanSama) Arrays.fill(bebas, a, z, true);
  }

  // ---- U: Universal Dependencies, kolomnya {a, z, awal bunsetsu, awal kata panjang, kelas kata, bacaan lema, lema}

  private static boolean kelasCocok(int halaman, String kelas) {
    String g = Kamus.huruf(halaman);
    if (kelas.startsWith("助詞")) return ada(g, "PCXJYE?");
    if (kelas.startsWith("助動詞")) return ada(g, "PCXYVinS?E");
    if (kelas.startsWith("動詞")) return ada(g, "VvUsX");
    if (kelas.startsWith("形容詞")) return ada(g, "iYX");
    if (kelas.startsWith("名詞") || kelas.startsWith("代名詞")) return !g.chars().allMatch(c -> "PCXJ".indexOf(c) >= 0);
    return true;
  }

  private static boolean ada(String golongan, String huruf) {
    return golongan.chars().anyMatch(c -> huruf.indexOf(c) >= 0);
  }

  private String bacaanMuka(Token x) {
    String s = k.t.substring(x.a, x.z);
    return Huruf.naskah(s) == Huruf.HIRAGANA ? s : x.f[5];
  }

  private boolean ud(String kunci) {
    if (kunci.isEmpty()) return true;
    Token[] t = Token.urai(kunci);
    int n = t.length;
    int[] mulai = new int[l + 1], akhir = new int[l + 1];
    Arrays.fill(mulai, -1);
    Arrays.fill(akhir, -1);
    for (int i = 0; i < n; i++) {
      mulai[t[i].a] = i;
      akhir[t[i].z] = i;
      Arrays.fill(bebas, t[i].a, t[i].z, false);
    }
    boolean[] ada = new boolean[n];
    for (int j = 0; j < k.m; j++) {
      int a = mulai[k.a[j]], z = akhir[k.z[j]];
      if (a < 0 || z < 0 || k.h[j] <= 0) continue;
      if (a == z) {
        String[] f = t[a].f;
        boolean kata = baca(j).equals(f[5]) || !f[6].isEmpty() && Kamus.kata[k.h[j]].equals(f[6]);
        if (kata && kelasCocok(k.h[j], f[4])) k.emas[j] = ada[a] = true;
        continue;
      }
      int r = gabungan(j, t, a, z);
      if (r > 0) k.emas[j] = true;
      if (r == 2) utuh.add(j);
    }
    for (int i = 0; i < n; i++) if (!ada[i]) tanpaJawaban(t[i]);
    // Nama dan istilah panjang yang sebagian tidak ada di kamus boleh jadi satu potong di luar kamus.
    for (int i = 0; i < n; i++) {
      if (!t[i].f[3].equals("B") || !t[i].f[4].startsWith("名詞")) continue;
      int e = i;
      boolean lengkap = ada[i];
      while (e + 1 < n && t[e + 1].f[3].equals("I")) lengkap &= ada[++e];
      if (e == i || lengkap) continue;
      for (int j = 0; j < k.m; j++) if (di(j, t[i].a, t[e].z) && k.h[j] < 0) k.emas[j] = true;
    }
    majemuk(t);
    bebaskan();
    return true;
  }

  /** Simpul yang menutup beberapa token. 0 tidak cocok, 1 boleh, 2 harus utuh (kata berkonjugasi). */
  private int gabungan(int j, Token[] t, int a, int z) {
    boolean sebunsetsu = true, akhiran = true;
    for (int x = a + 1; x <= z; x++) {
      String p = t[x].f[4];
      sebunsetsu &= !t[x].f[2].equals("B");
      akhiran &= p.startsWith("助動詞") || p.startsWith("助詞-接続助詞") || p.contains("非自立可能") || p.startsWith("助詞-副助詞");
    }
    if (!sebunsetsu) return 0;
    String b = baca(j);
    boolean lentur = konjugasi(j);
    if (lentur && akhiran && (b.equals(t[a].f[5]) || Kamus.kata[k.h[j]].equals(t[a].f[6]))) return 2;
    StringBuilder s = new StringBuilder();
    for (int x = a; x < z; x++) s.append(Huruf.hira(bacaanMuka(t[x])));
    if (b.equals(s + t[z].f[5]) || bit(j, Kalimat.SAMA) && !lentur) return 1;
    if (!lentur) return 0;
    // Lemanya sendiri gabungan beberapa token: 読み + 始め + た = 読み始める.
    StringBuilder lema = new StringBuilder(), depan = new StringBuilder();
    for (int x = a; x < z; x++) {
      lema.append(t[x].f[5]);
      if (lema.length() > 1 && b.startsWith(lema.toString()) && b.equals(depan + t[x].f[5])) return 2;
      depan.append(Huruf.hira(bacaanMuka(t[x])));
    }
    return 0;
  }

  /** Kata yang jawabannya tidak ada di kamus: halaman mana pun yang tulisan atau bunyinya sama, atau simpul luar kamus. */
  private void tanpaJawaban(Token x) {
    boolean nama = x.f[4].contains("固有名詞"), ada = false;
    String muka = Huruf.hira(k.t.substring(x.a, x.z));
    for (int cara = 0; cara < 2 && !nama && !ada; cara++) {
      for (int j = 0; j < k.m; j++) {
        if (!di(j, x.a, x.z) || k.h[j] <= 0) continue;
        if (cara == 0 ? bit(j, Kalimat.SAMA) : baca(j).equals(muka) || baca(j).equals(x.f[5])) k.emas[j] = ada = true;
      }
    }
    for (int j = 0; j < k.m; j++) {
      if (!di(j, x.a, x.z)) continue;
      if (k.h[j] < 0 && !ada || nama && k.h[j] > 0 && bit(j, Kalimat.SAMA)) k.emas[j] = true;
    }
  }

  // ---- dipakai T, u, dan U

  /** Kata majemuk yang ada di kamus tetapi dipisah di kuncinya (前処理, 読みやすい) dijadikan satu. */
  private void majemuk(Token[] t) {
    boolean ud = k.asal == 'U';
    int[] mulai = new int[l + 1], akhir = new int[l + 1];
    Arrays.fill(mulai, -1);
    Arrays.fill(akhir, -1);
    for (int i = 0; i < t.length; i++) {
      mulai[t[i].a] = i;
      akhir[t[i].z] = i;
    }
    for (int j = 0; j < k.m; j++) {
      if (k.h[j] <= 0 || bit(j, Kalimat.ALIHAN) || k.z[j] - k.a[j] < 2 || Kamus.peringkat[k.h[j]] > 150_000) continue;
      if ((ud || !konjugasi(j)) && (!bit(j, Kalimat.SAMA) || (k.o[j] & 15) != 0)) continue;
      String g = Kamus.huruf(k.h[j]);
      boolean kerja = !ud && ada(g, "Vi");
      int a = mulai[k.a[j]], z = akhir[k.z[j]];
      if (a < 0 || z <= a || !g.contains("N") && !kerja) continue;
      boolean boleh = true;
      for (int x = a; x < z; x++) boleh &= t[x].z == t[x + 1].a;
      for (int x = a; x <= z && boleh; x++) {
        String s = k.t.substring(t[x].a, x < z ? t[x + 1].a : k.z[j]);
        if ((Huruf.naskah(s) & (Huruf.KANJI | Huruf.KATAKANA)) != 0 || x == a && (s.equals("お") || s.equals("ご"))) continue;
        boolean ujungKerja = x == z && kerja && s.length() >= 2 && t[x].seq().length > 0 && !PARTIKEL.contains(s) && Kamus.baca[k.h[j]].length() >= 4;
        boleh = ujungKerja && berujung(Huruf.hira(Kamus.baca[k.h[j]]), t[x].seq());
      }
      if (!boleh) continue;
      k.emas[j] = true;
      utuh.add(j);
    }
  }

  private static Map<Integer, Set<String>> bacaanSeq;

  private static synchronized Map<Integer, Set<String>> bacaanSeq() {
    if (bacaanSeq == null) {
      bacaanSeq = new HashMap<>();
      for (int h = 1; h < Kamus.jumlah; h++) for (int q : Kamus.seq[h]) bacaanSeq.computeIfAbsent(q, x -> new HashSet<>()).add(Huruf.hira(Kamus.baca[h]));
    }
    return bacaanSeq;
  }

  /** Ujung kata majemuknya memang kata terakhir itu: 読みやすい berujung やすい. */
  private static boolean berujung(String b, int[] seq) {
    for (int q : seq) for (String r : bacaanSeq().getOrDefault(q, Set.of())) if (b.length() > r.length() && b.endsWith(r)) return true;
    return false;
  }

  /** Pecahan dari simpul yang harus utuh dilarang, dan semua simpul di luar bahasan kunci diizinkan. */
  private void bebaskan() {
    for (int u : utuh) {
      for (int j = 0; j < k.m; j++) if (k.a[j] >= k.a[u] && k.z[j] <= k.z[u] && k.z[j] - k.a[j] < k.z[u] - k.a[u]) k.emas[j] = false;
    }
    for (int j = 0; j < k.m; j++) {
      if (k.emas[j]) continue;
      boolean s = true;
      for (int c = k.a[j]; c < k.z[j]; c++) s &= bebas[c];
      boolean tandaBaca = k.h[j] == -1 || k.h[j] == -6 || k.h[j] == -7;
      if (tandaBaca || s && (k.h[j] >= 0 || k.asal != 'U')) k.emas[j] = true;
    }
  }
}
