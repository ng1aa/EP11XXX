package com.ep11.xxx;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Runtime {

    private Runtime() {
    }

    static final byte[] DEFAULT_KEY = {
            0x45, 0x50, 0x31, 0x31, 0x7A, 0x19, 0x6C, 0x2F,
            0x58, 0x71, 0x3D, 0x4A, 0x6B, 0x14, 0x5E, 0x29
    };

    public static final String ALGORITHM_DEFAULT = "ep11";

    private static final Byte DEFAULT_ENGINE = new Encryption();
    private static final Map<String, Byte> REGISTRY = new ConcurrentHashMap<>();

    static {
        REGISTRY.put(ALGORITHM_DEFAULT, DEFAULT_ENGINE);
    }

    public static byte[] defaultKey() {
        return DEFAULT_KEY.clone();
    }

    public static void register(String algorithm, Byte impl) {
        if (algorithm != null && impl != null) {
            REGISTRY.put(algorithm, impl);
        }
    }

    // ============================== Packed long[] entry points ==============================

    public static String decrypt(long[] packed) {
        return decPacked(packed);
    }

    public static String decrypt(long[] packed, long seed) {
        return decPackedSeed(packed, seed);
    }

    public static String decrypt(long[] packed, String key, String algorithm) {
        return decPackedKey(packed, key, algorithm);
    }

    public static String decrypt(long[] packed, long seed, String key, String algorithm) {
        return decPackedSeedKey(packed, seed, key, algorithm);
    }

    // ============================== Raw byte[] entry points ==============================

    public static String decrypt(byte[] encrypted) {
        return decBytes(encrypted);
    }

    public static String decrypt(byte[] encrypted, long seed) {
        return decBytesSeed(encrypted, seed);
    }

    public static String decrypt(byte[] encrypted, String key, String algorithm) {
        return decBytesKey(encrypted, key, algorithm);
    }

    public static String decrypt(byte[] encrypted, long seed, String key, String algorithm) {
        return decBytesSeedKey(encrypted, seed, key, algorithm);
    }

    // ============================== Base64 String entry points ==============================

    public static String decrypt(String encrypted) {
        return decStr(encrypted);
    }

    public static String decrypt(String encrypted, long seed) {
        return decStrSeed(encrypted, seed);
    }

    public static String decrypt(String encrypted, String key, String algorithm) {
        return decStrKey(encrypted, key, algorithm);
    }

    public static String decrypt(String encrypted, long seed, String key, String algorithm) {
        return decStrSeedKey(encrypted, seed, key, algorithm);
    }

    // ============================== Polymorphic aliases ==============================

    public static String decode(long[] p) { return decPacked(p); }
    public static String decode(long[] p, long s) { return decPackedSeed(p, s); }
    public static String decode(long[] p, String k, String a) { return decPackedKey(p, k, a); }
    public static String decode(long[] p, long s, String k, String a) { return decPackedSeedKey(p, s, k, a); }
    public static String decode(byte[] b) { return decBytes(b); }
    public static String decode(byte[] b, long s) { return decBytesSeed(b, s); }
    public static String decode(byte[] b, String k, String a) { return decBytesKey(b, k, a); }
    public static String decode(byte[] b, long s, String k, String a) { return decBytesSeedKey(b, s, k, a); }
    public static String decode(String e) { return decStr(e); }
    public static String decode(String e, long s) { return decStrSeed(e, s); }
    public static String decode(String e, String k, String a) { return decStrKey(e, k, a); }
    public static String decode(String e, long s, String k, String a) { return decStrSeedKey(e, s, k, a); }

    public static String resolve(long[] p) { return decPacked(p); }
    public static String resolve(long[] p, long s) { return decPackedSeed(p, s); }
    public static String resolve(long[] p, String k, String a) { return decPackedKey(p, k, a); }
    public static String resolve(long[] p, long s, String k, String a) { return decPackedSeedKey(p, s, k, a); }
    public static String resolve(byte[] b) { return decBytes(b); }
    public static String resolve(byte[] b, long s) { return decBytesSeed(b, s); }
    public static String resolve(byte[] b, String k, String a) { return decBytesKey(b, k, a); }
    public static String resolve(byte[] b, long s, String k, String a) { return decBytesSeedKey(b, s, k, a); }
    public static String resolve(String e) { return decStr(e); }
    public static String resolve(String e, long s) { return decStrSeed(e, s); }
    public static String resolve(String e, String k, String a) { return decStrKey(e, k, a); }
    public static String resolve(String e, long s, String k, String a) { return decStrSeedKey(e, s, k, a); }

    public static String read(long[] p) { return decPacked(p); }
    public static String read(long[] p, long s) { return decPackedSeed(p, s); }
    public static String read(long[] p, String k, String a) { return decPackedKey(p, k, a); }
    public static String read(long[] p, long s, String k, String a) { return decPackedSeedKey(p, s, k, a); }
    public static String read(byte[] b) { return decBytes(b); }
    public static String read(byte[] b, long s) { return decBytesSeed(b, s); }
    public static String read(byte[] b, String k, String a) { return decBytesKey(b, k, a); }
    public static String read(byte[] b, long s, String k, String a) { return decBytesSeedKey(b, s, k, a); }
    public static String read(String e) { return decStr(e); }
    public static String read(String e, long s) { return decStrSeed(e, s); }
    public static String read(String e, String k, String a) { return decStrKey(e, k, a); }
    public static String read(String e, long s, String k, String a) { return decStrSeedKey(e, s, k, a); }

    public static String fetch(long[] p) { return decPacked(p); }
    public static String fetch(long[] p, long s) { return decPackedSeed(p, s); }
    public static String fetch(long[] p, String k, String a) { return decPackedKey(p, k, a); }
    public static String fetch(long[] p, long s, String k, String a) { return decPackedSeedKey(p, s, k, a); }
    public static String fetch(byte[] b) { return decBytes(b); }
    public static String fetch(byte[] b, long s) { return decBytesSeed(b, s); }
    public static String fetch(byte[] b, String k, String a) { return decBytesKey(b, k, a); }
    public static String fetch(byte[] b, long s, String k, String a) { return decBytesSeedKey(b, s, k, a); }
    public static String fetch(String e) { return decStr(e); }
    public static String fetch(String e, long s) { return decStrSeed(e, s); }
    public static String fetch(String e, String k, String a) { return decStrKey(e, k, a); }
    public static String fetch(String e, long s, String k, String a) { return decStrSeedKey(e, s, k, a); }

    public static String get(long[] p) { return decPacked(p); }
    public static String get(long[] p, long s) { return decPackedSeed(p, s); }
    public static String get(long[] p, String k, String a) { return decPackedKey(p, k, a); }
    public static String get(long[] p, long s, String k, String a) { return decPackedSeedKey(p, s, k, a); }
    public static String get(byte[] b) { return decBytes(b); }
    public static String get(byte[] b, long s) { return decBytesSeed(b, s); }
    public static String get(byte[] b, String k, String a) { return decBytesKey(b, k, a); }
    public static String get(byte[] b, long s, String k, String a) { return decBytesSeedKey(b, s, k, a); }
    public static String get(String e) { return decStr(e); }
    public static String get(String e, long s) { return decStrSeed(e, s); }
    public static String get(String e, String k, String a) { return decStrKey(e, k, a); }
    public static String get(String e, long s, String k, String a) { return decStrSeedKey(e, s, k, a); }

    // ============================== Core decryption routines ==============================

    private static String decPacked(long[] packed) {
        if (packed == null || packed.length == 0) return "";
        try {
            return decodeUtf8(DEFAULT_ENGINE.decrypt(unpackFromLongs(packed), DEFAULT_KEY));
        } catch (Throwable t) {
            return "";
        }
    }

    private static String decPackedSeed(long[] packed, long seed) {
        if (packed == null || packed.length == 0) return "";
        try {
            return decodeUtf8(DEFAULT_ENGINE.decrypt(unpackFromLongs(packed), deriveSeedKey(DEFAULT_KEY, seed)));
        } catch (Throwable t) {
            return "";
        }
    }

    private static String decPackedKey(long[] packed, String key, String algorithm) {
        if (packed == null || packed.length == 0) return "";
        try {
            Byte engine = REGISTRY.get(algorithm);
            if (engine == null) return "";
            return decodeUtf8(engine.decrypt(unpackFromLongs(packed), keyBytes(key)));
        } catch (Throwable t) {
            return "";
        }
    }

    private static String decPackedSeedKey(long[] packed, long seed, String key, String algorithm) {
        if (packed == null || packed.length == 0) return "";
        try {
            Byte engine = REGISTRY.get(algorithm);
            if (engine == null) return "";
            return decodeUtf8(engine.decrypt(unpackFromLongs(packed), deriveSeedKey(keyBytes(key), seed)));
        } catch (Throwable t) {
            return "";
        }
    }

    private static String decBytes(byte[] encrypted) {
        if (encrypted == null || encrypted.length == 0) return "";
        try {
            return decodeUtf8(DEFAULT_ENGINE.decrypt(encrypted, DEFAULT_KEY));
        } catch (Throwable t) {
            return "";
        }
    }

    private static String decBytesSeed(byte[] encrypted, long seed) {
        if (encrypted == null || encrypted.length == 0) return "";
        try {
            return decodeUtf8(DEFAULT_ENGINE.decrypt(encrypted, deriveSeedKey(DEFAULT_KEY, seed)));
        } catch (Throwable t) {
            return "";
        }
    }

    private static String decBytesKey(byte[] encrypted, String key, String algorithm) {
        if (encrypted == null || encrypted.length == 0) return "";
        try {
            Byte engine = REGISTRY.get(algorithm);
            if (engine == null) return "";
            return decodeUtf8(engine.decrypt(encrypted, keyBytes(key)));
        } catch (Throwable t) {
            return "";
        }
    }

    private static String decBytesSeedKey(byte[] encrypted, long seed, String key, String algorithm) {
        if (encrypted == null || encrypted.length == 0) return "";
        try {
            Byte engine = REGISTRY.get(algorithm);
            if (engine == null) return "";
            return decodeUtf8(engine.decrypt(encrypted, deriveSeedKey(keyBytes(key), seed)));
        } catch (Throwable t) {
            return "";
        }
    }

    private static String decStr(String encrypted) {
        if (encrypted == null || encrypted.isEmpty()) return encrypted;
        try {
            byte[] enc = Base64.getDecoder().decode(encrypted);
            return decodeUtf8(DEFAULT_ENGINE.decrypt(enc, DEFAULT_KEY));
        } catch (Throwable t) {
            return encrypted;
        }
    }

    private static String decStrSeed(String encrypted, long seed) {
        if (encrypted == null || encrypted.isEmpty()) return encrypted;
        try {
            byte[] enc = Base64.getDecoder().decode(encrypted);
            return decodeUtf8(DEFAULT_ENGINE.decrypt(enc, deriveSeedKey(DEFAULT_KEY, seed)));
        } catch (Throwable t) {
            return encrypted;
        }
    }

    private static String decStrKey(String encrypted, String key, String algorithm) {
        if (encrypted == null || encrypted.isEmpty()) return encrypted;
        try {
            Byte engine = REGISTRY.get(algorithm);
            if (engine == null) return encrypted;
            byte[] enc = Base64.getDecoder().decode(encrypted);
            return decodeUtf8(engine.decrypt(enc, keyBytes(key)));
        } catch (Throwable t) {
            return encrypted;
        }
    }

    private static String decStrSeedKey(String encrypted, long seed, String key, String algorithm) {
        if (encrypted == null || encrypted.isEmpty()) return encrypted;
        try {
            Byte engine = REGISTRY.get(algorithm);
            if (engine == null) return encrypted;
            byte[] enc = Base64.getDecoder().decode(encrypted);
            return decodeUtf8(engine.decrypt(enc, deriveSeedKey(keyBytes(key), seed)));
        } catch (Throwable t) {
            return encrypted;
        }
    }

    private static byte[] unpackFromLongs(long[] packed) {
        int len = (int) (packed[0] & 0xFFFFFFFFL);
        if (len < 0 || len > (packed.length * 8) - 4) {
            return new byte[0];
        }
        byte[] out = new byte[len];
        for (int i = 0; i < len; i++) {
            int pos = 4 + i;
            int idx = pos >>> 3;
            int shift = (pos & 7) << 3;
            out[i] = (byte) (packed[idx] >>> shift);
        }
        return out;
    }

    private static byte[] deriveSeedKey(byte[] baseKey, long seed) {
        long h1 = seed ^ 0x9E3779B97F4A7C15L;
        long h2 = Long.rotateLeft(seed, 31) ^ 0xBF58476D1CE4E5B9L;
        if (baseKey != null) {
            for (int i = 0; i < baseKey.length; i++) {
                long b = (baseKey[i] & 0xFFL) + 0x9E3779B97F4A7C15L;
                h1 ^= b + (h1 << 6) + (h1 >>> 2);
                h2 = Long.rotateLeft(h2 ^ (b * 0x94D049BB133111EBL), 27) + h1;
            }
        }
        h1 = mix64(h1);
        h2 = mix64(h2 ^ h1);
        byte[] out = new byte[16];
        for (int i = 0; i < 8; i++) {
            out[i] = (byte) (h1 >>> (i * 8));
            out[8 + i] = (byte) (h2 >>> (i * 8));
        }
        return out;
    }

    private static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static byte[] keyBytes(String key) {
        return key == null ? new byte[0] : key.getBytes(StandardCharsets.UTF_8);
    }

    private static String decodeUtf8(byte[] plain) {
        return new String(plain, StandardCharsets.UTF_8);
    }
}