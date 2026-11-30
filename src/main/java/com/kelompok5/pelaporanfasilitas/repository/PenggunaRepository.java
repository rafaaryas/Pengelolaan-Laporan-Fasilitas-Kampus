package com.kelompok5.pelaporanfasilitas.repository;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import com.kelompok5.pelaporanfasilitas.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface PenggunaRepository extends JpaRepository<Pengguna, Long> {
    @Query("select m from Mahasiswa m order by m.id")
    List<Mahasiswa> mahasiswaDemo();

    @Query("select p from Petugas p order by p.nama, p.id")
    List<Petugas> petugasDemo();

    @Query("select a from Admin a order by a.id")
    List<Admin> adminDemo();

    @Query("select p from Pengguna p where lower(p.email) = lower(:email)")
    Optional<Pengguna> cariEmail(String email);

    @Transactional
    @Modifying
    @Query("update Pengguna p set p.passwordHash = :hash where p.id = :id and p.passwordHash is null")
    int isiPasswordAwal(long id, String hash);

    @Query("select count(p) from Petugas p")
    long jumlahPetugas();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Petugas p where p.id = :id")
    Optional<Petugas> kunciPetugas(long id);
}
