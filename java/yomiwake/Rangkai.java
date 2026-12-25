package yomiwake;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Aturan potong, dijalankan sesudah model memilih jalurnya: kata kerja utuh bersama akhirannya (行かなければならない, 噛まないで),
 * お/ご menempel ke kata di belakangnya, dan sisa bunyi panjang ikut kata di depannya.
 */
final class Rangkai {
  /** Satu potongan jadi. {@code halaman} berisi kata utamanya lebih dulu, lalu kata lain yang ikut dirangkai. */
  static final class Potong {
    int a, z;
    final List<Integer> halaman = new ArrayList<>();

    /** Jejak konjugasi, atau "harus" untuk rangkaian 〜なければならない. */
    String rantai;

    int panjangRantai;

    Potong(int a, int z, int h, String rantai) {
      this.a = a;
      this.z = z;
      if (h > 0) halaman.add(h);
      this.rantai = rantai;
      panjangRantai = rantai.isEmpty() ? 0 : rantai.split("\\|").length;
    }

    boolean golongan(String huruf) {
      if (halaman.isEmpty()) return false;
      String g = Kamus.huruf(halaman.get(0));
      for (int i = 0; i < huruf.length(); i++) if (g.indexOf(huruf.charAt(i)) >= 0) return true;
      return false;
    }

    private void tambah(Potong q, String rantaiBaru) {
      z = q.z;
      for (int h : q.halaman) if (!halaman.contains(h)) halaman.add(h);
      rantai = rantaiBaru;
    }
  }

  private static final Set<String> HARUS = Set.of("ならない", "なりません", "ならぬ", "ならん", "いけない", "いけません", "いかん", "だめ", "ダメ", "駄目");
  private static final String[] INGKAR = {"なければ", "なくて", "なくちゃ", "なきゃ", "なけりゃ", "なくた", "ねば", "ずに", "ざる"};
  private static final String[] SYARAT = {"なければ", "なくては", "なくちゃ", "なきゃ", "ねば", "なけりゃ"};
  private static final String[] SOPAN = {"ましょ", "ます", "ませ", "まし"};
  private static final String[] KASAR = {"おっ", "おる", "おり", "やが"};
  private static final String PEMANJANG = "ーっッぁぃぅぇぉァィゥェォ〜～";

  private final String t;
  private final List<Potong> jadi = new ArrayList<>();

  private Rangkai(String t) {
    this.t = t;
  }

  static List<Potong> mentah(Kalimat k, List<Integer> jalur) {
    List<Potong> o = new ArrayList<>();
    for (int i : jalur) o.add(new Potong(k.a[i], k.z[i], k.h[i], k.h[i] > 0 ? Rantai.teks[k.rantai(i)] : ""));
    return o;
  }

  static List<Potong> susun(Kalimat k, List<Integer> jalur) {
    Rangkai r = new Rangkai(k.t);
    List<Potong> l = mentah(k, jalur);
    for (int i = 0; i < l.size(); i++) {
      Potong p = l.get(i), depan = r.jadi.isEmpty() ? null : r.jadi.get(r.jadi.size() - 1);
      if (depan == null || depan.z != p.a) {
        r.jadi.add(p);
        continue;
      }
      if (!depan.halaman.isEmpty()) {
        if (r.sisaBunyiPanjang(depan, p)) {
          depan.z = p.z;
          continue;
        }
        int lewat = r.sambung(depan, p, i + 1 < l.size() && l.get(i + 1).a == p.z ? l.get(i + 1) : null);
        if (lewat > 0) {
          i += lewat - 1;
          continue;
        }
      }
      if (!r.awalanHormat(depan, p)) r.jadi.add(p);
    }
    return r.jadi;
  }

  private static boolean diawali(String s, String[] daftar) {
    return Arrays.stream(daftar).anyMatch(s::startsWith);
  }

  private static boolean diakhiri(String s, String[] daftar) {
    return Arrays.stream(daftar).anyMatch(s::endsWith);
  }

  private String teks(Potong p) {
    return p == null ? "" : t.substring(p.a, p.z);
  }

  private boolean jepangDi(int i) {
    return i < t.length() && Huruf.jepang(t.charAt(i));
  }

