package yomiwake;

import static yomiwake.Model.laci;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Menilai kisi dan memilih jalur terbaik: CRF linear di atas semua potongan yang mungkin.
 *
 * <p>Nilai sebuah jalur adalah jumlah nilai simpulnya ditambah nilai sambungan tiap dua simpul yang bersebelahan. Sambungan
 * hanya melihat <em>keadaan</em> simpul: golongan kata, bentuk konjugasi terluarnya, dan pengenal katanya kalau kata itu
 * cukup sering. Simpul dengan keadaan sama dihitung sekali saja.
 *
 * <p>Tidak aman dipakai bersama; buat satu untuk tiap utas.
 */
final class Pemilih {
  private static final double NOL = -1e30;

  /** Paling banyak ciri tetap per simpul, di luar ciri konteks bacaan. */
  private static final int CIRI = 60;

  final Model model;
  Kalimat k;
  private int m;

  // Ciri simpul i ada di f[awal[i]..awal[i+1]]. Bagian khusus katanya: kataA..kataZ (sambungan) dan bacaA..bacaZ (konteks bacaan).
  private int[] f = new int[1 << 16];
  private int[] awal, kataA, kataZ, bacaA, bacaZ;
  private float[] nilai;

  // Keadaan: golongan, bentuk terluar, pengenal kata.
  private int[] keadaan, kGolongan, kLuar, kKata;
  private int nKeadaan;
  private final Map<Long, Integer> daftarKeadaan = new HashMap<>();

  // Per letak huruf: simpul yang mulai/berakhir di situ, keadaan di kiri/kanan batasnya, dan nilai sambungannya.
  private final int[][] mulai = new int[260][], akhir = new int[260][], kiri = new int[260][], kanan = new int[260][];
  private final int[] nMulai = new int[260], nAkhir = new int[260], nKiri = new int[260], nKanan = new int[260];
  private final float[][] sambungan = new float[260][];

  private final int[] fs = new int[12];

  /** Letak ciri sambungan pertama yang khusus kata. */
  private int fsKata;

  private double[] maju, mundur, perKeadaan = new double[4096], perKeadaanZ = new double[4096], masuk = new double[4096];

  Pemilih(Model model) {
    this.model = model;
    besarkan(4096);
  }

  private void besarkan(int q) {
    awal = new int[q + 1];
    kataA = new int[q];
    kataZ = new int[q];
    bacaA = new int[q];
    bacaZ = new int[q];
    nilai = new float[q];
    keadaan = new int[q];
    kGolongan = new int[q];
    kLuar = new int[q];
    kKata = new int[q];
    maju = new double[q];
    mundur = new double[q];
  }

  /** Peringkat kekerapan -> 13 kelompok. */
  private static int kelompok(int peringkat) {
    return Math.min(31 - Integer.numberOfLeadingZeros(Math.max(peringkat, 1) / 250 + 1), 12);
  }

  private static int[] tambah(int[] a, int n, int x) {
    if (a == null) a = new int[64];
    if (n == a.length) a = Arrays.copyOf(a, n * 2);
    a[n] = x;
    return a;
  }

