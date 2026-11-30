package com.kelompok5.pelaporanfasilitas.security;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import com.kelompok5.pelaporanfasilitas.model.Mahasiswa;
import com.kelompok5.pelaporanfasilitas.model.Pengguna;
import com.kelompok5.pelaporanfasilitas.repository.PenggunaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

/** Memeriksa kredensial sebelum mengambil peran yang terdaftar di database. */
@Service
public class PenentuPeran {
    private static final String PESAN_TIDAK_VALID = "Gunakan email yang valid, misalnya nama@students.um.ac.id.";
    private static final String PESAN_KREDENSIAL = "Email atau kata sandi tidak sesuai.";
    private static final String PESAN_TERDAFTAR = "Email sudah terdaftar. Masuk dengan akun yang sudah dibuat.";
    private static final Pattern EMAIL = Pattern.compile("^[a-z0-9._%+-]{1,64}@[a-z0-9-]+(\\.[a-z0-9-]+)*\\.[a-z]{2,24}$");
    // Alamat ini dicadangkan untuk akun lama yang sebelumnya dibuat dengan NIM.
    private static final String DOMAIN_AKUN_LAMA = "@mahasiswa.invalid";

    private final PenggunaRepository pengguna;
    private final KataSandi kataSandi;

    public PenentuPeran(PenggunaRepository pengguna, KataSandi kataSandi) {
        this.pengguna = pengguna;
        this.kataSandi = kataSandi;
    }

    public AkunMasuk masuk(String masukan, String password) {
        String email = emailValid(masukan);
        Pengguna akun = pengguna.cariEmail(email).orElse(null);
        if (!kataSandi.cocok(password, akun == null ? null : akun.getPasswordHash())) {
            throw new BadCredentialsException(PESAN_KREDENSIAL);
        }
        return AkunMasuk.dari(akun);
    }

    public void daftarMahasiswa(String masukan, String password, String konfirmasiPassword) {
        String email = emailValid(masukan);
        if (email.endsWith(DOMAIN_AKUN_LAMA)) throw new IllegalArgumentException(PESAN_TIDAK_VALID);
        if (konfirmasiPassword == null || !konfirmasiPassword.equals(password)) {
            throw new IllegalArgumentException("Konfirmasi kata sandi harus sama.");
        }
        if (pengguna.cariEmail(email).isPresent()) throw new IllegalArgumentException(PESAN_TERDAFTAR);
        String hash = kataSandi.hashBaru(password);
        try {
            pengguna.saveAndFlush(Mahasiswa.daftarBaru(namaDariEmail(email), email, null, hash));
        } catch (DataIntegrityViolationException bentrok) {
            throw new IllegalArgumentException(PESAN_TERDAFTAR, bentrok);
        }
    }

    public void siapkanPasswordAwal(String email, String password) {
        Pengguna akun = pengguna.cariEmail(email.strip()).orElseThrow(() ->
                new IllegalStateException("Email akun untuk inisialisasi kata sandi belum terdaftar."));
        if (akun.getPasswordHash() == null) pengguna.isiPasswordAwal(akun.getId(), kataSandi.hashBaru(password));
    }

    private static String emailValid(String masukan) {
        String email = masukan == null ? "" : masukan.strip().toLowerCase(Locale.ROOT);
        if (email.isEmpty()) throw new IllegalArgumentException("Isi email Anda.");
        if (email.length() > 150 || !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException(PESAN_TIDAK_VALID);
        }
        return email;
    }

    private static String namaDariEmail(String email) {
        String lokal = email.substring(0, email.indexOf('@'));
        String nama = Arrays.stream(lokal.split("[._+-]+"))
                .filter(bagian -> !bagian.isBlank() && !bagian.chars().allMatch(Character::isDigit))
                .map(bagian -> Character.toUpperCase(bagian.charAt(0)) + bagian.substring(1))
                .collect(Collectors.joining(" "));
        nama = nama.isBlank() ? "Mahasiswa " + lokal : nama;
        return nama.length() > 100 ? nama.substring(0, 100) : nama;
    }
}
