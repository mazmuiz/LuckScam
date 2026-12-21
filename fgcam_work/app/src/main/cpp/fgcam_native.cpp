#include <jni.h>
#include <android/bitmap.h>

#include <algorithm>
#include <cmath>
#include <cstdint>
#include <cstring>
#include <thread>
#include <vector>

namespace {

constexpr int kDenoiseRadius = 2;
// Batas keamanan memori native: di atas ini kembali ke jalur Kotlin.
constexpr long long kMaxPixels = 16LL * 1024 * 1024;

inline int clampi(int v, int lo, int hi) {
    return v < lo ? lo : (v > hi ? hi : v);
}

inline uint8_t toByte(float v) {
    if (v <= 0.0f) return 0;
    if (v >= 255.0f) return 255;
    return static_cast<uint8_t>(v + 0.5f);
}

// Membagi baris gambar ke beberapa thread.
template <typename F>
void parallelRows(int h, F f) {
    unsigned n = std::thread::hardware_concurrency();
    if (n == 0) n = 2;
    n = std::min<unsigned>(n, static_cast<unsigned>(h));
    std::vector<std::thread> workers;
    workers.reserve(n);
    for (unsigned i = 0; i < n; ++i) {
        const int y0 = static_cast<int>(static_cast<long long>(h) * i / n);
        const int y1 = static_cast<int>(static_cast<long long>(h) * (i + 1) / n);
        workers.emplace_back([=]() { f(y0, y1); });
    }
    for (auto& t : workers) t.join();
}

// Bilateral filter 5x5 pada kanal RGB. Alpha tidak diubah.
void bilateral(uint8_t* px, int w, int h, float sigmaColor) {
    const size_t n = static_cast<size_t>(w) * static_cast<size_t>(h);
    const std::vector<uint8_t> src(px, px + n * 4);

    constexpr int R = kDenoiseRadius;
    constexpr int K = 2 * R + 1;
    float spatial[K][K];
    const float sigmaSpace = 2.0f;
    for (int dy = -R; dy <= R; ++dy) {
        for (int dx = -R; dx <= R; ++dx) {
            spatial[dy + R][dx + R] =
                std::exp(-static_cast<float>(dx * dx + dy * dy) / (2.0f * sigmaSpace * sigmaSpace));
        }
    }

    const int maxDiff = 3 * 255 * 255;
    std::vector<float> colorW(static_cast<size_t>(maxDiff) + 1);
    const float s2 = 2.0f * sigmaColor * sigmaColor;
    for (int d = 0; d <= maxDiff; ++d) {
        colorW[static_cast<size_t>(d)] = std::exp(-static_cast<float>(d) / s2);
    }

    parallelRows(h, [&](int y0, int y1) {
        for (int y = y0; y < y1; ++y) {
            for (int x = 0; x < w; ++x) {
                const size_t idx = (static_cast<size_t>(y) * w + x) * 4;
                const uint8_t* c = &src[idx];
                float sum[3] = {0.0f, 0.0f, 0.0f};
                float wsum = 0.0f;
                for (int dy = -R; dy <= R; ++dy) {
                    const int yy = clampi(y + dy, 0, h - 1);
                    for (int dx = -R; dx <= R; ++dx) {
                        const int xx = clampi(x + dx, 0, w - 1);
                        const uint8_t* p = &src[(static_cast<size_t>(yy) * w + xx) * 4];
                        const int dr = p[0] - c[0];
                        const int dg = p[1] - c[1];
                        const int db = p[2] - c[2];
                        const float wgt = spatial[dy + R][dx + R] *
                                          colorW[static_cast<size_t>(dr * dr + dg * dg + db * db)];
                        sum[0] += p[0] * wgt;
                        sum[1] += p[1] * wgt;
                        sum[2] += p[2] * wgt;
                        wsum += wgt;
                    }
                }
                const float inv = 1.0f / wsum;
                uint8_t* o = &px[idx];
                o[0] = toByte(sum[0] * inv);
                o[1] = toByte(sum[1] * inv);
                o[2] = toByte(sum[2] * inv);
            }
        }
    });
}

// Box blur separabel (horizontal lalu vertikal).
void boxBlur(const std::vector<float>& in, std::vector<float>& out, int w, int h, int r) {
    std::vector<float> tmp(in.size());
    const float inv = 1.0f / static_cast<float>(2 * r + 1);
    for (int y = 0; y < h; ++y) {
        for (int x = 0; x < w; ++x) {
            float s = 0.0f;
            for (int k = -r; k <= r; ++k) {
                s += in[static_cast<size_t>(y) * w + clampi(x + k, 0, w - 1)];
            }
            tmp[static_cast<size_t>(y) * w + x] = s * inv;
        }
    }
    out.assign(in.size(), 0.0f);
    for (int y = 0; y < h; ++y) {
        for (int x = 0; x < w; ++x) {
            float s = 0.0f;
            for (int k = -r; k <= r; ++k) {
                s += tmp[static_cast<size_t>(clampi(y + k, 0, h - 1)) * w + x];
            }
            out[static_cast<size_t>(y) * w + x] = s * inv;
        }
    }
}

// Unsharp mask per kanal RGB: detail = asli - blur, hasil = asli + k * detail.
void unsharp(uint8_t* px, int w, int h, float amount) {
    const size_t n = static_cast<size_t>(w) * static_cast<size_t>(h);
    const float k = amount * 1.5f;
    std::vector<float> ch(n);
    std::vector<float> blurred;
    for (int c = 0; c < 3; ++c) {
        for (size_t i = 0; i < n; ++i) ch[i] = px[i * 4 + c];
        boxBlur(ch, blurred, w, h, 2);
        for (size_t i = 0; i < n; ++i) {
            px[i * 4 + c] = toByte(ch[i] + k * (ch[i] - blurred[i]));
        }
    }
}

// Box blur O(n) dengan jendela geser (horizontal lalu vertikal).
void boxBlurFast(const std::vector<float>& in, std::vector<float>& out, int w, int h, int r) {
    std::vector<float> tmp(in.size());
    const float inv = 1.0f / static_cast<float>(2 * r + 1);
    for (int y = 0; y < h; ++y) {
        const size_t row = static_cast<size_t>(y) * w;
        float sum = 0.0f;
        for (int k = -r; k <= r; ++k) sum += in[row + clampi(k, 0, w - 1)];
        for (int x = 0; x < w; ++x) {
            tmp[row + x] = sum * inv;
            sum += in[row + clampi(x + r + 1, 0, w - 1)] - in[row + clampi(x - r, 0, w - 1)];
        }
    }
    out.assign(in.size(), 0.0f);
    for (int x = 0; x < w; ++x) {
        float sum = 0.0f;
        for (int k = -r; k <= r; ++k) sum += tmp[static_cast<size_t>(clampi(k, 0, h - 1)) * w + x];
        for (int y = 0; y < h; ++y) {
            out[static_cast<size_t>(y) * w + x] = sum * inv;
            sum += tmp[static_cast<size_t>(clampi(y + r + 1, 0, h - 1)) * w + x] -
                   tmp[static_cast<size_t>(clampi(y - r, 0, h - 1)) * w + x];
        }
    }
}

// Kejernihan: kontras lokal. Detail = asli - blur lebar, lalu ditambahkan kembali.
void clarity(uint8_t* px, int w, int h, float amount) {
    const size_t n = static_cast<size_t>(w) * static_cast<size_t>(h);
    const int r = std::max(8, std::min(w, h) / 80);
    const float k = amount * 1.2f;
    std::vector<float> ch(n);
    std::vector<float> blurred;
    for (int c = 0; c < 3; ++c) {
        for (size_t i = 0; i < n; ++i) ch[i] = px[i * 4 + c];
        boxBlurFast(ch, blurred, w, h, r);
        for (size_t i = 0; i < n; ++i) {
            px[i * 4 + c] = toByte(ch[i] + k * (ch[i] - blurred[i]));
        }
    }
}

// Kontras global: nilai dihitung terhadap abu-abu tengah (128). amount -1..1.
void contrast(uint8_t* px, int w, int h, float amount) {
    const float f = 1.0f + amount;
    const size_t n = static_cast<size_t>(w) * static_cast<size_t>(h);
    for (size_t i = 0; i < n; ++i) {
        for (int c = 0; c < 3; ++c) {
            px[i * 4 + c] = toByte((px[i * 4 + c] - 128.0f) * f + 128.0f);
        }
    }
}

// Menyalin piksel bitmap ke buffer, memprosesnya, lalu menulis kembali.
template <typename Op>
jint processBitmap(JNIEnv* env, jobject bitmap, Op op) {
    AndroidBitmapInfo info;
    if (AndroidBitmap_getInfo(env, bitmap, &info) != ANDROID_BITMAP_RESULT_SUCCESS) return -1;
    if (info.format != ANDROID_BITMAP_FORMAT_RGBA_8888) return -2;

    const int w = static_cast<int>(info.width);
    const int h = static_cast<int>(info.height);
    if (static_cast<long long>(w) * h > kMaxPixels) return -4;

    void* raw = nullptr;
    if (AndroidBitmap_lockPixels(env, bitmap, &raw) != ANDROID_BITMAP_RESULT_SUCCESS) return -3;

    const size_t rowBytes = static_cast<size_t>(w) * 4;
    const size_t stride = static_cast<size_t>(info.stride);
    auto* base = static_cast<uint8_t*>(raw);

    std::vector<uint8_t> buf(rowBytes * static_cast<size_t>(h));
    for (int y = 0; y < h; ++y) {
        std::memcpy(&buf[static_cast<size_t>(y) * rowBytes], base + y * stride, rowBytes);
    }

    op(buf.data(), w, h);

    for (int y = 0; y < h; ++y) {
        std::memcpy(base + y * stride, &buf[static_cast<size_t>(y) * rowBytes], rowBytes);
    }
    AndroidBitmap_unlockPixels(env, bitmap);
    return 0;
}

}  // namespace

