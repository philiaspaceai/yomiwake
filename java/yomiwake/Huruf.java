package yomiwake;

/** Pengelompokan huruf Jepang yang dipakai kisi dan ciri. */
final class Huruf {
  static final int HIRAGANA = 1, KATAKANA = 2, PANJANG = 3, KANJI = 4, ANGKA = 8, LATIN = 16, LAIN = 32;

  private Huruf() {}

  static boolean hiragana(char c) {
    return c >= '\u3041' && c <= '\u309f';
  }

  static boolean katakana(char c) {
    return c >= '\u30a1' && c <= '\u30fa' || c == 'ー';
  }

  /** Huruf yang boleh menjadi bagian sebuah kata kamus. */
  static boolean bisaKata(char c) {
    return jenis(c) == KANJI || hiragana(c) || katakana(c);
  }

  static int jenis(char c) {
    if (hiragana(c)) return HIRAGANA;
    if (c >= '\u30a1' && c <= '\u30fa' || c >= '\u30fd' && c <= '\u30ff') return KATAKANA;
    if (c == 'ー') return PANJANG;
    if (c >= '\u3400' && c <= '\u9fff' || c == '々' || c == '〆' || c == 'ヶ' || c >= '\uf900' && c <= '\ufaff') return KANJI;
    if (c >= '0' && c <= '9' || c >= '０' && c <= '９') return ANGKA;
    if (c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= 'ａ' && c <= 'ｚ' || c >= 'Ａ' && c <= 'Ｚ') return LATIN;
    return LAIN;
  }

  static boolean jepang(char c) {
    return jenis(c) < ANGKA;
  }

  /** Gabungan jenis huruf dalam sebuah tulisan (bit), tanpa menghitung ー. */
  static int naskah(String s) {
    int k = 0;
    for (int i = 0; i < s.length(); i++) {
      int j = jenis(s.charAt(i));
      if (j != PANJANG) k |= j;
    }
    return k;
  }

  static boolean adaKanji(String s) {
    return (naskah(s) & KANJI) != 0;
  }

  static String hira(String s) {
    StringBuilder o = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      o.append(c >= 'ァ' && c <= 'ヶ' ? (char) (c - 96) : c);
    }
    return o.toString();
  }

  /** Vokal suku kata: 0 a, 1 i, 2 u, 3 e, 4 o, atau -1. */
  static int vokal(char c) {
    if (c >= 'ァ' && c <= 'ヶ') c -= 96;
    if ("あぁかがさざただなはばぱまやゃらわゎ".indexOf(c) >= 0) return 0;
    if ("いぃきぎしじちぢにひびぴみり".indexOf(c) >= 0) return 1;
    if ("うぅくぐすずつづぬふぶぷむゆゅるゔ".indexOf(c) >= 0) return 2;
    if ("えぇけげせぜてでねへべぺめれ".indexOf(c) >= 0) return 3;
    if ("おぉこごそぞとどのほぼぽもよょろを".indexOf(c) >= 0) return 4;
    return -1;
  }
}
