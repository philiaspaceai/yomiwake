package yomiwake;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Halaman kata dari kamus/hal.tsv. Nomor halaman berubah di tiap edisi kamus, jadi model hanya mengenal {@link #kunci}. */
final class Kamus {
  /** Nomor halaman tertinggi + 1. Halaman 0 tidak ada. */
  static int jumlah;

  static int[][] seq;
  static int[] golongan, peringkat, kunci;
  static byte[] naskah;
  static String[] kata, baca, arti;
  static final List<String> namaGolongan = new ArrayList<>();
  static final Map<Integer, Integer> dariKunci = new HashMap<>();
  static final Map<String, Integer> nomor = new HashMap<>();
  private static final Map<String, Integer> kode = new HashMap<>();

  /** Potongan nama kelas kata -> satu huruf golongan. Yang pertama cocok dipakai. */
  private static final String[][] GOLONGAN = {
    {"partikel", "P"}, {"kopula", "C"}, {"verba bantu", "X"}, {"adjektiva bantu", "Y"}, {"bantu", "X"}, {"penggolong", "K"},
    {"numeralia", "9"}, {"sufiks nomina", "S"}, {"sufiks", "S"}, {"prefiks nomina", "F"}, {"prefiks", "F"}, {"pronomina", "O"},
    {"prenominal (rentaishi)", "R"}, {"konjungsi", "J"}, {"interjeksi", "I"}, {"ungkapan", "E"}, {"adjektiva-na", "n"},
    {"adjektiva-i", "i"}, {"kelas yoi", "i"}, {"adjektiva 'taru'", "t"}, {"verba suru - termasuk", "s"},
    {"verba suru - kelas khusus", "s"}, {"verba bantu suru", "v"}, {"verba kuru", "V"}, {"verba ichidan", "V"},
    {"verba godan", "V"}, {"verba", "U"}, {"partikel 'to'", "A"}, {"adverbia", "A"}, {"partikel no", "o"}, {"nomina", "N"},
  };

  private Kamus() {}

  static String golongan(String kelas) {
    TreeSet<String> s = new TreeSet<>();
    for (String x : kelas.split("\\|")) {
      if (x.startsWith("verba transitif") || x.startsWith("verba intransitif")) continue;
      for (String[] g : GOLONGAN)
        if (x.contains(g[0])) {
          s.add(g[1]);
          break;
        }
    }
    if (s.contains("V")) s.remove("U");
    return s.isEmpty() ? "?" : String.join("", s);
  }

  /** Pengenal tetap sebuah kata dari tulisan + bacaannya. */
  static int sidik(String kata, String baca) {
    int h = 0x811c9dc5;
    for (int i = 0; i < kata.length(); i++) h = (h ^ kata.charAt(i)) * 0x01000193;
    h = (h ^ 9) * 0x01000193;
    for (int i = 0; i < baca.length(); i++) h = (h ^ baca.charAt(i)) * 0x01000193;
    h ^= h >>> 15;
    h *= 0x2c1b3c6d;
    h ^= h >>> 12;
    return h & 0x7fffffff | 1;
  }

  private static int kodeGolongan(String s) {
    return kode.computeIfAbsent(s, k -> {
      namaGolongan.add(k);
      return namaGolongan.size() - 1;
    });
  }

  /** {@code urutan}: urutan golongan kata di model, atau null kalau melatih dari awal. */
  static void muat(Path folder, List<String> urutan) throws IOException {
    kode.clear();
    namaGolongan.clear();
    dariKunci.clear();
    nomor.clear();
    for (String s : urutan == null ? List.of("#") : urutan) kodeGolongan(s);
    List<String> baris = Files.readAllLines(folder.resolve("hal.tsv"));
    jumlah = baris.stream().mapToInt(b -> Integer.parseInt(b.substring(0, b.indexOf('\t')))).max().orElse(0) + 1;
    seq = new int[jumlah][];
    golongan = new int[jumlah];
    peringkat = new int[jumlah];
    kunci = new int[jumlah];
    naskah = new byte[jumlah];
    kata = new String[jumlah];
    baca = new String[jumlah];
    arti = new String[jumlah];
    for (String b : baris) {
      String[] f = b.split("\t", -1);
      int i = Integer.parseInt(f[0]);
      seq[i] = f[1].isEmpty() ? new int[0] : Arrays.stream(f[1].split("/")).mapToInt(Integer::parseInt).toArray();
      golongan[i] = kodeGolongan(golongan(f[2]));
      kata[i] = f[3].intern();
      baca[i] = f[4].intern();
      peringkat[i] = Integer.parseInt(f[5]);
      arti[i] = f.length > 6 ? f[6] : "";
      naskah[i] = (byte) Huruf.naskah(f[3]);
      kunci[i] = sidik(kata[i], baca[i]);
      dariKunci.put(kunci[i], i);
      nomor.put(f[3] + "\t" + f[4], i);
    }
  }

  static String huruf(int halaman) {
    return namaGolongan.get(golongan[halaman]);
  }

  /** Halaman ini memuat salah satu entri JMdict di {@code q}. */
  static boolean punya(int halaman, int[] q) {
    for (int a : seq[halaman]) for (int b : q) if (a == b) return true;
    return false;
  }
}