extern "C" JNIEXPORT jint JNICALL
Java_com_fgcam_app_processing_NativeProcessor_denoiseNative(
        JNIEnv* env, jobject thiz, jobject bitmap, jfloat sigmaColor) {
    (void)thiz;
    return processBitmap(env, bitmap, [=](uint8_t* px, int w, int h) {
        bilateral(px, w, h, sigmaColor);
    });
}

extern "C" JNIEXPORT jint JNICALL
Java_com_fgcam_app_processing_NativeProcessor_sharpenNative(
        JNIEnv* env, jobject thiz, jobject bitmap, jfloat amount) {
    (void)thiz;
    return processBitmap(env, bitmap, [=](uint8_t* px, int w, int h) {
        unsharp(px, w, h, amount);
    });
}

extern "C" JNIEXPORT jint JNICALL
Java_com_fgcam_app_processing_NativeProcessor_clarityNative(
        JNIEnv* env, jobject thiz, jobject bitmap, jfloat amount) {
    (void)thiz;
    return processBitmap(env, bitmap, [=](uint8_t* px, int w, int h) {
        clarity(px, w, h, amount);
    });
}

extern "C" JNIEXPORT jint JNICALL
Java_com_fgcam_app_processing_NativeProcessor_contrastNative(
        JNIEnv* env, jobject thiz, jobject bitmap, jfloat amount) {
    (void)thiz;
    return processBitmap(env, bitmap, [=](uint8_t* px, int w, int h) {
        contrast(px, w, h, amount);
    });
}
