# UM Peduli · Pelaporan Fasilitas Kampus

Aplikasi untuk melaporkan kerusakan fasilitas, menentukan prioritas dari pemeriksaan petugas, dan memantau perbaikan. Proyek Advance Programming (OOP), Kelompok 5 · Offering C · Teknik Informatika Universitas Negeri Malang.

Spring Boot 4.1.2, Java 21, Spring MVC, Thymeleaf, Spring Data JPA, MySQL 8, dan Flyway berjalan dalam satu aplikasi. Ketiga ruang kerja memakai database yang sama. Pengguna masuk dengan email dan kata sandi, lalu diarahkan ke ruang kerja sesuai perannya.

## Jalankan di Windows

1. Siapkan **JDK 21**, PowerShell, dan **MySQL 8**. Runner memakai JDK dari `JAVA_HOME` atau JDK 21 portable di `.tools/jdk-21*/`. Maven Wrapper disertakan.
2. Dari direktori yang berisi `pom.xml`, salin `.env.example` menjadi `.env` bila file lokal belum ada. Isi nama skema, pengguna, dan password MySQL. Gunakan skema khusus aplikasi.
3. Siapkan MySQL dengan salah satu cara berikut.

   **Laragon atau MySQL lokal.** Jalankan server, lalu buat skema dan pengguna jika belum tersedia. Jalankan contoh ini sebagai administrator MySQL dan ganti placeholder password dengan nilai lokal.

   ```sql
   CREATE DATABASE IF NOT EXISTS pelaporan_fasilitas
       CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'kampus_app'@'localhost' IDENTIFIED BY '<PASSWORD_LOKAL>';
   GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
       ON pelaporan_fasilitas.* TO 'kampus_app'@'localhost';
   ```

   Bila akun aplikasi sudah ada dan hanya memiliki hak DML, isi `DB_MIGRATION_USERNAME` dan `DB_MIGRATION_PASSWORD` dengan akun migrasi yang memiliki hak DDL pada skema tersebut saat ada versi Flyway baru. Aplikasi tetap memakai `DB_USERNAME` dan `DB_PASSWORD` untuk query bisnis. Setelah migrasi selesai, akun DML bisa menjalankan versi skema yang sama tanpa kredensial migrasi.

   **Docker Compose.** Atur `DB_PORT=3307` dan isi juga `MYSQL_ROOT_PASSWORD` di `.env`. Jalankan `docker compose up -d --wait`. Volume `mysql_data` menyimpan data dan port MySQL hanya terikat ke loopback.