  private void susun(Kalimat kalimat) {
    k = kalimat;
    m = k.m;
    String t = k.t;
    int l = t.length();
    if (m > nilai.length) besarkan(m * 2);
    if (f.length < m * CIRI * 3 / 2) f = new int[m * CIRI * 2];
    Arrays.fill(nMulai, 0, l + 1, 0);
    Arrays.fill(nAkhir, 0, l + 1, 0);
    nKeadaan = 0;
    daftarKeadaan.clear();
    // Jenis huruf (jn[i + 2]) dan hurufnya (ch[i + 3]), dengan penanda ujung kalimat.
    int[] jn = new int[l + 4], ch = new int[l + 6];
    Arrays.fill(jn, 64);
    for (int i = 0; i < l; i++) {
      jn[i + 2] = Huruf.jenis(t.charAt(i));
      ch[i + 3] = t.charAt(i);
    }
    ch[0] = ch[1] = ch[2] = 1;
    ch[l + 3] = ch[l + 4] = ch[l + 5] = 2;

    int p = 0;
    for (int i = 0; i < m; i++) {
      int a = k.a[i], z = k.z[i], h = k.h[i], r = k.rantai(i);
      awal[i] = kataA[i] = kataZ[i] = bacaA[i] = bacaZ[i] = p;
      int kunci = h > 0 ? Kamus.kunci[h] : 0, g = h > 0 ? Kamus.golongan[h] : -h, luar = h > 0 ? Rantai.luar[r] : 0;
      int kata = h > 0 ? model.sendiri[h] : h == -1 ? -ch[a + 3] : 0;
      keadaan[i] = keadaan(g, luar, kata);
      mulai[a] = tambah(mulai[a], nMulai[a]++, i);
      akhir[z] = tambah(akhir[z], nAkhir[z]++, i);
      if (h == -1) continue;

      if (p + 160 > f.length) f = Arrays.copyOf(f, f.length * 2);
      String s = t.substring(a, z);
      int naskah = Huruf.naskah(s), tulisan = s.hashCode(), n = Math.min(z - a, 8), jKiri = jn[a + 1], jKanan = jn[z + 2];
      int kiri1 = ch[a + 2], kiri2 = kiri1 * 65537 + ch[a + 1], kanan1 = ch[z + 3], kanan2 = kanan1 * 65537 + ch[Math.min(z + 4, l + 5)];
      int bit = k.o[i], olah = bit & 15;
      boolean sama = (bit & Kalimat.SAMA) != 0, alihan = (bit & Kalimat.ALIHAN) != 0;
      // Batas di depan potongan.
      f[p++] = laci(1, kiri1, ch[a + 3]);
      f[p++] = laci(2, ch[a + 1] * 65537 + kiri1, ch[a + 3]);
      f[p++] = laci(3, kiri1, ch[a + 3] * 65537 + ch[a + 4]);
      f[p++] = laci(4, (jn[a] * 128 + jKiri) * 128 + jn[a + 2], jn[a + 3]);
      // Golongan kata dan tulisannya.
      f[p++] = laci(5, g, naskah * 16 + n);
      f[p++] = laci(6, g * 64 + luar, jKiri * 128 + jKanan);
      f[p++] = laci(7, g * 64 + luar, kanan1);
      f[p++] = laci(8, g, kiri1);
      f[p++] = laci(9, tulisan, 0);
      f[p++] = laci(10, tulisan, kanan1);
      if (h > 0) {
        int nk = Kamus.naskah[h], pr = kelompok(Kamus.peringkat[h]);
        f[p++] = laci(11, kunci, 0);
        f[p++] = laci(12, kunci, (sama ? 1 : 0) + naskah * 2);
        f[p++] = laci(13, pr, naskah * 16 + n, nk);
        f[p++] = laci(14, olah * 4 + (sama ? 2 : 0) + (alihan ? 1 : 0), naskah * 128 + nk);
        f[p++] = laci(15, pr, g);
        f[p++] = laci(29, pr, 0);
        if ((bit & Kalimat.LONGGAR) != 0) {
          f[p++] = laci(30, 1, pr);
          f[p++] = laci(30, 2, ch[z + 2] * 65537 + kanan1);
          f[p++] = laci(30, 3, g);
        }
        if (Rantai.panjang[r] > 0) {
          f[p++] = laci(16, Rantai.sidik[r], g);
          f[p++] = laci(17, luar, kanan1, g);
          f[p++] = laci(18, kunci, luar);
          f[p++] = laci(28, Rantai.panjang[r], Math.min(n, 6));
        }
        kataA[i] = p;
        if (kata > 0) {
          f[p++] = laci(19, kata, kanan1);
          f[p++] = laci(20, kata, kiri1);
          f[p++] = laci(21, kata, kiri2);
          f[p++] = laci(22, kata, kanan2);
          f[p++] = laci(23, kata, jKiri * 128 + jKanan);
        }
        kataZ[i] = bacaA[i] = p;
        // Kecenderungan bahan latihnya sendiri. Dipisah supaya tidak terbawa ke pemakaian biasa.
        int bahan = k.asal == 'z' ? 85 : k.asal == 'b' || k.asal == 'l' || k.asal == 'K' ? 80 : 0;
        if (bahan > 0) for (int c = 0; c < 3; c++) f[p++] = laci(bahan + c, kunci, 0);
        if (model.ganda[h]) p = konteks(p, a, z, kunci, jn, ch, l, kiri1, kiri2, kanan1, kanan2);
        bacaZ[i] = p;
      } else {
        f[p++] = laci(24, g, naskah * 16 + n);
        f[p++] = laci(25, g * 16 + n, jKiri * 128 + jKanan);
      }
      f[p++] = laci(26, naskah * 16 + n, jKiri * 128 + jKanan);
      f[p++] = laci(27, ch[z + 2], kanan1, g);
    }
    awal[m] = p;
    for (int i = 0; i < m; i++) {
      float x = 0;
      for (int j = awal[i]; j < awal[i + 1]; j++) x += model.bobot[f[j]];
      nilai[i] = x;
    }
    nilaiSambungan(l);
  }