  private boolean sisaBunyiPanjang(Potong depan, Potong p) {
    String s = teks(p);
    if (!p.halaman.isEmpty() || !s.chars().allMatch(c -> PEMANJANG.indexOf(c) >= 0) || Kisi.garisPutus(t, p.a, p.z)) return false;
    char q = t.charAt(p.a - 1);
    return Huruf.jepang(q) && (s.charAt(0) != 'ー' || s.length() == 1 || Huruf.jenis(q) != Huruf.KANJI);
  }

  /** Menyambung p (dan kadang b di belakangnya) ke d. Mengembalikan banyaknya potongan yang terpakai. */
  private int sambung(Potong d, Potong p, Potong b) {
    String s = teks(p), ds = teks(d), bs = teks(b);
    boolean pangkal = d.rantai.equals("mizenkei"), sambungan = d.rantai.equals("continuative"), kerja = d.golongan("Vvs");
    // 行か + なければ(ならない)
    if ((pangkal || sambungan && kerja) && diawali(s, INGKAR)) {
      d.tambah(p, "harus");
      return 1;
    }
    // 探さなければ + ならない
    if (diakhiri(ds, SYARAT) && (d.panjangRantai > 0 || d.rantai.equals("harus")) && HARUS.contains(s)) {
      d.tambah(p, "harus");
      return 1;
    }
    // 行かなくて + は + いけない
    if (ds.endsWith("なくて") && d.rantai.contains("negative") && s.equals("は") && HARUS.contains(bs)) {
      d.tambah(p, "harus");
      d.tambah(b, "harus");
      return 2;
    }
    boolean ingkar = d.rantai.contains("negative") && (ds.endsWith("ない") || ds.endsWith("ねえ") || ds.endsWith("ねー") || ds.endsWith("ん"));
    if (ingkar && d.golongan("VvsUX")) {
      // 噛まない + で
      if (s.equals("で") && !bs.startsWith("ある") && !bs.startsWith("あり") && !bs.equals("も")) {
        d.tambah(p, "-ないで");
        return 1;
      }
      // しない + と + いけない
      if (s.equals("と") && HARUS.contains(bs)) {
        d.tambah(p, "harus");
        d.tambah(b, "harus");
        return 2;
      }
      // 帰らない + と di ujung kalimat, atau hanya diikuti な, ね, よ
      if (s.equals("と") && (!jepangDi(p.z) || "なねよ".indexOf(t.charAt(p.z)) >= 0 && !jepangDi(p.z + 1))) {
        d.tambah(p, "harus");
        return 1;
      }
    }
    // 行き + ましょうか
    if (sambungan && kerja && diawali(s, SOPAN)) {
      d.tambah(p, "-ます");
      return 1;
    }
    // し + ないといけない
    if ((pangkal || sambungan) && kerja && s.startsWith("ない") && s.length() > 2) {
      d.tambah(p, "harus");
      return 1;
    }
    // 幸せ + そう
    if (s.equals("そう") && d.golongan("n") && d.panjangRantai == 0 && (!jepangDi(p.z) || "だなにでじ".indexOf(t.charAt(p.z)) >= 0)) {
      d.tambah(p, "-そう");
      return 1;
    }
    // なり + おった
    if (diawali(s, KASAR) && d.rantai.startsWith("continuative") && p.golongan("VXU")) {
      d.tambah(p, "-おる");
      return 1;
    }
    return 0;
  }

  /** お, ご + kata benda atau pangkal kata kerja: ご用意, お待ち. */
  private boolean awalanHormat(Potong d, Potong p) {
    if (!Set.of("お", "ご", "御").contains(teks(d)) || p.halaman.isEmpty() || p.golongan("P")) return false;
    boolean benda = p.panjangRantai == 0 && p.golongan("NsnK?OS"), pangkal = p.rantai.equals("continuative") && p.golongan("V");
    if (!benda && !pangkal) return false;
    Potong x = new Potong(d.a, p.z, p.halaman.get(0), p.rantai);
    x.halaman.addAll(d.halaman);
    jadi.set(jadi.size() - 1, x);
    return true;
  }
}
