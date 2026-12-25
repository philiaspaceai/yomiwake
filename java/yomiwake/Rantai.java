package yomiwake;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Jejak konjugasi ("-た|-ます") disimpan sebagai nomor. Nomor itu hanya berlaku selama program berjalan; yang tetap adalah kode bentuk terluarnya. */
final class Rantai {
  static final int MAKS = 1 << 16;
  static final String[] teks = new String[MAKS];

  /** Kode bentuk terluar. Urutannya ikut disimpan di model, karena dipakai di dalam ciri. */
  static final int[] luar = new int[MAKS];

  static final int[] panjang = new int[MAKS];
  static final int[] sidik = new int[MAKS];
  static final List<String> namaLuar = new ArrayList<>();
  private static final Map<String, Integer> nomor = new HashMap<>(), kodeLuar = new HashMap<>();

  private Rantai() {}

  static synchronized void siap(List<String> urutan) {
    nomor.clear();
    kodeLuar.clear();
    namaLuar.clear();
    for (String s : urutan == null ? List.of("") : urutan) kode(s);
  }

  private static int kode(String s) {
    return kodeLuar.computeIfAbsent(s, k -> {
      namaLuar.add(k);
      return namaLuar.size() - 1;
    });
  }

  static synchronized int nomor(String s) {
    Integer i = nomor.get(s);
    if (i != null) return i;
    int n = nomor.size();
    if (n >= MAKS) throw new IllegalStateException("jejak konjugasi terlalu banyak");
    String[] p = s.split("\\|");
    teks[n] = s;
    luar[n] = kode(p[0]);
    panjang[n] = s.isEmpty() ? 0 : p.length;
    sidik[n] = s.hashCode();
    nomor.put(s, n);
    return n;
  }

  static synchronized String[] semua() {
    return Arrays.copyOf(teks, nomor.size());
  }
}
