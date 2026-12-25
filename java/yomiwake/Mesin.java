package yomiwake;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** Mesin cari kamus (C++). Mengembalikan semua kata yang diawali di huruf pertama sebuah teks, termasuk bentuk konjugasinya. */
final class Mesin {
  private static long sesi;

  private Mesin() {}

  private static native long buka(byte[] folder);

  private static native byte[] cari(long sesi, byte[] teks, int maks, int pindai);

  /** Letak pustakanya dari -Dyomiwake.mesin. */
  static synchronized void siap(Path kamus) {
    if (sesi != 0) return;
    System.load(Path.of(System.getProperty("yomiwake.mesin")).toAbsolutePath().toString());
    sesi = buka(kamus.resolve("mesin/yomiwake").toString().getBytes(StandardCharsets.UTF_8));
    if (sesi == 0) throw new IllegalStateException("Kamus tidak bisa dibuka: " + kamus);
  }

  /** Satu temuan. {@code halaman} negatif berarti lewat tulisan alihan. */
  record Temuan(String cocok, String dasar, int olah, String rantai, String tulisan, String aturan, int[] halaman) {}

  static Temuan[] cari(String teks) {
    String[] baris = new String(cari(sesi, teks.getBytes(StandardCharsets.UTF_8), 2000, 20), StandardCharsets.UTF_8).split("\n");
    if (baris.length == 1 && baris[0].isEmpty()) return new Temuan[0];
    Temuan[] o = new Temuan[baris.length];
    for (int i = 0; i < baris.length; i++) {
      String[] f = baris[i].split("\t", -1);
      String[] g = f[7].isEmpty() ? new String[0] : f[7].split(",");
      int[] h = new int[g.length];
      for (int j = 0; j < h.length; j++) h[j] = Integer.parseInt(g[j]);
      o[i] = new Temuan(f[0], f[1], Integer.parseInt(f[2]), f[3], f[4], f[6], h);
    }
    return o;
  }
}
