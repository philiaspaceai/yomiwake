package yomiwake;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import yomiwake.Mesin.Temuan;

/** Mencari semua kata kamus yang mungkin di tiap letak huruf, termasuk bentuk lisan yang tidak dikenali mesin kamusnya. */
final class Kisi {
  static final class Simpul {
    int a, n, h, olah;
    boolean alihan, sama, longgar;

    /** Berakhir di tengah suku kata (きょ|う). Hanya dipakai kalau bunyi panjang di belakangnya ikut diambil. */
    boolean terpotong;

    String rantai;

    int bit() {
      return olah | (sama ? Kalimat.SAMA : 0) | (alihan ? Kalimat.ALIHAN : 0) | (longgar ? Kalimat.LONGGAR : 0);
    }

    private static Simpul dari(int a, int n, int halaman, Temuan t) {
      Simpul x = new Simpul();
      x.a = a;
      x.n = n;
      x.h = Math.abs(halaman);
      x.alihan = halaman < 0;
      x.olah = t.olah();
      x.rantai = t.rantai();
      x.sama = t.dasar().equals(t.tulisan());
      return x;
    }

    private Simpul salin(int n) {
      Simpul x = new Simpul();
      x.a = a;
      x.n = n;
      x.h = h;
      x.alihan = alihan;
      x.olah = olah;
      x.rantai = rantai;
      x.sama = sama;
      return x;
    }
  }

  private static final String KECIL = "ぁぃぅぇぉゃゅょゎァィゥェォッャュョヮー", VOKAL_KECIL = "ぁぃぅぇぉァィゥェォ", VOKAL = "あいうえおアイウエオ";

  /** Bentuk tata bahasa yang tidak dikenali mesin konjugasi: tulisan, kata, baca, rantai. */
  private static final String[][] TAMBAHAN = {
    {"でした", "です", "です", "-た"},
    {"し", "する", "する", "continuative"},
    {"ではありません", "ではない", "ではない", "negative|-ます"},
    {"じゃありません", "じゃない", "じゃない", "negative|-ます"},
    {"ではありませんでした", "ではない", "ではない", "-た|negative|-ます"},
    {"じゃありませんでした", "じゃない", "じゃない", "-た|negative|-ます"},
  };

  /** Yang menempel ke pangkal ingkar: 行か + なければならない. */
  private static final String[] INGKAR = {"なけれ", "なくて", "なくちゃ", "なきゃ", "ずに", "ざる", "ねば"};

  private Kisi() {}

  /** Huruf kecil di z menyambung suku kata sebelumnya, kecuali kalau hanya pemanjang di ujung (すごぉ、 助けてっ). */
  private static boolean sambung(String t, int z) {
    if (z >= t.length() || KECIL.indexOf(t.charAt(z)) < 0) return false;
    if ("ゃゅょゎャュョヮ".indexOf(t.charAt(z)) >= 0) return true;
    int q = z;
    while (q < t.length() && "ぁぃぅぇぉァィゥェォッー".indexOf(t.charAt(q)) >= 0) q++;
    return q < t.length() && Huruf.bisaKata(t.charAt(q)) || Huruf.katakana(t.charAt(z - 1)) && t.charAt(z) != 'ッ';
  }

  /** Panjang ekor pemanjang di z (思う|ーー, ね|ぇ, もう|っ). っ hanya dihitung kalau tidak menggandakan huruf di belakangnya. */
  static int ekor(String t, int z) {
    int e = z, l = t.length();
    while (e < l) {
      char c = t.charAt(e);
      if (c == 'ー') {
        e++;
      } else if ((c == '〜' || c == '～') && e > 0 && (Huruf.hiragana(t.charAt(e - 1)) || t.charAt(e - 1) == 'ー')
          && (e + 1 >= l || !Huruf.bisaKata(t.charAt(e + 1)) && Huruf.jenis(t.charAt(e + 1)) == Huruf.LAIN)) {
        e++;
      } else if (VOKAL_KECIL.indexOf(c) >= 0 && e > 0) {
        e++;
      } else if ((c == 'っ' || c == 'ッ') && (e + 1 >= l || !Huruf.bisaKata(t.charAt(e + 1)) || "っッー".indexOf(t.charAt(e + 1)) >= 0)) {
        e++;
      } else {
        break;
      }
    }
    return garisPutus(t, z, e) ? 0 : e - z;
  }

  /** ーー di ujung tanpa tanda seru adalah garis putus (まさかーー), bukan bunyi panjang. */
  static boolean garisPutus(String t, int z, int e) {
    return e - z >= 2 && t.charAt(z) == 'ー' && t.charAt(e - 1) == 'ー' && (e >= t.length() || "！!？?".indexOf(t.charAt(e)) < 0);
  }

  private static long kunci(int n, int h) {
    return (long) n << 32 | h;
  }