4. Jalankan perintah dari folder proyek.

   ```powershell
   .\scripts\dev.ps1 -Task Info
   .\scripts\dev.ps1 -Task Package
   .\scripts\dev.ps1 -Task VerifyDatabase
   .\scripts\dev.ps1 -Task Run
   ```

   Buka [http://127.0.0.1:8080/](http://127.0.0.1:8080/). Pakai port dari `SERVER_PORT` jika konfigurasi berbeda. Hentikan proses yang dijalankan dari terminal dengan Ctrl+C.

Flyway membuat tabel bisnis dan memutakhirkan skema. `V101` menambah pemeriksaan dan tindak lanjut, `V103`–`V104` memindahkan penyimpanan foto ke database, `V105` menambah kolom `password_hash`, dan `V106` mengganti nama kolom `kontak` menjadi `email` pada tabel `pengguna`. Aplikasi juga memuat `db/demo/V100__data_demo_layar.sql` dengan 248 laporan dan 12 petugas. Tes H2 memakai skema dari `db/migration` dan fixture dari `src/test/resources/db/test`. Hibernate memvalidasi skema saat startup. Aplikasi lokal terikat ke `127.0.0.1`.

### Data presentasi di Laragon

Jalankan aplikasi dari direktori proyek tanpa profil `test`. Aplikasi membaca `.env` lokal. Gunakan `DB_HOST`, `DB_PORT`, dan `DB_NAME` yang sama pada setiap instalasi yang perlu melihat data yang sama.

Untuk skema presentasi terpisah, atur `FLYWAY_LOCATIONS=classpath:db/migration` sebelum startup pertama. Setelah Flyway selesai, jalankan [isi-demo-laragon.sql](scripts/isi-demo-laragon.sql) pada skema tersebut. SQL menambahkan laporan contoh untuk Nadia, Rizky, dan Alya. Menjalankannya kembali mempertahankan progres laporan yang sudah ada.

## Masuk dan urutan presentasi

Buka [UM Peduli](http://127.0.0.1:8080/), klik **Laporkan kerusakan**, lalu isi **email** dan **kata sandi**. Mahasiswa baru memilih **Daftar akun** dan membuat kata sandi 12–128 karakter. Admin mengisi kata sandi awal saat menambah petugas.

| Peran | Email presentasi | Catatan |
| --- | --- | --- |
| Civitas | `nadia@example.invalid` | 8 laporan contoh dengan berbagai status |
| Petugas | `budi.santoso@example.invalid` | PTG-001, Kelistrikan & AC, 2 tugas aktif |
| Admin | `admin@example.invalid` | Administrator UM |

### Aktifkan akun yang sudah ada

Akun lama dan akun presentasi memerlukan kata sandi awal. Isi dua pengaturan opsional ini di `.env` yang diabaikan Git, lalu jalankan aplikasi.

```dotenv
UMPEDULI_AKUN_AWAL_EMAIL=admin@example.invalid
UMPEDULI_AKUN_AWAL_PASSWORD=CHANGE_ME
```

Ganti `CHANGE_ME` dengan kata sandi unik 12–128 karakter. Setelah akun bisa masuk, hapus kedua baris dari `.env` dan gunakan terminal baru saat menjalankan aplikasi lagi. Untuk mengaktifkan akun lain, isi pasangan pengaturan dengan email akun tersebut dan kata sandinya sendiri, lalu mulai ulang aplikasi. Inisialisasi hanya mengisi hash yang masih kosong. NIM tetap tersimpan sebagai data mahasiswa.

### Skenario presentasi

| Langkah | Masuk sebagai | Aksi |
| --- | --- | --- |
| 1 | `nadia@example.invalid` | **Buat Laporan**. Pilih lokasi dan isi deskripsi. Foto bukti opsional, JPG/PNG maksimal 5 MB. |
| 2 | `admin@example.invalid` | Buka laporan, cek kelengkapannya, lalu klik **Verifikasi laporan**. Pilih petugas saat verifikasi atau kemudian di antrean **Menunggu Penugasan**. |
| 3 | `budi.santoso@example.invalid` | Buka tugas dan klik **Simpan Pemeriksaan** setelah mencatat bahaya, gangguan, dan jumlah unit rusak. Sistem menentukan prioritas dan alasannya. |
| 4 | `budi.santoso@example.invalid` | Pilih **Lanjutkan Perbaikan**, atau **Ajukan Tindak Lanjut** dengan alasan dan kebutuhan. Admin membuka antrean tindak lanjut untuk meneruskan atau mengalihkan tugas. |
| 5 | Petugas yang ditugaskan | Tambahkan catatan dan foto hasil, lalu klik **Tandai Selesai**. Mahasiswa melihat perkembangan dan bukti di **Laporan Saya**. |

Satu kasus tetap memiliki satu tugas. Pengalihan mengganti petugas pada tugas tersebut dan menyimpan pemeriksaan serta keputusan terakhir. Kasus aktif berprioritas Kritis terlihat pada dashboard admin.

Penggabungan laporan berdasarkan fasilitas dan jenis kerusakan tetap tersedia untuk alur berbasis katalog. Form berbasis lokasi saat ini membuat satu kasus per laporan. Penggabungan laporan dari form tersebut merupakan pengembangan terpisah.

Menu akun di kanan atas berisi **Masuk dengan akun lain** dan **Keluar**. Membuka ruang kerja peran lain menampilkan halaman 403. Membuka ruang kerja tanpa masuk mengarah ke `/login`, lalu kembali ke halaman semula setelah masuk.

### Autentikasi

`Pengguna.passwordHash` menyimpan hash PBKDF2 dengan salt acak. Peran berasal dari akun terdaftar. Login tetap memakai proteksi CSRF, rotasi ID sesi, dan pembatasan percobaan per IP. Pendaftaran mahasiswa memeriksa format email. Verifikasi kepemilikan identitas kampus memerlukan integrasi terpisah.

## Dokumentasi

- [Alur fitur dan route](docs/FEATURES.md)
- [Arsitektur, transaksi, dan basis data](docs/ARCHITECTURE.md)
- [Penerapan 10 kelas OOP dan satu interface](docs/OOP_IMPLEMENTATION.md)
- [Sistem desain: token, tipografi, komponen](docs/DESIGN_SYSTEM.md)
- [Pemetaan desain dari ZIP](docs/FIGMA_IMPLEMENTATION.md)
- [Analisis redesain relate.so](ANALISIS.md) dan [laporan akhir redesain](docs/redesain/LAPORAN.md)
- [Hasil pengujian](docs/TEST_RESULTS.md)
