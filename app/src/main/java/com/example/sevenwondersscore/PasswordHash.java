package com.example.sevenwondersscore;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class PasswordHash {
    final byte[] salt;
    final byte[] hash;
    final boolean legacy;

    PasswordHash(byte[] salt, byte[] hash, boolean legacy) {
        this.salt = salt;
        this.hash = hash;
        this.legacy = legacy;
    }

    static PasswordHash create(String password, boolean legacy) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return new PasswordHash(salt, derive(password, salt, legacy), legacy);
    }

    boolean matches(String password) throws GeneralSecurityException {
        return MessageDigest.isEqual(hash, derive(password, salt, legacy));
    }

    private static byte[] derive(String password, byte[] salt, boolean legacy)
            throws GeneralSecurityException {
        // Android 23–25 lack the SHA-256 factory. Keep that choice with the verifier on upgrade.
        String algorithm = legacy ? "PBKDF2WithHmacSHA1" : "PBKDF2WithHmacSHA256";
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt,
                legacy ? 1_400_000 : 600_000, legacy ? 160 : 256);
        try {
            return SecretKeyFactory.getInstance(algorithm).generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