  /** Tulisan yang bunyinya dipanjangin: すごーい, かっわいい, へぇ, おねーさん, ありがとー. */
  private static void bunyiPanjang(String t, int i, Map<Long, Simpul> m) {
    int l = Math.min(t.length(), i + 18);
    // 0: buang pemanjangnya. 1: ganti dengan vokal penuh. 2: buang っ penekan di depan huruf yang biasa digandakan.
    for (int cara = 0; cara < 3; cara++) {
      StringBuilder s = new StringBuilder();
      int[] ke = new int[40];
      int beda = 0;
      ke[0] = i;
      for (int p = i; p < l; p++) {
        char c = t.charAt(p);
        if (!Huruf.bisaKata(c) && c != '〜' && c != '～') break;
        char q = s.length() > 0 ? s.charAt(s.length() - 1) : 0;
        boolean panjang = c == 'ー' && q != 0 && (Huruf.hiragana(q) || q >= '\u3400');
        int v = VOKAL_KECIL.indexOf(c);
        boolean kecil = v >= 0 && v < 5 && q != 0 && Huruf.vokal(q) == v && Huruf.hiragana(q);
        boolean tekan = c == 'っ' && q != 0 && p + 1 < l && "かきくけこさしすせそたちつてとぱぴぷぺぽ".indexOf(t.charAt(p + 1)) < 0;
        if (cara == 0 && (panjang || kecil || tekan) || cara == 1 && (tekan || panjang && Huruf.vokal(q) < 0)
            || cara == 2 && c == 'っ' && q != 0 && p + 1 < l && "つかきくさすせ".indexOf(t.charAt(p + 1)) >= 0) {
          beda++;
          ke[s.length()] = p + 1;
          continue;
        }
        if (cara == 1 && (panjang || kecil)) {
          int w = Huruf.vokal(q);
          s.append(kecil ? VOKAL.charAt(v) : w == 3 ? (beda % 2 == 0 ? 'え' : 'い') : w == 4 ? 'う' : VOKAL.charAt(w));
          beda++;
        } else {
          s.append(c);
        }
        ke[s.length()] = p + 1;
      }
      if (beda == 0 || s.length() < 1) continue;
      String u = s.toString();
      for (Temuan f : Mesin.cari(u)) {
        int n = f.cocok().length();
        if (n > u.length() || f.olah() > 1) continue;
        int z = ke[n];
        if (z - i <= n && cara != 1 || sambung(t, z) && ekor(t, z) == 0) continue;
        boolean berubah = false;
        for (int x = 0; x < n; x++)
          if (ke[x + 1] - ke[x] > 1 || cara == 1 && u.charAt(x) != t.charAt(Math.min(t.length() - 1, ke[x + 1] - 1))) berubah = true;
        if (!berubah || n < 2 && f.cocok().charAt(0) < '\u3400') continue;
        for (int h : f.halaman()) {
          Simpul x = Simpul.dari(i, z - i, h, f);
          x.longgar = true;
          m.putIfAbsent(kunci(x.n, x.h), x);
        }
      }
    }
  }

  /** Singkatan lisan: すんの = するの, 行こっ = 行こう, やばっ = やばい, 見たげる = 見てあげる. */
  private static void singkatan(String t, int i, Map<Long, Simpul> m) {
    int l = Math.min(t.length(), i + 18);
    for (int p = i + 1; p < l; p++) {
      char c = t.charAt(p), q = t.charAt(p - 1), d = p + 1 < t.length() ? t.charAt(p + 1) : 0;
      if (!Huruf.bisaKata(q)) break;
      List<String> ganti = new ArrayList<>();
      boolean berhentiDiSini = true;
      if (c == 'ん' && (d == 'の' || d == 'な' || d == 'じ')) ganti.add("る");
      if (c == 'っ' && (d == 0 || !Huruf.bisaKata(d))) {
        if (Huruf.vokal(q) == 4) ganti.add("う");
        ganti.add("い");
      }
      if ((c == 'た' || c == 'だ') && d == 'げ') {
        ganti.add(c == 'た' ? "てあ" : "であ");
        berhentiDiSini = false;
      }
      for (String x : ganti) {
        String u = t.substring(i, p) + x + t.substring(p + 1, l);
        int letak = p - i + x.length();
        for (Temuan f : Mesin.cari(u)) {
          int n = f.cocok().length();
          if (berhentiDiSini ? n != letak : n <= letak) continue;
          if (x.equals("る") && !f.rantai().isEmpty() && !f.rantai().startsWith("-いる")) continue;
          int z = i + n - (x.length() - 1);
          if (sambung(t, z)) continue;
          for (int h : f.halaman()) {
            Simpul y = Simpul.dari(i, z - i, h, f);
            y.longgar = true;
            m.putIfAbsent(kunci(y.n, y.h), y);
          }
        }
      }
    }
  }

