# CatatUang — Pemburu Hemat

Pencatat keuangan otomatis dari notifikasi, bertema petualangan dengan maskot kucing penjelajah dan warna maroon lembut.

Aplikasi Android (min. Android 7) yang:
- **Membaca notifikasi** m-banking & e-wallet (BCA, BRI, Mandiri, BNI, BSI, CIMB, Permata, Jago, SeaBank, blu, Jenius, BTN, GoPay, DANA, OVO, ShopeePay, LinkAja, Flip, dll, juga SMS banking), lalu mencatat nominal, masuk/keluar, merchant, dan menebak kategorinya.
- **Pop-up** setiap ada transaksi: tombol *Oke / Ubah kategori / Bukan transaksi*, dan opsional jendela pop-up di atas aplikasi lain.
- **Pengingat cash harian** di jam yang bisa diatur (bisa lebih dari satu), plus batas pengeluaran cash per hari.
- Ringkasan harian/bulanan, grafik 7 hari, diagram donat per kategori & per sumber dana, ekspor CSV.
- **Gamifikasi**: XP, level (Pemburu Pemula → Legenda), streak catat cash, misi harian, dan koleksi lencana.
- **Catat cash cepat**: keypad besar dengan tombol +5rb / +10rb / +20rb / +50rb.
- Top up (bank → e-wallet) otomatis ditandai "Pindah Dana" supaya tidak dihitung dua kali.
- Semua data hanya tersimpan di HP.

## Cara mendapatkan APK (lewat GitHub, gratis)
1. Buat repository baru di GitHub (boleh private), misalnya `CatatUang`.
2. Upload semua isi folder ini ke repository tersebut (termasuk folder `.github`).
   Di web GitHub: **Add file → Upload files**, lalu seret semua isi folder.
   Folder `.github` kadang tersembunyi di Windows/Mac, jadi pastikan ikut terunggah.
3. Buka tab **Actions** dan tunggu "Build APK" selesai (±3–5 menit, centang hijau).
4. Buka tab **Releases → CatatUang (build …)**, lalu unduh `CatatUang.apk` langsung dari HP.

Alternatif: buka folder ini di **Android Studio**, lalu jalankan *Build → Build APK(s)*.

## Setelah dipasang
1. Buka CatatUang, lalu ketuk **Aktifkan akses notifikasi** dan nyalakan CatatUang.
   - Kalau tombolnya abu-abu atau muncul tulisan "Setelan terbatas" (Android 13+): buka **Info aplikasi → menu ⋮ → Izinkan setelan terbatas**, lalu ulangi.
2. Izinkan CatatUang menampilkan notifikasi.
3. Matikan optimasi baterai untuk CatatUang. Di Xiaomi/Oppo/Vivo/Realme, aktifkan juga **Autostart**.
4. Atur jam pengingat cash (default 21:00) dan batas cash harian.
5. Coba fitur **Coba tampilkan pop-up contoh** dan **Uji pembaca notifikasi**.

Kalau ada notifikasi bank yang tidak terbaca, notifikasinya muncul di Pengaturan → *Notifikasi yang belum terbaca* dan bisa dicatat manual. Kirim contoh teksnya supaya pembacanya bisa diperbaiki.

## Struktur kode
- `Parser.java`: membaca nominal, jenis, dan merchant dari teks notifikasi
- `Finance.java`: daftar aplikasi bank/e-wallet, kategori, dan tebakan kategori
- `NotifListener.java`: layanan pembaca notifikasi
- `Notifier.java`: pop-up, pengingat, batas harian, dan jadwal alarm
- `PopupActivity.java`: lembar pop-up untuk cek, ubah, atau catat transaksi
- `MainActivity.java`: Beranda, Jurnal, Lencana, dan Atur
- `CashActivity.java`: keypad catat cash
- `Game.java`: XP, level, streak, misi, dan lencana
- `Ui.java`: palet warna, font, dan komponen tampilan
- `Db.java`: SQLite, deteksi duplikat, dan pindah dana

## Lisensi font
Fredoka dan Nunito (SIL Open Font License), lihat `app/src/main/assets/fonts/`.
