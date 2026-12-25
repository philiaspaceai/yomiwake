package yomiwake;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/**
 * Bobot model. Tiap ciri di-hash ke salah satu dari 2^23 laci, jadi tidak ada daftar ciri yang perlu disimpan.
 *
 * <p>Susunan berkas: "YOMI", versi, skala, bias, lalu daftar golongan kata, bentuk konjugasi terluar, kata berbobot sendiri,
 * dan kata berbacaan ganda, terakhir satu bait bertanda per laci (dikompres deflate).
 */
final class Model {
  static final int BIT = 23, TANDA = 0x594f4d49, VERSI = 1;

  /** Jauhnya konteks yang dibaca untuk memilih bacaan, dalam huruf. */
  static final int KONTEKS = 10;

  float[] bobot = new float[1 << BIT];

  /** Pengurang nilai tiap potongan. Makin besar, makin suka potongan yang panjang. */
  float bias = 1;

  /** Per halaman: pengenal kata yang punya bobot sendiri di sambungan antarkata, atau 0. */
  int[] sendiri;

  /** Per halaman: kata yang tulisannya punya bacaan atau arti lain. */
  boolean[] ganda;

  private List<String> golongan, luar;
  private int[] kunciSendiri = {}, kunciGanda = {};

  /** Kuadrat gradien untuk AdaGrad. Hanya saat melatih. */
  float[] gradien;

  float laju;

  static int laci(int jenis, int a, int b) {
    long x = jenis * 0x9E3779B97F4A7C15L + a * 0xC2B2AE3D27D4EB4FL;
    x ^= x >>> 29;
    x = (x + b) * 0xBF58476D1CE4E5B9L;
    x ^= x >>> 32;
    x *= 0x94D049BB133111EBL;
    x ^= x >>> 29;
    return (int) (x >>> (64 - BIT));
  }

  static int laci(int jenis, int a, int b, int c) {
    return laci(jenis, a, b * 1000003 + c * 7919 + 17);
  }

  /** Model kosong untuk dilatih. Kamusnya harus sudah dimuat. */
  static Model baru() {
    Model m = new Model();
    m.gradien = new float[1 << BIT];
    m.sendiri = new int[Kamus.jumlah];
    m.ganda = new boolean[Kamus.jumlah];
    return m;
  }

  /** Membuka model sekaligus kamusnya. */
  static Model buka(Path berkas, Path kamus) throws IOException {
    Model m = new Model();
    try (DataInputStream d = new DataInputStream(new BufferedInputStream(Files.newInputStream(berkas), 1 << 16))) {
      if (d.readInt() != TANDA || d.readInt() != VERSI) throw new IOException("Bukan berkas model Yomiwake: " + berkas);
      float skala = d.readFloat();
      m.bias = d.readFloat();
      m.golongan = daftar(d);
      m.luar = daftar(d);
      m.kunciSendiri = angka(d);
      m.kunciGanda = angka(d);
      byte[] b = new InflaterInputStream(d).readNBytes(1 << BIT);
      if (b.length != 1 << BIT) throw new IOException("Berkas model terpotong: " + berkas);
      for (int i = 0; i < b.length; i++) m.bobot[i] = b[i] / skala;
    }
    Kamus.muat(kamus, m.golongan);
    Rantai.siap(m.luar);
    m.sendiri = new int[Kamus.jumlah];
    m.ganda = new boolean[Kamus.jumlah];
    for (int k : m.kunciSendiri) if (Kamus.dariKunci.containsKey(k)) m.sendiri[Kamus.dariKunci.get(k)] = k;
    for (int k : m.kunciGanda) if (Kamus.dariKunci.containsKey(k)) m.ganda[Kamus.dariKunci.get(k)] = true;
    Mesin.siap(kamus);
    return m;
  }

  /** Bobot di bawah {@code ambang} dibuang, sisanya dibulatkan ke satu bait. */
  void simpan(Path berkas, float ambang, float skala) throws IOException {
    byte[] b = new byte[1 << BIT];
    int n = 0;
    for (int i = 0; i < b.length; i++) {
      if (Math.abs(bobot[i]) < ambang) continue;
      b[i] = (byte) Math.max(-127, Math.min(127, Math.round(bobot[i] * skala)));
      if (b[i] != 0) n++;
    }
    List<Integer> s = new ArrayList<>(), g = new ArrayList<>();
    for (int h = 1; h < Kamus.jumlah; h++) {
      if (sendiri[h] != 0) s.add(sendiri[h]);
      if (ganda[h]) g.add(Kamus.kunci[h]);
    }
    try (DataOutputStream d = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(berkas), 1 << 16))) {
      d.writeInt(TANDA);
      d.writeInt(VERSI);
      d.writeFloat(skala);
      d.writeFloat(bias);
      tulis(d, Kamus.namaGolongan);
      tulis(d, Rantai.namaLuar);
      tulisAngka(d, s);
      tulisAngka(d, g);
      try (DeflaterOutputStream p = new DeflaterOutputStream(d, new Deflater(9))) {
        p.write(b);
      }
    }
    System.out.printf("%s: %d bobot, %.2f MB%n", berkas, n, Files.size(berkas) / 1e6);
  }

  private static List<String> daftar(DataInputStream d) throws IOException {
    List<String> o = new ArrayList<>();
    for (int n = d.readInt(); n > 0; n--) o.add(d.readUTF());
    return o;
  }

  private static int[] angka(DataInputStream d) throws IOException {
    int[] o = new int[d.readInt()];
    for (int i = 0; i < o.length; i++) o[i] = d.readInt();
    return o;
  }

  private static void tulis(DataOutputStream d, List<String> l) throws IOException {
    d.writeInt(l.size());
    for (String s : l) d.writeUTF(s);
  }

  private static void tulisAngka(DataOutputStream d, List<Integer> l) throws IOException {
    d.writeInt(l.size());
    for (int x : l) d.writeInt(x);
  }
}
