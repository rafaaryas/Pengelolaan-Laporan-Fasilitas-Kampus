package com.kelompok5.pelaporanfasilitas.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "peran")
public abstract class Pengguna {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String nama;
    @Column(nullable = false, length = 150)
    private String email;
    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    protected Pengguna() {}

    protected Pengguna(String nama, String email, String passwordHash) {
        this.nama = nama;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public Long getId() { return id; }
    public String getNama() { return nama; }
    public String getEmail() { return email; }
    @JsonIgnore
    public String getPasswordHash() { return passwordHash; }
    public abstract boolean bolehMelakukan(Aksi aksi);
}