  /** Ciri untuk memilih bacaan: huruf di dekatnya, kata isi terdekat, dan semua kanji serta katakana di sekitarnya. */
  private int konteks(int p, int a, int z, int kunci, int[] jn, int[] ch, int l, int kiri1, int kiri2, int kanan1, int kanan2) {
    f[p++] = laci(63, kunci, kiri2);
    f[p++] = laci(64, kunci, kanan2);
    f[p++] = laci(65, kunci, kiri1);
    f[p++] = laci(66, kunci, kanan1);
    int q = a - 1, lompat = 0;
    while (q >= 0 && jn[q + 2] == Huruf.HIRAGANA && lompat < 3) {
      q--;
      lompat++;
    }
    if (q >= 0 && (jn[q + 2] == Huruf.KANJI || jn[q + 2] == Huruf.KATAKANA)) {
      f[p++] = laci(80, kunci, ch[q + 3]);
      f[p++] = laci(81, kunci, ch[q + 3] * 65537 + ch[q + 2]);
      f[p++] = laci(84, kunci, ch[q + 3], lompat == 0 ? 0 : ch[a + 2]);
    }
    q = z;
    lompat = 0;
    while (q < l && jn[q + 2] == Huruf.HIRAGANA && lompat < 3) {
      q++;
      lompat++;
    }
    if (q < l && (jn[q + 2] == Huruf.KANJI || jn[q + 2] == Huruf.KATAKANA)) {
      f[p++] = laci(82, kunci, ch[q + 3]);
      f[p++] = laci(83, kunci, ch[q + 3] * 65537 + ch[q + 4]);
      f[p++] = laci(85, kunci, ch[q + 3], lompat == 0 ? 0 : ch[z + 3]);
    }
    f[p++] = laci(86, kunci, kiri1 * 65537 + kanan1);
    if (p + 160 > f.length) f = Arrays.copyOf(f, f.length * 2);
    int dari = Math.max(0, a - Model.KONTEKS), sampai = Math.min(l, z + Model.KONTEKS);
    for (int c = dari; c < sampai; c++) {
      if (c == a) {
        c = z - 1;
        continue;
      }
      int j = jn[c + 2];
      if (j != Huruf.KANJI && j != Huruf.KATAKANA) continue;
      f[p++] = laci(60, kunci, ch[c + 3]);
      if (c + 1 < sampai && c + 1 != a && jn[c + 3] == j) f[p++] = laci(62, kunci, ch[c + 3] * 65537 + ch[c + 4]);
    }
    return p;
  }

