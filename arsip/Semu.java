import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.stream.*;

/**
 * Semu <model> <teks.txt> <keluaran.tsv>: contoh bacaan ganda dari kalimat yang tulisannya tidak
 * ambigu. Keluaran: id, teks, a, z, halaman, jenis.
 */
class Semu {
  static float[] kana = new float[Bahan.NH], kj = new float[Bahan.NH];

  static boolean adaKanji(String s) {
    return (Bahan.naskah(s) & 4) != 0;
  }

  static String hira(String s) {
    return Latih.hira(s);
  }

  /** Pasangan pangkal: 辛い/つらい -> 辛, つら. */
  static String[] pangkal(int h) {
    String k = Bahan.kata[h], b = hira(Bahan.baca[h]);
    int n = 0;
    while (n < k.length()
        && n < b.length()
        && hira(k).charAt(k.length() - 1 - n) == b.charAt(b.length() - 1 - n)) n++;
    if (n == k.length() || n == b.length()) return null;
    return new String[] {k.substring(0, k.length() - n), b.substring(0, b.length() - n)};
  }

  public static void main(String[] a) throws Exception {
    long t0 = System.currentTimeMillis();
    Lihat.siap();
    Model M = Latih.buka(a[0]);
    // seberapa sering tiap kata ditulis dengan kana, dari kunci Tatoeba
    for (String l : Files.readAllLines(Paths.get(Bahan.D + "emas.tsv"))) {}
    Map<String, int[]> hs = new HashMap<>();
    for (String l : Files.readAllLines(Paths.get(Bahan.D + "tulisan.tsv"))) {
      String[] f = l.split("\t");
      hs.put(f[0] + "\t" + f[1], new int[] {Integer.parseInt(f[2]), Integer.parseInt(f[3])});
    }
    Map<String, List<Integer>> perKata = new HashMap<>(), perBaca = new HashMap<>();
    for (int h = 1; h < Bahan.NH; h++)
      if (Bahan.kata[h] != null) {
        int[] c = hs.get(Bahan.kata[h] + "\t" + Bahan.baca[h]);
        float k = c == null ? 0 : c[0], j = c == null ? 0 : c[1];
        kana[h] = (k + .15f) / (k + j + 1.5f);
        kj[h] = 1 - kana[h];
        if (Bahan.rank[h] < 60000) {
          perKata.computeIfAbsent(Bahan.kata[h], x -> new ArrayList<>()).add(h);
          perBaca.computeIfAbsent(hira(Bahan.baca[h]), x -> new ArrayList<>()).add(h);
        }
      }
    List<String> T = Files.readAllLines(Paths.get(a[1]));
    String[] o = new String[T.size()];
    AtomicInteger q = new AtomicInteger();
    Thread[] W = new Thread[4];
    LongAdder[] c = {new LongAdder(), new LongAdder(), new LongAdder()};
    for (int w = 0; w < 4; w++) {
      W[w] =
          new Thread(
              () -> {
                Kerja g = new Kerja(M);
                int i;
                while ((i = q.getAndIncrement()) < T.size())
                  try {
                    String t = T.get(i);
                    if (t.length() > 60) continue;
                    Random R = new Random(i * 31L + 7);
                    Kalimat k = Lihat.buat(t);
                    List<Integer> J = g.baca(k);
                    float[] p = new float[k.m];
                    if (g.hitung(false, 1, p, new HashMap<>()) <= Kerja.NN) continue;
                    List<String> P = new ArrayList<>();
                    for (int j : J) {
                      int h = k.h[j];
                      if (h <= 0 || p[j] < .9) continue;
                      String s = t.substring(k.a[j], k.z[j]);
                      boolean ks = adaKanji(s);
                      if (!adaKanji(Bahan.kata[h])) {
                        if (!M.amb[h]
                            || p[j] < .97
                            || s.length() < 2
                            || Bahan.golNama.get(Bahan.gol[h]).matches(".*[PCXJ].*")
                            || R.nextFloat() > .05) continue;
                        P.add(t + "\t" + k.a[j] + "\t" + k.z[j] + "\t" + h + "\ta");
                        continue;
                      }
                      String[] pg = pangkal(h);
                      if (pg == null) continue;
                      if (ks && s.startsWith(pg[0])) { // kanji -> kana
                        List<Integer> l = perBaca.get(hira(Bahan.baca[h]));
                        if (l != null && beda(l, h)) {
                          float u = Math.min(1, .6f * kana[h] / Math.max(.02f, kj[h]));
                          if (R.nextFloat() < u && !adaKanji(s.substring(pg[0].length()))) {
                            String s2 = pg[1] + s.substring(pg[0].length());
                            P.add(
                                t.substring(0, k.a[j])
                                    + s2
                                    + t.substring(k.z[j])
                                    + "\t"
                                    + k.a[j]
                                    + "\t"
                                    + (k.a[j] + s2.length())
                                    + "\t"
                                    + h
                                    + "\tk");
                            continue;
                          }
                        }
                        List<Integer> m = perKata.get(Bahan.kata[h]);
                        if (m != null && m.size() > 1 && p[j] > .98 && R.nextFloat() < .25)
                          P.add(t + "\t" + k.a[j] + "\t" + k.z[j] + "\t" + h + "\ta");
                      } else if (!ks && hira(s).startsWith(pg[1])) { // kana -> kanji
                        List<Integer> l = perKata.get(Bahan.kata[h]);
                        if (l != null && l.size() > 1 && Bahan.rank[h] < 60000) {
                          float u = Math.min(1, kj[h] / Math.max(.02f, kana[h]));
                          if (R.nextFloat() < u) {
                            String s2 = pg[0] + s.substring(pg[1].length());
                            P.add(
                                t.substring(0, k.a[j])
                                    + s2
                                    + t.substring(k.z[j])
                                    + "\t"
                                    + k.a[j]
                                    + "\t"
                                    + (k.a[j] + s2.length())
                                    + "\t"
                                    + h
                                    + "\tj");
                            continue;
                          }
                        }
                        if (M.amb[h] && p[j] > .97 && R.nextFloat() < .12)
                          P.add(t + "\t" + k.a[j] + "\t" + k.z[j] + "\t" + h + "\ta");
                      }
                    }
                    if (P.isEmpty()) continue;
                    List<String> P2 =
                        P.stream().filter(x -> !x.endsWith("a")).collect(Collectors.toList());
                    if (!P2.isEmpty() && R.nextFloat() < .8) P = P2;
                    o[i] = "S" + i + "\t" + P.get(R.nextInt(P.size()));
                  } catch (Exception e) {
                    e.printStackTrace();
                    return;
                  }
              });
      W[w].start();
    }
    for (Thread w : W) w.join();
    List<String> O = Arrays.stream(o).filter(Objects::nonNull).collect(Collectors.toList());
    Files.write(Paths.get(a[2]), O);
    System.out.println(
        T.size()
            + " -> "
            + O.size()
            + " contoh "
            + O.stream()
                .collect(
                    Collectors.groupingBy(x -> x.substring(x.length() - 1), Collectors.counting()))
            + " "
            + (System.currentTimeMillis() - t0) / 1000
            + " dtk");
  }

  static boolean beda(List<Integer> l, int h) {
    for (int x : l) if (x != h && !Bahan.punya(x, Bahan.seq[h])) return true;
    return false;
  }
}
