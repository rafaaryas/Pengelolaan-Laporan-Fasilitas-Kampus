UPDATE laporan_kerusakan
SET judul = SUBSTRING(judul, 8)
WHERE judul IN (
    '[Demo] Lampu koridor mati',
    '[Demo] AC kelas belum diperiksa',
    '[Demo] Kabel terbuka sedang ditangani',
    '[Demo] Kursi longgar perlu suku cadang',
    '[Demo] AC kelas sudah diperbaiki',
    '[Demo] Keran bocor menunggu penugasan',
    '[Demo] Panel listrik perlu tindak lanjut',
    '[Demo] Pendingin dialihkan ke Dimas',
    '[Demo] Kursi retak menunggu verifikasi',
    '[Demo] AC ruang 302 sudah berfungsi'
) AND pelapor_id IN (
    SELECT id FROM pengguna
    WHERE email IN ('nadia@example.invalid', 'rizky.pratama@example.invalid', 'alya.rahma@example.invalid')
);