  private int keadaan(int golongan, int luar, int kata) {
    long q = (long) golongan << 48 | (long) luar << 32 | kata & 0xffffffffL;
    Integer e = daftarKeadaan.get(q);
    if (e != null) return e;
    int n = nKeadaan++;
    daftarKeadaan.put(q, n);
    kGolongan[n] = golongan;
    kLuar[n] = luar;
    kKata[n] = kata;
    return n;
  }

  private void nilaiSambungan(int l) {
    int ns = nKeadaan;
    int[] cap = new int[ns];
    Arrays.fill(cap, -1);
    for (int q = 0; q <= l; q++) {
      if (kiri[q] == null || kiri[q].length < ns + 1) {
        kiri[q] = new int[ns * 2 + 8];
        kanan[q] = new int[ns * 2 + 8];
      }
      nKiri[q] = nKanan[q] = 0;
      if (q == 0) kiri[q][nKiri[q]++] = -1;
      for (int j = 0; q > 0 && j < nAkhir[q]; j++) {
        int e = keadaan[akhir[q][j]];
        if (cap[e] == q * 2) continue;
        cap[e] = q * 2;
        kiri[q][nKiri[q]++] = e;
      }
      if (q == l) kanan[q][nKanan[q]++] = -1;
      for (int j = 0; q < l && j < nMulai[q]; j++) {
        int e = keadaan[mulai[q][j]];
        if (cap[e] == q * 2 + 1) continue;
        cap[e] = q * 2 + 1;
        kanan[q][nKanan[q]++] = e;
      }
      int c = nKiri[q] * nKanan[q];
      if (sambungan[q] == null || sambungan[q].length < c) sambungan[q] = new float[c * 2 + 8];
      for (int x = 0; x < nKiri[q]; x++) {
        for (int y = 0; y < nKanan[q]; y++) {
          int n = ciriSambungan(kiri[q][x], kanan[q][y]);
          float v = 0;
          for (int j = 0; j < n; j++) v += model.bobot[fs[j]];
          sambungan[q][x * nKanan[q] + y] = v;
        }
      }
    }
  }

  private int ciriSambungan(int a, int b) {
    int gKiri = a < 0 ? 0 : kGolongan[a] + 1, luar = a < 0 ? 0 : kLuar[a], kataKiri = a < 0 ? 0 : kKata[a];
    int gKanan = b < 0 ? 0 : kGolongan[b] + 1, kataKanan = b < 0 ? 0 : kKata[b], p = 0;
    fs[p++] = laci(40, gKiri, gKanan);
    if (luar != 0) {
      fs[p++] = laci(41, gKiri * 64 + luar, gKanan);
      fs[p++] = laci(42, luar, gKanan);
    }
    fsKata = p;
    if (luar != 0 && kataKanan != 0) fs[p++] = laci(43, luar, kataKanan);
    if (kataKiri != 0) fs[p++] = laci(44, kataKiri, gKanan);
    if (kataKanan != 0) fs[p++] = laci(45, gKiri, kataKanan);
    if (kataKiri != 0 && kataKanan != 0) fs[p++] = laci(46, kataKiri, kataKanan, luar);
    return p;
  }

