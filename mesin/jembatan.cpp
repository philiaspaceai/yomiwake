// Jembatan JNI untuk yomiwake.Mesin. Teks dikirim sebagai UTF-8 (byte[]) supaya huruf di luar BMP tidak rusak.
#include <jni.h>

#include <memory>
#include <string>

#include "hoshidicts/lookup.hpp"

namespace {
struct Sesi {
  DictionaryQuery kueri;
  Deinflector lipat;
  Lookup cari{kueri, lipat};
};

std::string teks(JNIEnv* e, jbyteArray a) {
  const jsize n = e->GetArrayLength(a);
  std::string s(static_cast<size_t>(n), '\0');
  e->GetByteArrayRegion(a, 0, n, reinterpret_cast<jbyte*>(s.data()));
  return s;
}
}  // namespace

extern "C" {
JNIEXPORT jlong JNICALL Java_yomiwake_Mesin_buka(JNIEnv* e, jclass, jbyteArray folder) {
  try {
    auto s = std::make_unique<Sesi>();
    s->kueri.add_term_dict(teks(e, folder));
    return reinterpret_cast<jlong>(s.release());
  } catch (const std::exception&) {
    return 0;
  }
}

/// Semua kata yang diawali di huruf pertama. Tiap baris: cocok, bentuk dasar, langkah olah, jejak (dipisah |), tulisan, baca,
/// aturan, nomor halaman (dipisah koma; negatif = tulisan alihan).
JNIEXPORT jbyteArray JNICALL Java_yomiwake_Mesin_cari(JNIEnv* e, jclass, jlong s, jbyteArray t, jint maks, jint pindai) {
  std::string o;
  try {
    for (const auto& r : reinterpret_cast<Sesi*>(s)->cari.lookup(teks(e, t), maks, static_cast<size_t>(pindai))) {
      o += r.matched + '\t' + r.deinflected + '\t' + std::to_string(r.preprocessor_steps) + '\t';
      for (size_t i = 0; i < r.trace.size(); i++) o += (i ? "|" : "") + r.trace[i].name;
      o += '\t' + r.term.expression + '\t' + r.term.reading + '\t' + r.term.rules + '\t';
      for (size_t i = 0; i < r.term.glossaries.size(); i++) o += (i ? "," : "") + r.term.glossaries[i].glossary;
      o += '\n';
    }
  } catch (const std::exception&) {
    o.clear();
  }
  jbyteArray a = e->NewByteArray(static_cast<jsize>(o.size()));
  if (a) e->SetByteArrayRegion(a, 0, static_cast<jsize>(o.size()), reinterpret_cast<const jbyte*>(o.data()));
  return a;
}
}
