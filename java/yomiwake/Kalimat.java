package yomiwake;

import java.util.ArrayList;
import java.util.List;

/**
 * Sebuah kalimat beserta kisinya, yaitu semua potongan yang mungkin. Simpul ke-i menutup huruf {@code a[i]..z[i]}.
 *
 * <p>{@code h[i]} adalah halaman kamusnya, atau angka negatif untuk potongan di luar kamus: -1 tanda baca, -2 kanji, -3
 * katakana, -4 hiragana, -6 angka, -7 huruf latin.
 */
final class Kalimat {
  /** Bit di {@link #o}. Empat bit terbawah berisi jumlah langkah penyeragaman tulisan. */
  static final int SAMA = 16, ALIHAN = 32, LONGGAR = 64;

  final String id, t;
  int m;
  byte[] a, z, o;
  int[] h;
  short[] r;

  /** Hanya saat melatih: simpul yang boleh ada di jalur kunci. */
  boolean[] emas;

  /** Hanya untuk contoh bacaan: simpul pembanding, yaitu semua bacaan lain di potongan yang sama. */
  boolean[] ruang;

  /** Hanya saat melatih: asal contoh. Lihat {@link Latih}. */
  char asal = '-';

  Kalimat(String id, String t) {
    this.id = id;
    this.t = t;
  }

  /** Kisi langsung dari mesin kamus. */
  static Kalimat dari(String teks) {
    Kalimat k = new Kalimat("", teks);
    List<int[]> n = new ArrayList<>();
    for (Kisi.Simpul x : Kisi.simpul(teks)) n.add(new int[] {x.a, x.a + x.n, x.h, x.bit(), Rantai.nomor(x.rantai)});
    k.isi(n);
    return k;
  }

  /** {@code kamus}: {a, z, halaman, bit, rantai}. Simpul di luar kamus ditambahkan di sini. */
  void isi(List<int[]> kamus) {
    luarKamus(kamus);
    m = kamus.size();
    a = new byte[m];
    z = new byte[m];
    o = new byte[m];
    h = new int[m];
    r = new short[m];
    emas = new boolean[m];
    for (int i = 0; i < m; i++) {
      int[] x = kamus.get(i);
      a[i] = (byte) x[0];
      z[i] = (byte) x[1];
      h[i] = x[2];
      o[i] = (byte) x[3];
      r[i] = (short) x[4];
    }
  }

  private void luarKamus(List<int[]> n) {
    int l = t.length();
    for (int i = 0; i < l; i++) {
      int j = Huruf.jenis(t.charAt(i));
      if (j == Huruf.ANGKA || j == Huruf.LATIN) {
        int z = i + 1;
        while (z < l && Huruf.jenis(t.charAt(z)) == j) z++;
        n.add(new int[] {i, z, j == Huruf.ANGKA ? -6 : -7, 0, 0});
        i = z - 1;
        continue;
      }
      if (j == Huruf.LAIN) {
        n.add(new int[] {i, i + 1, -1, 0, 0});
        continue;
      }
      boolean katakana = j == Huruf.KATAKANA || j == Huruf.PANJANG;
      int e = i;
      while (e < l) {
        int q = Huruf.jenis(t.charAt(e));
        if (katakana ? q == Huruf.KATAKANA || q == Huruf.PANJANG : j == Huruf.HIRAGANA ? q == Huruf.HIRAGANA || q == Huruf.PANJANG : q == j) e++;
        else break;
      }
      if (katakana) {
        n.add(new int[] {i, e, -3, 0, 0});
        if (e - i > 1) n.add(new int[] {i, i + 1, -3, 0, 0});
      } else {
        for (int x = i + 1; x <= Math.min(e, i + 4); x++) n.add(new int[] {i, x, j == Huruf.KANJI ? -2 : -4, 0, 0});
      }
    }
  }

  String potong(int i) {
    return t.substring(a[i], z[i]);
  }

  int rantai(int i) {
    return r[i] & 65535;
  }

  /** Adakah jalur utuh dari awal sampai akhir yang hanya memakai simpul emas? */
  boolean sambung() {
    int l = t.length();
    boolean[] sampai = new boolean[l + 1];
    sampai[0] = true;
    List<List<Integer>> mulai = new ArrayList<>();
    for (int i = 0; i < l; i++) mulai.add(new ArrayList<>());
    for (int i = 0; i < m; i++) if (emas[i]) mulai.get(a[i]).add(i);
    for (int p = 0; p < l; p++) if (sampai[p]) for (int i : mulai.get(p)) sampai[z[i]] = true;
    return sampai[l];
  }
}