  /** Jalur terbaik sebagai daftar nomor simpul. */
  List<Integer> pilih(Kalimat kalimat) {
    susun(kalimat);
    int l = k.t.length(), ujung = -1;
    double[] v = new double[m], terbaik = new double[nKeadaan];
    int[] dari = new int[m], simpulTerbaik = new int[nKeadaan], urutan = new int[nKeadaan];
    for (int q = 0; q <= l; q++) {
      int a = nKiri[q], b = nKanan[q];
      for (int x = 0; x < a; x++) {
        if (kiri[q][x] < 0) continue;
        terbaik[kiri[q][x]] = NOL;
        simpulTerbaik[kiri[q][x]] = -1;
      }
      for (int j = 0; q > 0 && j < nAkhir[q]; j++) {
        int i = akhir[q][j], e = keadaan[i];
        if (v[i] <= terbaik[e]) continue;
        terbaik[e] = v[i];
        simpulTerbaik[e] = i;
      }
      double[] datang = new double[b];
      int[] dariMana = new int[b];
      for (int y = 0; y < b; y++) {
        datang[y] = NOL;
        dariMana[y] = -1;
        for (int x = 0; x < a; x++) {
          int e = kiri[q][x];
          double u = e < 0 ? 0 : terbaik[e];
          if (u <= NOL) continue;
          u += sambungan[q][x * b + y];
          if (u <= datang[y]) continue;
          datang[y] = u;
          dariMana[y] = e < 0 ? -1 : simpulTerbaik[e];
        }
      }
      if (q == l) {
        ujung = dariMana[0];
        break;
      }
      for (int y = 0; y < b; y++) urutan[kanan[q][y]] = y;
      for (int j = 0; j < nMulai[q]; j++) {
        int i = mulai[q][j], y = urutan[keadaan[i]];
        v[i] = datang[y] <= NOL ? NOL : datang[y] + nilai[i] - model.bias;
        dari[i] = dariMana[y];
      }
    }
    List<Integer> o = new ArrayList<>();
    for (int i = ujung; i >= 0; i = k.a[i] == 0 ? -1 : dari[i]) o.add(i);
    Collections.reverse(o);
    return o;
  }

  /** Peluang tiap simpul ada di jalur yang benar. */
  float[] peluang() {
    float[] p = new float[m];
    hitung(null, 1, p, new HashMap<>());
    return p;
  }

  private static double jumlahLog(double a, double b) {
    if (a < b) {
      double c = a;
      a = b;
      b = c;
    }
    return b <= NOL || a - b > 40 ? a : a + Math.log1p(Math.exp(b - a));
  }

  /**
   * Jumlah (log) semua jalur yang hanya memakai simpul {@code boleh} (null = semua). Kalau {@code tanda} bukan nol, peluang tiap
   * simpul dan sambungan dikali {@code tanda} ditambahkan ke {@code gs} dan {@code gt}.
   */
  private double hitung(boolean[] boleh, float tanda, float[] gs, Map<Integer, float[]> gt) {
    int l = k.t.length();
    if (perKeadaan.length < nKeadaan + 2) {
      perKeadaan = new double[nKeadaan * 2 + 2];
      perKeadaanZ = new double[nKeadaan * 2 + 2];
      masuk = new double[nKeadaan * 2 + 2];
    }
    double total = NOL;
    double[][] depan = new double[l + 1][];
    for (int q = 0; q <= l; q++) {
      int a = nKiri[q], b = nKanan[q];
      double[] d = depan[q] = new double[a];
      if (q > 0) {
        for (int x = 0; x < a; x++) perKeadaan[kiri[q][x]] = NOL;
        for (int j = 0; j < nAkhir[q]; j++) {
          int i = akhir[q][j];
          if (boleh == null || boleh[i]) perKeadaan[keadaan[i]] = jumlahLog(perKeadaan[keadaan[i]], maju[i]);
        }
        for (int x = 0; x < a; x++) d[x] = perKeadaan[kiri[q][x]];
      }
      for (int y = 0; y < b; y++) {
        double v = NOL;
        for (int x = 0; x < a; x++) if (d[x] > NOL) v = jumlahLog(v, d[x] + sambungan[q][x * b + y]);
        if (q == l) total = v;
        else masuk[kanan[q][y]] = v;
      }
      for (int j = 0; q < l && j < nMulai[q]; j++) {
        int i = mulai[q][j];
        maju[i] = boleh != null && !boleh[i] || masuk[keadaan[i]] <= NOL ? NOL : masuk[keadaan[i]] + nilai[i];
      }
    }
    if (tanda == 0 || total <= NOL) return total;
    for (int q = l; q >= 0; q--) {
      int a = nKiri[q], b = nKanan[q];
      double[] r = new double[b];
      if (q < l) {
        for (int y = 0; y < b; y++) perKeadaanZ[kanan[q][y]] = NOL;
        for (int j = 0; j < nMulai[q]; j++) {
          int i = mulai[q][j], e = keadaan[i];
          if ((boleh == null || boleh[i]) && mundur[i] > NOL) perKeadaanZ[e] = jumlahLog(perKeadaanZ[e], mundur[i] + nilai[i]);
        }
        for (int y = 0; y < b; y++) r[y] = perKeadaanZ[kanan[q][y]];
      }
      for (int x = 0; x < a; x++) {
        double v = NOL;
        for (int y = 0; y < b; y++) {
          if (r[y] <= NOL) continue;
          double u = r[y] + sambungan[q][x * b + y], p = depan[q][x] + u - total;
          v = jumlahLog(v, u);
          if (p > -12) gt.computeIfAbsent(q, c -> new float[a * b])[x * b + y] += (float) (tanda * Math.exp(p));
        }
        if (q > 0) masuk[kiri[q][x]] = v;
      }
      for (int j = 0; q > 0 && j < nAkhir[q]; j++) {
        int i = akhir[q][j];
        mundur[i] = boleh != null && !boleh[i] ? NOL : masuk[keadaan[i]];
      }
    }
    for (int i = 0; i < m; i++) {
      if (maju[i] <= NOL || mundur[i] <= NOL) continue;
      double p = maju[i] + mundur[i] - total;
      if (p > -12) gs[i] += (float) (tanda * Math.exp(p));
    }
    return total;
  }