  /** Pangkal kata kerja yang diikuti bentuk ingkar: 行か + なければならない, 寝 + ないといけない. */
  private static void pangkalIngkar(String t, int i, Temuan[] temuan, Map<Long, Simpul> m) {
    int l = t.length();
    for (Temuan f : temuan) {
      int p = f.dasar().length();
      if (p < 1 || f.rantai().isEmpty() || i + p >= l || f.cocok().length() <= p) continue;
      int u = "うくぐすつぬぶむる".indexOf(f.dasar().charAt(p - 1));
      if (u < 0 || t.charAt(i + p - 1) != "わかがさたなばまら".charAt(u) || !t.startsWith(f.dasar().substring(0, p - 1), i)) continue;
      if (Arrays.stream(INGKAR).noneMatch(q -> t.startsWith(q, i + p))) continue;
      pangkal(i, p, f, m);
    }
    for (Temuan f : temuan) {
      int p = f.dasar().length() - 1;
      if (p < 1 || f.rantai().isEmpty() || i + p >= l || f.cocok().length() <= p || f.dasar().charAt(p) != 'る') continue;
      if (!f.aturan().contains("v1") || !t.startsWith(f.dasar().substring(0, p), i)) continue;
      boolean harus = t.startsWith("ないと", i + p) && i + p + 3 < l && "いだなダ".indexOf(t.charAt(i + p + 3)) >= 0;
      if (harus || Arrays.stream(INGKAR).anyMatch(q -> t.startsWith(q, i + p))) pangkal(i, p, f, m);
    }
  }

  private static void pangkal(int i, int p, Temuan f, Map<Long, Simpul> m) {
    for (int h : f.halaman()) {
      Simpul x = Simpul.dari(i, p, h, f);
      x.sama = false;
      x.rantai = "mizenkei";
      m.putIfAbsent(kunci(p, x.h), x);
    }
  }

  static List<Simpul> simpul(String t) {
    List<Simpul> o = new ArrayList<>();
    int l = t.length();
    for (int i = 0; i < l; i++) {
      char c = t.charAt(i);
      if (!Huruf.bisaKata(c) || KECIL.indexOf(c) >= 0) continue;
      int z = i;
      while (z < l && z - i < 20 && Huruf.bisaKata(t.charAt(z))) z++;
      Temuan[] temuan = Mesin.cari(t.substring(i, z));
      Map<Long, Simpul> m = new HashMap<>();
      for (Temuan f : temuan) {
        int n = f.cocok().length();
        boolean terpotong = sambung(t, i + n);
        if (terpotong && ekor(t, i + n) == 0) continue;
        if (f.cocok().endsWith("ざる") && n > 2 && (t.startsWith("を得", i + n) || t.startsWith("をえ", i + n))) continue;
        for (int h : f.halaman()) {
          Simpul x = Simpul.dari(i, n, h, f), y = m.get(kunci(n, x.h));
          x.terpotong = terpotong;
          if (y == null || x.olah < y.olah || x.olah == y.olah && y.alihan && !x.alihan) m.put(kunci(n, x.h), x);
        }
      }
      pangkalIngkar(t, i, temuan, m);
      bunyiPanjang(t, i, m);
      singkatan(t, i, m);
      // Ekor pemanjang ikut ke kata di depannya: 思うー, もうっ, ねぇ.
      for (Simpul y : new ArrayList<>(m.values())) {
        int akhir = i + y.n, e = ekor(t, akhir);
        if (e == 0 || akhir >= l) continue;
        Simpul x = y.salin(y.n + e);
        x.longgar = true;
        m.putIfAbsent(kunci(x.n, x.h), x);
      }
      for (String[] q : TAMBAHAN) {
        Integer h = Kamus.nomor.get(q[1] + "\t" + q[2]);
        if (h == null || !t.startsWith(q[0], i)) continue;
        Simpul x = new Simpul();
        x.a = i;
        x.n = q[0].length();
        x.h = h;
        x.rantai = q[3];
        x.sama = true;
        m.put(kunci(x.n, x.h), x);
      }
      // Paling banyak 24 halaman untuk tiap panjang potongan.
      Map<Integer, List<Simpul>> perPanjang = new TreeMap<>();
      for (Simpul x : m.values()) if (!x.terpotong) perPanjang.computeIfAbsent(x.n, k -> new ArrayList<>()).add(x);
      for (List<Simpul> x : perPanjang.values()) {
        x.sort(Comparator.comparingInt((Simpul y) -> y.olah).thenComparingInt(y -> Kamus.peringkat[y.h]).thenComparing(y -> Kamus.kata[y.h]).thenComparing(y -> Kamus.baca[y.h]));
        o.addAll(x.size() > 24 ? x.subList(0, 24) : x);
      }
    }
    return o;
  }
}
