package com.ep11.xxx;

public interface Byte {

    byte[] encrypt(byte[] data, byte[] key);

    byte[] decrypt(byte[] data, byte[] key);

    default boolean shouldFog(String value) {
        return value != null && !value.isEmpty();
    }
}