  private void ubah(int laci, float g) {
    float[] n = model.gradien;
    n[laci] += g * g;
    model.bobot[laci] += model.laju * g / (float) Math.sqrt(n[laci] + 1e-2f);
  }

  /** Satu langkah belajar. Mengembalikan -log peluang jalur kuncinya, atau -1 kalau kuncinya tidak ada di kisi. */
  double belajar(Kalimat kalimat, float berat) {
    susun(kalimat);
    float[] gs = new float[m];
    Map<Integer, float[]> gt = new HashMap<>();
    double benar = hitung(k.emas, berat, gs, gt);
    if (benar <= NOL) return -1;
    double semua = hitung(k.ruang, -berat, gs, gt);
    // Contoh bacaan murni hanya membandingkan bacaan di potongan yang sama, dan tidak boleh mengubah cara memotong.
    boolean bacaanSaja = k.ruang != null;
    // Kecenderungan umum sebuah kata (ciri 11 dan 12) tidak dipelajari dari contoh yang jumlahnya sengaja diatur.
    boolean diatur = k.asal == 'b' || k.asal == 'l' || k.asal == 'K';
    for (int i = 0; i < m; i++) {
      float g = gs[i];
      if (Math.abs(g) < 1e-4) continue;
      if (bacaanSaja) {
        for (int j = kataA[i]; j < bacaZ[i]; j++) ubah(f[j], g);
        continue;
      }
      int lewat = diatur && k.h[i] > 0 ? awal[i] + 10 : -9;
      for (int j = awal[i]; j < awal[i + 1]; j++) if (j != lewat && j != lewat + 1) ubah(f[j], g);
    }
    for (Map.Entry<Integer, float[]> e : gt.entrySet()) {
      int q = e.getKey(), b = nKanan[q];
      float[] g = e.getValue();
      for (int x = 0; x < nKiri[q]; x++) {
        for (int y = 0; y < b; y++) {
          float d = g[x * b + y];
          if (Math.abs(d) < 1e-4) continue;
          int n = ciriSambungan(kiri[q][x], kanan[q][y]);
          for (int j = bacaanSaja ? fsKata : 0; j < n; j++) ubah(fs[j], d);
        }
      }
    }
    return semua - benar;
  }
}
