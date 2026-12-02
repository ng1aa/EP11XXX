package com.ep11.xxx;

import java.security.SecureRandom;

public final class Random implements Generator {

    private static final char[] ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789".toCharArray();

    public static final int DEFAULT_KEY_LENGTH = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final int keyLength;

    public Random() {
        this(DEFAULT_KEY_LENGTH);
    }

    public Random(int keyLength) {
        if (keyLength <= 0) {
            throw new IllegalArgumentException("keyLength must be positive: " + keyLength);
        }
        this.keyLength = keyLength;
    }

    @Override
    public String generateKey(String value) {
        StringBuilder sb = new StringBuilder(keyLength);
        for (int i = 0; i < keyLength; i++) {
            sb.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }
}