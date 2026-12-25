package yomiwake;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/** Pintu masuk: memotong kalimat Jepang dan memilih kata kamus untuk tiap potongannya. */
public final class Yomiwake {
  /** Potongan kalimat. {@code kata} kosong untuk tanda baca dan kata di luar kamus; isinya lebih dari satu kalau dirangkai. */
  public record Potongan(int awal, int akhir, String teks, List<Kata> kata) {}

  public record Kata(String kata, String baca, String arti, int[] seq) {}

  /** Paling panjang untuk satu kalimat. Yang lebih panjang dipotong di sini. */
  static final int PANJANG = 120;

  private final Model model;
  private final ThreadLocal<Pemilih> pemilih;

  public Yomiwake(Path model, Path kamus) throws IOException {
    this.model = Model.buka(model, kamus);
    pemilih = ThreadLocal.withInitial(() -> new Pemilih(this.model));
  }

  List<Rangkai.Potong> potong(String teks, boolean mentah) {
    Kalimat k = Kalimat.dari(teks);
    List<Integer> jalur = pemilih.get().pilih(k);
    return mentah ? Rangkai.mentah(k, jalur) : Rangkai.susun(k, jalur);
  }

  /** Memotong satu teks. Aman dipanggil dari banyak utas sekaligus. */
  public List<Potongan> baca(String teks) {
    List<Potongan> o = new ArrayList<>();
    int a = 0;
    while (a < teks.length()) {
      int z = batas(teks, a);
      for (Rangkai.Potong p : potong(teks.substring(a, z), false)) {
        List<Kata> kata = new ArrayList<>();
        for (int h : p.halaman) kata.add(new Kata(Kamus.kata[h], Kamus.baca[h], Kamus.arti[h], Kamus.seq[h]));
        o.add(new Potongan(a + p.a, a + p.z, teks.substring(a + p.a, a + p.z), kata));
      }
      a = z;
    }
    return o;
  }

  /** Ujung kalimat berikutnya, paling jauh {@link #PANJANG} huruf. */
  private static int batas(String t, int a) {
    int l = Math.min(t.length(), a + PANJANG), koma = -1;
    for (int i = a; i < l; i++) {
      char c = t.charAt(i);
      if (c == '\n' || "。！？!?".indexOf(c) >= 0 && (i + 1 >= t.length() || "。！？!?」』）)".indexOf(t.charAt(i + 1)) < 0)) return i + 1;
      if (Huruf.jenis(c) == Huruf.LAIN) koma = i + 1;
    }
    return l == t.length() ? l : koma > a ? koma : l;
  }

  private static void tampil(PrintStream keluar, List<Potongan> hasil) {
    for (Potongan p : hasil) {
      if (p.kata.isEmpty()) {
        if (!p.teks.isBlank()) keluar.println(p.teks);
        continue;
      }
      List<String> s = new ArrayList<>();
      for (Kata k : p.kata) s.add(k.kata + (k.baca.equals(k.kata) ? "" : "【" + k.baca + "】") + " " + k.arti);
      keluar.println(p.teks + "\t" + String.join(" + ", s));
    }
    keluar.println();
  }

  /** Menjawab berkas soal (id, kalimat). Tiap potongan ditulis sebagai awal,akhir,halaman/halaman,panjang rantai. */
  private void jawab(Path soal, Path keluar, boolean mentah) throws IOException {
    List<String> baris = Files.readAllLines(soal);
    String[] o = new String[baris.size()];
    IntStream.range(0, o.length).parallel().forEach(i -> {
      String[] f = baris.get(i).split("\t");
      StringBuilder s = new StringBuilder(f[0]).append('\t');
      for (Rangkai.Potong p : potong(f[1], mentah)) {
        List<String> h = new ArrayList<>();
        for (int x : p.halaman) h.add(String.valueOf(x));
        s.append(p.a).append(',').append(p.z).append(',').append(h.isEmpty() ? "0" : String.join("/", h)).append(',').append(p.panjangRantai).append(' ');
      }
      o[i] = s.toString().stripTrailing();
    });
    Files.write(keluar, List.of(o));
  }

  public static void main(String[] a) throws Exception {
    PrintStream keluar = new PrintStream(System.out, true, StandardCharsets.UTF_8);
    if (a.length < 3) {
      keluar.println("pakai: Yomiwake <kamus> <model> baca [kalimat...] | jawab <soal.tsv> <keluaran.tsv> [mentah]");
      System.exit(2);
    }
    Yomiwake y = new Yomiwake(Path.of(a[1]), Path.of(a[0]));
    if (a[2].equals("jawab")) {
      y.jawab(Path.of(a[3]), Path.of(a[4]), a.length > 5);
    } else if (a.length > 3) {
      for (int i = 3; i < a.length; i++) tampil(keluar, y.baca(a[i]));
    } else {
      BufferedReader masuk = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
      for (String s; (s = masuk.readLine()) != null; ) tampil(keluar, y.baca(s));
    }
  }
}
