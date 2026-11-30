package com.kelompok5.pelaporanfasilitas.config;

import java.time.Clock;
import java.time.ZoneId;
import com.kelompok5.pelaporanfasilitas.security.PenentuPeran;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LocalDemoUsersConfig {
    @Bean
    Clock jamKampus() {
        return Clock.system(ZoneId.of("Asia/Jakarta"));
    }

    @Bean
    ApplicationRunner passwordAwal(PenentuPeran penentu,
                                   @Value("${UMPEDULI_AKUN_AWAL_EMAIL:}") String email,
                                   @Value("${UMPEDULI_AKUN_AWAL_PASSWORD:}") String password) {
        return args -> {
            if (email.isEmpty() && password.isEmpty()) return;
            if (email.isBlank() || password.isBlank()) {
                throw new IllegalStateException("Isi UMPEDULI_AKUN_AWAL_EMAIL dan UMPEDULI_AKUN_AWAL_PASSWORD untuk aktivasi akun.");
            }
            penentu.siapkanPasswordAwal(email, password);
        };
    }
}
