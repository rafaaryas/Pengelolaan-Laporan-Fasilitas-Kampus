package com.kelompok5.pelaporanfasilitas.security;

import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm;
import org.springframework.stereotype.Component;

@Component
public class KataSandi {
    private static final int PANJANG_MINIMUM = 12;
    private static final int PANJANG_MAKSIMUM = 128;
    private final PasswordEncoder encoder = new Pbkdf2PasswordEncoder(
            "", 16, 600_000, SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
    private final String hashPengganti = encoder.encode(UUID.randomUUID().toString());

    public String hashBaru(String password) {
        if (password == null || password.isBlank() || password.length() < PANJANG_MINIMUM
                || password.length() > PANJANG_MAKSIMUM) {
            throw new IllegalArgumentException("Kata sandi harus terdiri dari 12 sampai 128 karakter.");
        }
        return encoder.encode(password);
    }

    boolean cocok(String password, String hash) {
        if (password == null || password.isEmpty() || password.length() > PANJANG_MAKSIMUM) return false;
        // Lakukan pemeriksaan dengan biaya yang sama untuk identitas yang belum memiliki hash.
        boolean sesuai = encoder.matches(password, hash == null ? hashPengganti : hash);
        return hash != null && sesuai;
    }
}
