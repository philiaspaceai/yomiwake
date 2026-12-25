package yomiwake;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.DoubleAdder;
import java.util.stream.IntStream;

/**
 * Melatih model.
 *
 * <pre>
 * Latih kisi  &lt;kamus&gt; &lt;bahan.tsv&gt; &lt;kisi.bin&gt;              mencari semua potongan yang mungkin (lama, cukup sekali per edisi kamus)
 * Latih latih &lt;kamus&gt; &lt;model&gt; &lt;putaran&gt; &lt;bahan.tsv&gt;...    belajar; kisi tiap berkas dicari di sebelahnya (.bin)
 * </pre>
 */
final class Latih {
  private static final int UTAS = 4;

  private Latih() {}

  /** Seberapa keras tiap jenis bahan diajarkan. */
  private static float berat(char asal) {
    return switch (asal) {
      case 'l' -> 3;
      case 'K' -> .75f;
      case 'A' -> .9f;
      case 'u' -> .5f;
      case 'k', 'j', 'a' -> .3f;
      default -> 1;
    };
  }

  // ---- kisi

  private static void kisi(Path kamus, Path bahan, Path keluar) throws IOException {
    long t0 = System.currentTimeMillis();
    Kamus.muat(kamus, null);
    Rantai.siap(null);
    Mesin.siap(kamus);
    List<String> baris = Files.readAllLines(bahan);
    byte[][] o = new byte[baris.size()][];
    IntStream.range(0, o.length).parallel().forEach(i -> {
      List<Kisi.Simpul> l = Kisi.simpul(baris.get(i).split("\t", -1)[1]);
      ByteBuffer b = ByteBuffer.allocate(l.size() * 9);
      for (Kisi.Simpul x : l) b.put((byte) x.a).put((byte) (x.a + x.n)).putInt(x.h).put((byte) x.bit()).putShort((short) Rantai.nomor(x.rantai));
      o[i] = b.array();
    });
    try (DataOutputStream d = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(keluar), 1 << 20))) {
      d.writeInt(Kamus.jumlah);
      String[] r = Rantai.semua();
      d.writeInt(r.length);
      for (String s : r) d.writeUTF(s);
      d.writeInt(o.length);
      for (byte[] b : o) {
        d.writeInt(b.length);
        d.write(b);
      }
    }
    System.out.printf("%s: %d kalimat, %d dtk%n", keluar, o.length, (System.currentTimeMillis() - t0) / 1000);
  }

  private static void muat(Path bahan, List<Kalimat> ke) throws IOException {
    List<String> baris = Files.readAllLines(bahan);
    byte[][] isi = new byte[baris.size()][];
    int[] rantai;
    try (DataInputStream d = new DataInputStream(new BufferedInputStream(Files.newInputStream(Path.of(bahan + ".bin")), 1 << 20))) {
      if (d.readInt() != Kamus.jumlah) throw new IOException("Kisi " + bahan + " dibuat dari edisi kamus lain. Hapus .bin-nya lalu buat lagi.");
      rantai = new int[d.readInt()];
      for (int i = 0; i < rantai.length; i++) rantai[i] = Rantai.nomor(d.readUTF());
      if (d.readInt() != isi.length) throw new IOException("Kisi " + bahan + " dibuat dari bahan lain. Hapus .bin-nya lalu buat lagi.");
      for (int i = 0; i < isi.length; i++) d.readFully(isi[i] = new byte[d.readInt()]);
    }
    Kalimat[] o = new Kalimat[isi.length];
    IntStream.range(0, o.length).parallel().forEach(i -> {
      String[] f = baris.get(i).split("\t", -1);
      Kalimat k = new Kalimat("", f[1]);
      k.asal = f[0].charAt(0);
      ByteBuffer b = ByteBuffer.wrap(isi[i]);
      List<int[]> n = new ArrayList<>();
      while (b.hasRemaining()) n.add(new int[] {b.get(), b.get(), b.getInt(), b.get(), rantai[b.getShort() & 65535]});
      k.isi(n);
      isi[i] = null;
      if (Contoh.tandai(k, f[2])) o[i] = k;
    });
    int n = 0;
    for (Kalimat k : o) {
      if (k == null) continue;
      n++;
      for (int x = k.asal == 'b' ? 4 : 1; x > 0; x--) ke.add(k);
    }
    System.out.printf("%s: %d dari %d contoh terpakai%n", bahan.getFileName(), n, o.length);
  }

  // ---- kata yang dapat perlakuan khusus

  private static boolean utama(Kalimat k) {
    return k.asal == 'T' || k.asal == 'U';
  }

  /** Kata yang sering, dan semua kata tugas yang pernah muncul, dapat bobot sambungan sendiri. */
  private static void pilihSendiri(Model m, List<Kalimat> contoh) {
    Map<Integer, Integer> c = new HashMap<>();
    for (Kalimat k : contoh) {
      if (k.asal != 'T') continue;
      Map<Integer, Integer> pilihan = new HashMap<>();
      for (int i = 0; i < k.m; i++) if (k.emas[i] && k.h[i] > 0) pilihan.merge(k.a[i] << 8 | k.z[i], 1, Integer::sum);
      for (int i = 0; i < k.m; i++) if (k.emas[i] && k.h[i] > 0 && pilihan.get(k.a[i] << 8 | k.z[i]) <= 2) c.merge(k.h[i], 1, Integer::sum);
    }
    int n = 0;
    for (Map.Entry<Integer, Integer> e : c.entrySet()) {
      boolean tugas = Kamus.huruf(e.getKey()).chars().anyMatch(x -> "PCXYSFKRJ".indexOf(x) >= 0);
      if (e.getValue() < (tugas ? 3 : 60)) continue;
      m.sendiri[e.getKey()] = Kamus.kunci[e.getKey()];
      n++;
    }
    System.out.println("kata dengan bobot sambungan sendiri: " + n);
  }

  /** Pasangan halaman yang memperebutkan potongan yang sama, dan dua-duanya memang pernah jadi jawaban. */
  private static void pilihGanda(Model m, List<Kalimat> contoh) {
    Map<Integer, Integer> menang = new HashMap<>();
    Map<Long, Integer> pasangan = new HashMap<>();
    for (Kalimat k : contoh) {
      for (int i = 0; i < k.m; i++) {
        if (!k.emas[i] || k.h[i] <= 0) continue;
        boolean lawan = false;
        for (int j = 0; j < k.m; j++) {
          if (k.emas[j] || k.h[j] <= 0 || k.a[j] != k.a[i] || k.z[j] != k.z[i]) continue;
          pasangan.merge((long) k.h[i] << 32 | k.h[j], 1, Integer::sum);
          lawan = true;
        }
        if (lawan || utama(k)) menang.merge(k.h[i], 1, Integer::sum);
      }
    }
    for (Map.Entry<Long, Integer> e : pasangan.entrySet()) {
      int x = (int) (e.getKey() >> 32), y = (int) (long) e.getKey();
      if (e.getValue() < 2 || menang.getOrDefault(x, 0) < 3 || menang.getOrDefault(y, 0) < 3) continue;
      m.ganda[x] = m.ganda[y] = true;
    }
    int n = 0;
    for (boolean b : m.ganda) if (b) n++;
    System.out.println("halaman berbacaan ganda: " + n);
  }

  // ---- belajar

  private static void latih(Path kamus, Path keluar, int putaran, List<Path> bahan) throws Exception {
    long t0 = System.currentTimeMillis();
    Kamus.muat(kamus, null);
    Rantai.siap(null);
    List<Kalimat> contoh = new ArrayList<>();
    for (Path p : bahan) muat(p, contoh);
    Model m = Model.baru();
    pilihSendiri(m, contoh);
    pilihGanda(m, contoh);
    System.out.printf("%d contoh siap, %d dtk%n", contoh.size(), (System.currentTimeMillis() - t0) / 1000);
    // Bobot akhirnya rata-rata dari empat putaran terakhir.
    int dirata = Math.min(4, putaran);
    float[] rata = new float[m.bobot.length];
    for (int e = 0; e < putaran; e++) {
      Collections.shuffle(contoh, new Random(e));
      m.laju = .15f / (1 + e * .7f);
      double rugi = putaran(m, contoh);
      System.out.printf("putaran %d: rugi %.4f, %d dtk%n", e + 1, rugi, (System.currentTimeMillis() - t0) / 1000);
      if (e >= putaran - dirata) for (int i = 0; i < rata.length; i++) rata[i] += m.bobot[i] / dirata;
    }
    m.bobot = rata;
    m.simpan(keluar, .08f, 16);
  }

  /** Empat utas mengubah bobot yang sama tanpa kunci. Tabrakannya jarang, tapi hasilnya jadi tidak persis sama tiap kali. */
  private static double putaran(Model m, List<Kalimat> contoh) throws InterruptedException {
    AtomicInteger urutan = new AtomicInteger();
    DoubleAdder rugi = new DoubleAdder();
    List<Thread> utas = new ArrayList<>();
    for (int w = 0; w < UTAS; w++) {
      Thread t = new Thread(() -> {
        Pemilih p = new Pemilih(m);
        for (int i; (i = urutan.getAndIncrement()) < contoh.size(); ) {
          Kalimat k = contoh.get(i);
          rugi.add(Math.max(0, p.belajar(k, berat(k.asal))));
        }
      });
      t.start();
      utas.add(t);
    }
    for (Thread t : utas) t.join();
    if (urutan.get() < contoh.size()) throw new IllegalStateException("latihan berhenti di tengah jalan");
    return rugi.sum() / contoh.size();
  }

  public static void main(String[] a) throws Exception {
    if (a.length == 4 && a[0].equals("kisi")) {
      kisi(Path.of(a[1]), Path.of(a[2]), Path.of(a[3]));
    } else if (a.length > 4 && a[0].equals("latih")) {
      List<Path> bahan = new ArrayList<>();
      for (int i = 4; i < a.length; i++) bahan.add(Path.of(a[i]));
      latih(Path.of(a[1]), Path.of(a[2]), Integer.parseInt(a[3]), bahan);
    } else {
      System.err.println("pakai: Latih kisi <kamus> <bahan.tsv> <kisi.bin> | Latih latih <kamus> <model> <putaran> <bahan.tsv>...");
      System.exit(2);
    }
  }
}
