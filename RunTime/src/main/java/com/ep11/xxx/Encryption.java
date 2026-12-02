package com.ep11.xxx;

import java.security.SecureRandom;

public final class Encryption implements Byte {

    private static final int NONCE_LEN = 4;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Override
    public byte[] encrypt(byte[] data, byte[] key) {
        if (data == null || data.length == 0) {
            return data;
        }
        int nonce = SECURE_RANDOM.nextInt();
        long[] state = initState(key, nonce);
        long s0 = state[0];
        long s1 = state[1];

        byte[] out = new byte[NONCE_LEN + data.length];
        out[0] = (byte) (nonce >>> 24);
        out[1] = (byte) (nonce >>> 16);
        out[2] = (byte) (nonce >>> 8);
        out[3] = (byte) nonce;

        for (int i = 0; i < data.length; i++) {
            long sum = s0 + s1;
            int ks = Long.hashCode(sum);

            long t1 = s1 ^ s0;
            s0 = Long.rotateLeft(s0, 24) ^ t1 ^ (t1 << 16);
            s1 = Long.rotateLeft(t1, 37);

            int p = data[i] & 0xFF;
            int mask = ((ks >>> ((i & 3) << 3)) ^ (ks >>> 13) ^ (i * 0x9E3779B9)) & 0xFF;
            int r = ks & 7;
            int x = (p ^ mask) & 0xFF;
            int rot = ((x << r) | (x >>> (8 - r))) & 0xFF;
            int c = (rot + (ks >>> 24)) & 0xFF;

            out[NONCE_LEN + i] = (byte) c;
            s0 ^= (c + 0x9E3779B97F4A7C15L);
        }
        return out;
    }

    @Override
    public byte[] decrypt(byte[] data, byte[] key) {
        if (data == null || data.length == 0) {
            return data;
        }
        if (data.length < NONCE_LEN) {
            return data;
        }
        int plainLen = data.length - NONCE_LEN;
        if (plainLen == 0) {
            return new byte[0];
        }

        int nonce = ((data[0] & 0xFF) << 24) | ((data[1] & 0xFF) << 16) | ((data[2] & 0xFF) << 8) | (data[3] & 0xFF);

        long[] state = initState(key, nonce);
        long s0 = state[0];
        long s1 = state[1];

        byte[] out = new byte[plainLen];
        for (int i = 0; i < plainLen; i++) {
            long sum = s0 + s1;
            int ks = Long.hashCode(sum);

            long t1 = s1 ^ s0;
            s0 = Long.rotateLeft(s0, 24) ^ t1 ^ (t1 << 16);
            s1 = Long.rotateLeft(t1, 37);

            int c = data[NONCE_LEN + i] & 0xFF;
            int mask = ((ks >>> ((i & 3) << 3)) ^ (ks >>> 13) ^ (i * 0x9E3779B9)) & 0xFF;
            int r = ks & 7;
            int y = (c - (ks >>> 24)) & 0xFF;
            int rot = ((y >>> r) | (y << (8 - r))) & 0xFF;
            int p = (rot ^ mask) & 0xFF;

            out[i] = (byte) p;
            s0 ^= (c + 0x9E3779B97F4A7C15L);
        }
        return out;
    }

    private static long[] initState(byte[] key, int nonce) {
        long h1 = 0x9E3779B97F4A7C15L;
        long h2 = 0xBF58476D1CE4E5B9L;
        if (key != null && key.length > 0) {
            for (int i = 0; i < key.length; i++) {
                long b = (key[i] & 0xFFL) + 0x9E3779B97F4A7C15L;
                h1 ^= b + (h1 << 6) + (h1 >>> 2);
                h2 = Long.rotateLeft(h2 ^ (b * 0x94D049BB133111EBL), 27) + h1;
            }
        }
        long n = nonce & 0xFFFFFFFFL;
        long s0 = mix64(h1 ^ (n * 0x9E3779B97F4A7C15L) ^ (key == null ? 0 : key.length));
        long s1 = mix64(h2 ^ Long.rotateLeft(n, 32) ^ s0);
        if ((s0 | s1) == 0L) {
            s0 = 0x11E911E911E911E9L;
            s1 = 0x9E3779B97F4A7C15L;
        }
        return new long[]{s0, s1};
    }

    private static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}