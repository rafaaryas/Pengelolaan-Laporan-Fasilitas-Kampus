package com.kelompok5.pelaporanfasilitas;

import java.time.Clock;
import com.kelompok5.pelaporanfasilitas.model.Mahasiswa;
import com.kelompok5.pelaporanfasilitas.repository.PenggunaRepository;
import com.kelompok5.pelaporanfasilitas.security.AkunMasuk.Peran;
import com.kelompok5.pelaporanfasilitas.security.PembatasPercobaanMasuk;
import com.kelompok5.pelaporanfasilitas.security.PenentuPeran;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static com.kelompok5.pelaporanfasilitas.Masuk.PASSWORD_FIXTURE;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoginTest {
    @Autowired private MockMvc mvc;
    @Autowired private PenggunaRepository pengguna;
    @Autowired private PenentuPeran penentu;

    @ParameterizedTest
    @CsvSource({
            "admin@example.invalid, ADMIN, /admin",
            "'  DIMAS@Example.Invalid ', PETUGAS, /petugas",
            "andi@example.invalid, MAHASISWA, /mahasiswa",
            "budi@example.invalid, MAHASISWA, /mahasiswa"})
    void peranDitentukanDariDataPengguna(String email, Peran peran, String beranda) throws Exception {
        var sesi = new MockHttpSession();
        mvc.perform(post("/login").session(sesi).with(csrf()).param("email", email).param("password", PASSWORD_FIXTURE))
                .andExpect(status().isOk()).andExpect(view().name("masuk-berhasil"))
                .andExpect(model().attribute("tujuan", beranda))
                .andExpect(content().string(containsString("Masuk sebagai")));
        assertEquals(peran, Masuk.akun(sesi).peran());
        mvc.perform(get(beranda).session(sesi)).andExpect(status().isOk());
    }

    @Test
    void nimTerdaftarDitolakUntukMasukDanDaftar() throws Exception {
        var andi = assertInstanceOf(Mahasiswa.class, pengguna.cariEmail("andi@example.invalid").orElseThrow());
        assertEquals("240535600101", andi.getNim());
        mvc.perform(post("/login").with(csrf()).param("email", andi.getNim()).param("password", PASSWORD_FIXTURE))
                .andExpect(status().is(422)).andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_CONTEXT"));
        long sebelum = pengguna.count();
        mvc.perform(post("/daftar").with(csrf()).param("email", "240535699999")
                        .param("password", PASSWORD_FIXTURE).param("konfirmasiPassword", PASSWORD_FIXTURE))
                .andExpect(status().is(422)).andExpect(content().string(containsString("Gunakan email yang valid")));
        assertEquals(sebelum, pengguna.count());
        assertEquals(andi.getId(), Masuk.akun(Masuk.sebagai(mvc, andi.getEmail())).id());
    }

    @Test
    void emailBerdomainAdminTanpaDataTetapMenjadiMahasiswaBaru() throws Exception {
        long sebelum = pengguna.count();
        var sesi = Masuk.daftarSebagaiMahasiswa(mvc, "yy@admin.com");
        var akun = Masuk.akun(sesi);
        assertEquals(Peran.MAHASISWA, akun.peran());
        assertEquals(sebelum + 1, pengguna.count());
        assertInstanceOf(Mahasiswa.class, pengguna.findById(akun.id()).orElseThrow());
        mvc.perform(get("/admin").session(sesi)).andExpect(status().isForbidden()).andExpect(forwardedUrl("/akses-ditolak"));
        mvc.perform(get("/petugas").session(Masuk.daftarSebagaiMahasiswa(mvc, "aa@petugas.com"))).andExpect(status().isForbidden());
    }

    @Test
    void akunMahasiswaBaruBisaMelaporDanHanyaMelihatMiliknya() throws Exception {
        var baru = Masuk.daftarSebagaiMahasiswa(mvc, "rafa.arya@students.um.ac.id");
        assertEquals("Rafa Arya", Masuk.akun(baru).nama());
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F'};
        var foto = new MockMultipartFile("foto", "kursi.jpg", "image/jpeg", jpeg);
        var palsu = new MockMultipartFile("foto", "kursi.jpg", "image/jpeg", "bukan gambar".getBytes());
        mvc.perform(multipart("/mahasiswa/laporan").file(palsu).session(baru).with(csrf())
                        .param("mahasiswaId", Masuk.akun(baru).id() + "").param("fakultas", "Teknik").param("gedung", "B13")
                        .param("lantai", "2").param("deskripsi", "Sandaran kursi baris depan patah."))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Foto maksimal 5 MB, format JPG atau PNG.")));
        var hasil = mvc.perform(multipart("/mahasiswa/laporan").file(foto).session(baru).with(csrf())
                        .param("mahasiswaId", Masuk.akun(baru).id() + "").param("fakultas", "Teknik").param("gedung", "B13")
                        .param("lantai", "2").param("ruang", "204").param("deskripsi", "Sandaran kursi baris depan patah."))
                .andExpect(status().is3xxRedirection()).andReturn();
        String detail = hasil.getResponse().getRedirectedUrl();
        mvc.perform(get(detail).session(baru)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Sandaran kursi baris depan patah.")));
        mvc.perform(get("/mahasiswa/laporan").session(baru)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Sandaran kursi baris depan patah")))
                .andExpect(content().string(containsString("Teknik · B13 · Lantai 2")));
        mvc.perform(get(detail).session(Masuk.sebagai(mvc, "budi@example.invalid"))).andExpect(status().isNotFound());
        String idLaporan = detail.substring(detail.lastIndexOf('/') + 1);
        mvc.perform(get("/berkas/bukti/" + idLaporan).session(baru)).andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"));
        mvc.perform(get("/berkas/bukti/" + idLaporan).session(Masuk.sebagai(mvc, "budi@example.invalid"))).andExpect(status().isNotFound());
        mvc.perform(get("/berkas/bukti/" + idLaporan)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/berkas/bukti/" + idLaporan).session(Masuk.sebagai(mvc, "admin@example.invalid"))).andExpect(status().isOk());
    }

    @Test
    void akunBaruMasukDenganEmailDanPunyaHashUnik() throws Exception {
        var sesi = Masuk.daftarSebagaiMahasiswa(mvc, "mahasiswa-baru@example.invalid");
        var mahasiswa = assertInstanceOf(Mahasiswa.class, pengguna.findById(Masuk.akun(sesi).id()).orElseThrow());
        assertEquals("mahasiswa-baru@example.invalid", mahasiswa.getEmail());
        assertEquals(mahasiswa.getEmail(), Masuk.akun(sesi).email());
        assertEquals(mahasiswa.getId(), Masuk.akun(Masuk.sebagai(mvc, "  MAHASISWA-BARU@example.invalid ")).id());
        assertNotNull(mahasiswa.getPasswordHash());
        assertNotEquals(PASSWORD_FIXTURE, mahasiswa.getPasswordHash());
        assertNotEquals(pengguna.cariEmail("andi@example.invalid").orElseThrow().getPasswordHash(), mahasiswa.getPasswordHash());
    }

    @Test
    void kredensialTidakSahTidakMembuatSesiAtauAkun() throws Exception {
        long sebelum = pengguna.count();
        for (String email : new String[]{"admin@example.invalid", "akun-baru@example.invalid", "raka@example.invalid"}) {
            mvc.perform(post("/login").with(csrf()).param("email", email).param("password", "salah-untuk-tes"))
                    .andExpect(status().is(422)).andExpect(view().name("login"))
                    .andExpect(content().string(containsString("Email atau kata sandi tidak sesuai.")))
                    .andExpect(content().string(not(containsString("salah-untuk-tes"))))
                    .andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_CONTEXT"));
        }
        mvc.perform(post("/login").with(csrf()).param("email", "admin@example.invalid"))
                .andExpect(status().is(422)).andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_CONTEXT"));
        assertEquals(sebelum, pengguna.count());
    }

    @Test
    void pendaftaranButuhKonfirmasiDanTidakMengambilAlihAkunLama() throws Exception {
        mvc.perform(get("/daftar")).andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/daftar\"")))
                .andExpect(content().string(containsString("name=\"konfirmasiPassword\"")));
        mvc.perform(post("/daftar").param("email", "baru@example.invalid")).andExpect(status().isForbidden());
        mvc.perform(post("/daftar").with(csrf()).param("email", "baru@example.invalid")
                        .param("password", PASSWORD_FIXTURE).param("konfirmasiPassword", "konfirmasi-tes-berbeda"))
                .andExpect(status().is(422)).andExpect(content().string(containsString("Konfirmasi kata sandi harus sama.")));
        mvc.perform(post("/daftar").with(csrf()).param("email", "baru@example.invalid")
                        .param("password", "pendek").param("konfirmasiPassword", "pendek"))
                .andExpect(status().is(422)).andExpect(content().string(containsString("12 sampai 128 karakter")));
        assertTrue(pengguna.cariEmail("baru@example.invalid").isEmpty());
        mvc.perform(post("/daftar").with(csrf()).param("email", "raka@example.invalid")
                        .param("password", PASSWORD_FIXTURE).param("konfirmasiPassword", PASSWORD_FIXTURE))
                .andExpect(status().is(422)).andExpect(content().string(containsString("Email sudah terdaftar.")));
        assertNull(pengguna.cariEmail("raka@example.invalid").orElseThrow().getPasswordHash());
    }

    @Test
    void aktivasiAwalMempertahankanAkunDanHashPadaStartupBerikutnya() throws Exception {
        var sinta = pengguna.cariEmail("sinta@example.invalid").orElseThrow();
        assertNotNull(sinta.getPasswordHash());
        penentu.siapkanPasswordAwal("sinta@example.invalid", "nilai-tes-yang-berbeda");
        assertEquals(sinta.getPasswordHash(), pengguna.cariEmail("sinta@example.invalid").orElseThrow().getPasswordHash());
        assertEquals(sinta.getId(), Masuk.akun(Masuk.sebagai(mvc, "sinta@example.invalid")).id());
    }

    @Test
    void petugasBaruMasukDenganKataSandiYangDiisiAdmin() throws Exception {
        var admin = Masuk.sebagai(mvc, "admin@example.invalid");
        mvc.perform(post("/admin/petugas").session(admin).with(csrf()).param("nama", "Petugas Tes")
                        .param("email", "petugas-baru@example.invalid").param("bidang", "PERABOT"))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("kesalahan"));
        assertTrue(pengguna.cariEmail("petugas-baru@example.invalid").isEmpty());
        mvc.perform(post("/admin/petugas").session(admin).with(csrf()).param("nama", "Petugas Tes")
                        .param("email", "petugas-baru@example.invalid").param("bidang", "PERABOT").param("password", PASSWORD_FIXTURE))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("sukses"));
        assertEquals(Peran.PETUGAS, Masuk.akun(Masuk.sebagai(mvc, "petugas-baru@example.invalid")).peran());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "bukan-email", "12345", "1234567890123", "andi@", "<script>@x.id"})
    void masukanTidakValidMenampilkanPesanDanMempertahankanIsian(String email) throws Exception {
        mvc.perform(post("/login").with(csrf()).param("email", email))
                .andExpect(status().is(422)).andExpect(view().name("login"))
                .andExpect(model().attributeExists("kesalahan"))
                .andExpect(content().string(containsString("aria-invalid=\"true\"")));
        mvc.perform(post("/login").with(csrf()).param("email", "bukan-email"))
                .andExpect(content().string(containsString("value=\"bukan-email\"")))
                .andExpect(content().string(containsString("Gunakan email yang valid")));
    }

    @Test
    void formLoginMembutuhkanCsrf() throws Exception {
        mvc.perform(post("/login").param("email", "admin@example.invalid")).andExpect(status().isForbidden());
    }

    @Test
    void sesiDigantiSetelahMasuk() throws Exception {
        var sesi = new MockHttpSession();
        String sebelum = sesi.getId();
        // Tiru browser yang mengirim cookie JSESSIONID milik sesi tersebut.
        var hasil = mvc.perform(post("/login").session(sesi).with(csrf()).param("email", "admin@example.invalid")
                        .param("password", PASSWORD_FIXTURE)
                        .with(r -> { r.setRequestedSessionId(sebelum); r.setRequestedSessionIdValid(true); r.setRequestedSessionIdFromCookie(true); return r; }))
                .andExpect(status().isOk()).andReturn();
        assertNotEquals(sebelum, hasil.getRequest().getSession(false).getId());
    }

    @Test
    void penggunaYangSudahMasukDiarahkanDariHalamanLogin() throws Exception {
        mvc.perform(get("/login").session(Masuk.sebagai(mvc, "dimas@example.invalid")))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/petugas"));
    }

    @Test
    void ruangKerjaLainDitolakDenganHalaman403() throws Exception {
        var mahasiswa = Masuk.sebagai(mvc, "andi@example.invalid");
        mvc.perform(get("/admin/kasus").session(mahasiswa)).andExpect(status().isForbidden()).andExpect(forwardedUrl("/akses-ditolak"));
        mvc.perform(get("/akses-ditolak").session(mahasiswa)).andExpect(status().isForbidden())
                .andExpect(content().string(containsString("bukan untuk ruang kerja Anda")))
                .andExpect(content().string(containsString("href=\"/mahasiswa\"")));
        var admin = Masuk.sebagai(mvc, "admin@example.invalid");
        mvc.perform(get("/petugas/tugas").session(admin)).andExpect(status().isForbidden());
        mvc.perform(post("/admin/kasus/1/penugasan").session(Masuk.sebagai(mvc, "dimas@example.invalid")).with(csrf())
                .param("petugasId", "5")).andExpect(status().isForbidden());
    }

    @Test
    void kembaliKeTujuanSemulaSetelahMasuk() throws Exception {
        var sesi = new MockHttpSession();
        mvc.perform(get("/admin/kasus?status=SELESAI").session(sesi)).andExpect(status().is3xxRedirection());
        mvc.perform(post("/login").session(sesi).with(csrf()).param("email", "admin@example.invalid").param("password", PASSWORD_FIXTURE))
                .andExpect(model().attribute("tujuan", "/admin/kasus?status=SELESAI"));

        var lain = new MockHttpSession();
        mvc.perform(get("/admin/kasus").session(lain)).andExpect(status().is3xxRedirection());
        mvc.perform(post("/login").session(lain).with(csrf()).param("email", "andi@example.invalid").param("password", PASSWORD_FIXTURE))
                .andExpect(model().attribute("tujuan", "/mahasiswa"));
    }

    @Test
    void keluarMenghapusSesi() throws Exception {
        var sesi = Masuk.sebagai(mvc, "admin@example.invalid");
        mvc.perform(post("/logout").session(sesi)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(sesi).with(csrf()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/?keluar"));
        assertTrue(sesi.isInvalid());
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/?keluar")).andExpect(content().string(containsString("Anda sudah keluar")));
    }

    @Test
    void pembatasMenolakPercobaanBerlebih() {
        var pembatas = new PembatasPercobaanMasuk(3, 5, Clock.systemUTC());
        assertTrue(pembatas.izinkan("10.0.0.1"));
        assertTrue(pembatas.izinkan("10.0.0.1"));
        assertTrue(pembatas.izinkan("10.0.0.1"));
        assertFalse(pembatas.izinkan("10.0.0.1"));
        assertTrue(pembatas.izinkan("10.0.0.2"));
    }
}
