import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;

/**
 * Ragu <model> <kolam.tsv> <keluar.tsv>: jawaban model dan potongan yang paling diragukan. keluar:
 * id, teks, p terkecil, potongan (a,z,h,p), saingan.
 */
class Ragu {
  public static void main(String[] a) throws Exception {
    Lihat.siap();
    Model M = Latih.buka(a[0]);
    List<String> B = Files.readAllLines(Paths.get(a[1]));
    String[] o = new String[B.size()];
    AtomicInteger q = new AtomicInteger();
    Thread[] W = new Thread[4];
    for (int t = 0; t < 4; t++) {
      W[t] =
          new Thread(
              () -> {
                Kerja w = new Kerja(M);
                w.biasPecah = Float.parseFloat(System.getProperty("pecah", "1"));
                int i;
                while ((i = q.getAndIncrement()) < B.size())
                  try {
                    String[] f = B.get(i).split("\t");
                    Kalimat k = Lihat.buat(f[1]);
                    List<Integer> j = w.baca(k);
                    float[] p = new float[k.m];
                    w.hitung(false, 1, p, new HashMap<>());
                    float mn = 1;
                    StringBuilder s = new StringBuilder(), l = new StringBuilder();
                    for (int x : j) {
                      float r = Math.min(1, p[x]);
                      if (k.h[x] > 0) {
                        for (int y = 0; y < k.m; y++)
                          if (y != x
                              && k.a[y] == k.a[x]
                              && k.z[y] == k.z[x]
                              && k.h[y] > 0
                              && Bahan.seq[k.h[y]].length > 0
                              && Bahan.punya(k.h[y], Bahan.seq[k.h[x]])) r += p[y];
                      }
                      mn = Math.min(mn, r);
                      s.append(
                          k.a[x]
                              + ","
                              + k.z[x]
                              + ","
                              + k.h[x]
                              + ","
                              + String.format("%.2f", r)
                              + ","
                              + (k.h[x] > 0 ? Bahan.rantaiN[k.r[x] & 65535] : 0)
                              + " ");
                      if (r < .8)
                        for (int y = 0; y < k.m; y++)
                          if (p[y] > .12 && y != x && k.a[y] < k.z[x] && k.z[y] > k.a[x])
                            l.append(
                                k.a[y]
                                    + ","
                                    + k.z[y]
                                    + ","
                                    + k.h[y]
                                    + ","
                                    + String.format("%.2f", p[y])
                                    + " ");
                    }
                    o[i] =
                        f[0]
                            + "\t"
                            + f[1]
                            + "\t"
                            + String.format("%.3f", mn)
                            + "\t"
                            + s.toString().trim()
                            + "\t"
                            + l.toString().trim();
                  } catch (Throwable e) {
                    e.printStackTrace();
                  }
              });
      W[t].start();
    }
    for (Thread t : W) t.join();
    List<String> O = new ArrayList<>();
    for (String x : o) if (x != null) O.add(x);
    Files.write(Paths.get(a[2]), O);
    System.out.println(O.size());
  }
}
