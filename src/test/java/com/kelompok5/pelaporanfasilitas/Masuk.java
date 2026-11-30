package com.kelompok5.pelaporanfasilitas;

import com.kelompok5.pelaporanfasilitas.security.AkunMasuk;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Bantuan tes: masuk lewat form /login yang sebenarnya, lalu pakai sesi yang sama. */
final class Masuk {
    static final String PASSWORD_FIXTURE = "khusus-fixture-tes-27";

    private Masuk() {}

    static MockHttpSession sebagai(MockMvc mvc, String email) throws Exception {
        return lanjut(mvc, new MockHttpSession(), email);
    }

    static MockHttpSession lanjut(MockMvc mvc, MockHttpSession sesi, String email) throws Exception {
        mvc.perform(post("/login").session(sesi).with(csrf()).param("email", email).param("password", PASSWORD_FIXTURE))
                .andExpect(status().isOk()).andExpect(view().name("masuk-berhasil"));
        return sesi;
    }

    static MockHttpSession daftarSebagaiMahasiswa(MockMvc mvc, String email) throws Exception {
        mvc.perform(post("/daftar").with(csrf()).param("email", email)
                        .param("password", PASSWORD_FIXTURE).param("konfirmasiPassword", PASSWORD_FIXTURE))
                .andExpect(status().is3xxRedirection());
        return sebagai(mvc, email);
    }

    static AkunMasuk akun(MockHttpSession sesi) {
        var konteks = (SecurityContext) sesi.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        return (AkunMasuk) konteks.getAuthentication().getPrincipal();
    }
}
