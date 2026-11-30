-- Hash PBKDF2 untuk kata sandi fixture di Masuk.java. Data ini hanya dimuat di profil test.
UPDATE pengguna
SET password_hash = '48e0066511095b4abd786532cbf977c49b3f4e86805f240134c8066d51b765a908d1f9fb80f461d1d162ab88a0388db9'
WHERE email IN ('andi@example.invalid', 'budi@example.invalid', 'admin@example.invalid', 'dimas@example.invalid', 'agus@example.invalid');
