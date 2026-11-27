# Catatan Keuangan Pribadi

Aplikasi desktop berbasis **Java Swing** untuk mencatat pemasukan dan pengeluaran pribadi, dengan penyimpanan data pada **MySQL (XAMPP)**. Proyek ini dibuat sebagai latihan/case study materi **Thread (Java Concurrency)** dan **Database** pada mata kuliah Pemrograman Berorientasi Objek, Program Studi Teknik Informatika, Universitas Mataram.

| | |
|---|---|
| **Nama** | Sri Zulaini Ulya |
| **NIM** | F1D02410096 |
| **Mata kuliah** | Pemrograman Berorientasi Objek |

---

## Daftar Isi

1. [Deskripsi Singkat](#1-deskripsi-singkat)
2. [Fitur](#2-fitur)
3. [Teknologi yang Digunakan](#3-teknologi-yang-digunakan)
4. [Pemenuhan Ketentuan Tugas](#4-pemenuhan-ketentuan-tugas)
5. [Struktur Project](#5-struktur-project)
6. [Rancangan Database](#6-rancangan-database)
7. [Cara Menjalankan](#7-cara-menjalankan)
8. [Penjelasan Implementasi](#8-penjelasan-implementasi)
9. [Hasil Pengujian (Screenshot)](#9-hasil-pengujian-screenshot)
10. [Kesimpulan](#10-kesimpulan)

---

## 1. Deskripsi Singkat

Aplikasi ini memungkinkan pengguna mengelola catatan keuangan pada beberapa dompet (misalnya Tunai dan Rekening). Setiap transaksi pemasukan atau pengeluaran otomatis memperbarui saldo dompet terkait, dan pengguna dapat memindahkan dana antar dompet melalui fitur transfer.

Seluruh akses database dijalankan pada **thread terpisah** agar antarmuka tidak membeku, sedangkan pembaruan tampilan dikembalikan ke **Event Dispatch Thread (EDT)** menggunakan `SwingUtilities.invokeLater`. Operasi yang melibatkan lebih dari satu perubahan data (simpan transaksi beserta penyesuaian saldo, serta transfer antar dompet) dibungkus dalam **transaksi database** sehingga berhasil seluruhnya atau dibatalkan seluruhnya.

## 2. Fitur

- **CRUD transaksi**: tambah, lihat, ubah, dan hapus transaksi keuangan.
- **Saldo otomatis**: saldo dompet diperbarui sesuai jenis transaksi (pemasukan menambah, pengeluaran mengurangi); perubahan dan penghapusan transaksi mengembalikan efek lama dengan benar.
- **Transfer antar dompet**: satu operasi atomik yang mencatat dua transaksi (keluar dan masuk) serta memperbarui dua saldo.
- **Perlindungan saldo**: transaksi yang membuat saldo negatif ditolak dan seluruh perubahannya dibatalkan (*rollback*).
- **GUI responsif**: tombol dinonaktifkan dan label status menampilkan "Saving…" selama proses berjalan di latar belakang.
- **Validasi input**: jumlah harus angka positif dan tanggal berformat `yyyy-MM-dd`.

## 3. Teknologi yang Digunakan

| Komponen | Keterangan |
|---|---|
| Bahasa | Java (JDK 17 atau lebih baru) |
| Antarmuka | Java Swing (`JFrame`, `JTable`, `JComboBox`, `JOptionPane`) |
| Database | MySQL/MariaDB melalui XAMPP |
| Driver | MySQL Connector/J (JDBC) |
| Konkurensi | `ExecutorService` (`java.util.concurrent`) dan `SwingUtilities.invokeLater` |
| Editor | Visual Studio Code dengan Extension Pack for Java |

## 4. Pemenuhan Ketentuan Tugas

| Ketentuan tugas | Implementasi | Lokasi |
|---|---|---|
| Menggunakan SQL Connector `.jar` yang ditambahkan ke project (Referenced Libraries) | `mysql-connector-j-x.x.x.jar` pada folder `lib/` dan terdaftar di Referenced Libraries | `lib/` |
| CRUD dengan DAO (connection, `PreparedStatement`, transaction, `ResultSet`) | `DBConnection`, `TransaksiDAO`, `DompetDAO`, `KategoriDAO` | `src/db/`, `src/dao/` |
| Pola: DB di thread, lalu `invokeLater`, lalu UI/GUI | Method `jalankan(...)` pada `MainFrame` | `src/ui/MainFrame.java` |
| GUI dan thread: klik, disable tombol, label "Saving…" | Method `setSibuk(true, "Saving…")` dipanggil sebelum tugas dikirim ke thread | `src/ui/MainFrame.java` |

## 5. Struktur Project

```
KeuanganPribadi/
├── lib/
│   └── mysql-connector-j-x.x.x.jar      # driver JDBC
├── sql/
│   └── schema.sql                       # skrip pembuatan database, tabel, dan data awal
├── screenshots/                         # tangkapan layar untuk README (01.png s.d. 10.png)
├── src/
│   ├── db/
│   │   └── DBConnection.java            # pembuat koneksi ke database
│   ├── model/
│   │   ├── Dompet.java                  # representasi tabel dompet
│   │   ├── Kategori.java                # representasi tabel kategori
│   │   └── Transaksi.java               # representasi tabel transaksi
│   ├── dao/
│   │   ├── DompetDAO.java               # pembacaan data dompet
│   │   ├── KategoriDAO.java             # pembacaan data kategori
│   │   └── TransaksiDAO.java            # CRUD, transaksi database, dan transfer
│   ├── ui/
│   │   └── MainFrame.java               # GUI Swing dan pengelolaan thread
│   └── Main.java                        # titik masuk aplikasi
└── README.md
```

Pemisahan paket mengikuti prinsip *separation of concerns*: lapisan antarmuka (`ui`) tidak menulis SQL secara langsung, melainkan hanya memanggil method pada lapisan akses data (`dao`).

## 6. Rancangan Database

Database `keuangan_db` terdiri dari tiga tabel.

| Tabel | Kolom | Keterangan |
|---|---|---|
| `dompet` | `id` (PK), `nama`, `saldo` | Tempat penyimpanan dana, misalnya Tunai dan Rekening |
| `kategori` | `id` (PK), `nama`, `tipe` (`PEMASUKAN`/`PENGELUARAN`) | Jenis transaksi |
| `transaksi` | `id` (PK), `dompet_id` (FK), `kategori_id` (FK), `jumlah`, `keterangan`, `tanggal` | Catatan keuangan |

Relasi: satu `dompet` memiliki banyak `transaksi`, dan satu `kategori` dipakai oleh banyak `transaksi`. Kolom uang menggunakan tipe `DECIMAL(15,2)` untuk menghindari kesalahan pembulatan bilangan pecahan. Skrip lengkap tersedia pada [`sql/schema.sql`](sql/schema.sql).

Kategori `Transfer` dan `Transfer Masuk` disiapkan khusus agar proses transfer antar dompet tercatat sebagai dua transaksi (keluar dari dompet asal dan masuk ke dompet tujuan).

## 7. Cara Menjalankan

### Prasyarat

- JDK 17 atau lebih baru
- XAMPP (modul **Apache** dan **MySQL**)
- Visual Studio Code dengan **Extension Pack for Java**

### Langkah

1. **Kloning repository**

   ```bash
   git clone <URL-REPOSITORY-INI>
   ```

2. **Jalankan MySQL** melalui XAMPP Control Panel (klik *Start* pada Apache dan MySQL).

3. **Buat database.** Buka `http://localhost/phpmyadmin`, pilih tab **SQL**, tempel isi `sql/schema.sql`, lalu klik **Go**.

4. **Pastikan driver terpasang.** Berkas `mysql-connector-j-x.x.x.jar` sudah tersedia di folder `lib/`. Pada VS Code, buka panel **JAVA PROJECTS**, lalu pada **Referenced Libraries** klik **+** dan pilih berkas jar tersebut (atau tambahkan pengaturan `"java.project.referencedLibraries": ["lib/**/*.jar"]` pada `.vscode/settings.json`).

5. **Sesuaikan konfigurasi koneksi** bila perlu pada `src/db/DBConnection.java`:

   ```java
   private static final String URL = "jdbc:mysql://localhost:3306/keuangan_db?serverTimezone=Asia/Makassar";
   private static final String USER = "root";
   private static final String PASSWORD = "";   // bawaan XAMPP: kosong
   ```

6. **Jalankan aplikasi** dengan membuka `src/Main.java`, lalu klik **Run**.

### Kendala Umum

| Gejala | Penyebab dan solusi |
|---|---|
| `No suitable driver` | Berkas jar belum terdaftar pada Referenced Libraries |
| `Communications link failure` | MySQL pada XAMPP belum dijalankan, atau port 3306 dipakai aplikasi lain |
| `Access denied for user 'root'` | Kata sandi root berbeda; sesuaikan `PASSWORD` |
| `Unknown database 'keuangan_db'` | Skrip `schema.sql` belum dijalankan |

## 8. Penjelasan Implementasi

### 8.1 Koneksi Database (`DBConnection`)

Setiap pemanggilan `getConnection()` menghasilkan koneksi baru yang ditutup oleh pemanggilnya melalui *try-with-resources*. Pendekatan ini disengaja karena satu objek `Connection` tidak aman digunakan bersama oleh banyak thread.

```java
public static Connection getConnection() throws SQLException {
    return DriverManager.getConnection(URL, USER, PASSWORD);
}
```

### 8.2 DAO, `PreparedStatement`, dan `ResultSet`

Seluruh perintah SQL dikumpulkan pada kelas DAO. Parameter diberikan melalui tanda `?` dan `setXxx(...)` sehingga aman dari *SQL injection*. Hasil `SELECT` dibaca baris demi baris melalui `ResultSet`.

```java
String sql = "SELECT t.id, t.dompet_id, t.kategori_id, t.jumlah, t.keterangan, t.tanggal, "
           + "       d.nama AS nama_dompet, k.nama AS nama_kategori, k.tipe "
           + "FROM transaksi t "
           + "JOIN dompet d   ON d.id = t.dompet_id "
           + "JOIN kategori k ON k.id = t.kategori_id "
           + "ORDER BY t.tanggal DESC, t.id DESC";
try (Connection con = DBConnection.getConnection();
     PreparedStatement ps = con.prepareStatement(sql);
     ResultSet rs = ps.executeQuery()) {
    while (rs.next()) {
        list.add(mapRow(rs));
    }
}
```

### 8.3 Transaksi Database (commit dan rollback)

Operasi yang mengubah lebih dari satu data dibungkus oleh method `dalamTransaksi`. Seluruh perintah di dalamnya dijalankan pada koneksi yang sama dengan `autoCommit` dimatikan; bila terjadi kegagalan, `rollback()` membatalkan semua perubahan.

```java
private <T> T dalamTransaksi(Aksi<T> aksi) throws SQLException {
    try (Connection con = DBConnection.getConnection()) {
        con.setAutoCommit(false);
        try {
            T hasil = aksi.jalankan(con);
            con.commit();
            return hasil;
        } catch (SQLException | RuntimeException e) {
            con.rollback();
            throw e;
        }
    }
}
```

Penggunaannya pada fitur transfer antar dompet:

```java
public void transfer(int dariId, int keId, BigDecimal jumlah, LocalDate tanggal) throws SQLException {
    dalamTransaksi(con -> {
        int katKeluar = ambilIdKategori(con, "Transfer");
        int katMasuk  = ambilIdKategori(con, "Transfer Masuk");
        simpanBaris(con, new Transaksi(dariId, katKeluar, jumlah, "Transfer keluar", tanggal));
        simpanBaris(con, new Transaksi(keId,   katMasuk,  jumlah, "Transfer masuk",  tanggal));
        ubahSaldo(con, dariId, "PENGELUARAN", jumlah, 1);
        ubahSaldo(con, keId,   "PEMASUKAN",   jumlah, 1);
        pastikanSaldoCukup(con, dariId);   // jika saldo negatif, seluruhnya di-rollback
        return null;
    });
}
```

Dua baris transaksi dan dua pembaruan saldo diperlakukan sebagai satu kesatuan. Apabila saldo dompet asal tidak mencukupi, `SQLException` dilempar dan tidak ada satu pun perubahan yang tersimpan. Untuk operasi ubah dan hapus, baris transaksi dikunci dengan `SELECT ... FOR UPDATE` agar tidak diubah thread lain pada saat yang sama.

### 8.4 Pola Thread: DB di Thread, lalu `invokeLater`, lalu UI

Akses database dijalankan pada `ExecutorService` bertipe *single thread* sehingga operasi berjalan berurutan dan tidak pernah dijalankan di EDT. Hasilnya dikembalikan ke EDT melalui `SwingUtilities.invokeLater`.

```java
private void jalankan(String pesanProses, String pesanSukses, Callable<Data> kerja) {
    setSibuk(true, pesanProses);                    // (1) EDT: disable tombol + label "Saving…"

    pool.submit(() -> {                             // (2) thread background: akses database
        try {
            Data hasil = kerja.call();
            SwingUtilities.invokeLater(() -> {      // (3) kembali ke EDT: perbarui UI
                tampilkan(hasil);
                setSibuk(false, pesanSukses);
            });
        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> {
                setSibuk(false, "Gagal: " + ex.getMessage());
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Terjadi kesalahan", JOptionPane.ERROR_MESSAGE);
            });
        }
    });
}
```

### 8.5 Alur Klik Tombol Simpan

1. **EDT**: input divalidasi, tombol dinonaktifkan, dan label status berubah menjadi "Saving…".
2. **Thread background**: `TransaksiDAO.insert()` menyimpan transaksi sekaligus memperbarui saldo dalam satu transaksi database, kemudian data terbaru dibaca ulang.
3. **EDT** (`invokeLater`): tabel dan saldo diperbarui, tombol diaktifkan kembali, dan label status berubah menjadi "Data tersimpan".
4. **Jika terjadi kesalahan**: perubahan di-*rollback*, label menampilkan "Gagal", dialog kesalahan muncul, dan tombol diaktifkan kembali.

Alur ini sejalan dengan aturan EDT: pekerjaan yang lambat dikerjakan di luar EDT, dan hanya EDT yang boleh menyentuh komponen Swing.

## 9. Hasil Pengujian (Screenshot)

### 9.1 Persiapan Lingkungan

**Struktur project di VS Code** (folder `lib`, `sql`, `src`, dan Referenced Libraries berisi driver JDBC)

![Struktur project di VS Code](screenshots/01.png)

**Database awal di phpMyAdmin** (database `keuangan_db` beserta tabel `dompet`, `kategori`, dan `transaksi`)

![Database awal di phpMyAdmin](screenshots/02.png)

**Data awal tabel `dompet`**

![Data awal tabel dompet](screenshots/03.png)

### 9.2 Tampilan Awal Aplikasi

Saat aplikasi dijalankan, data dompet, kategori, dan transaksi dimuat melalui thread latar belakang, lalu ditampilkan pada GUI melalui `invokeLater`.

![Tampilan awal GUI](screenshots/04.png)

### 9.3 Create: Menyimpan Transaksi Baru

Klik tombol **Simpan** menonaktifkan tombol, menampilkan label status "Saving…", lalu menyimpan data pada thread latar belakang. Setelah selesai, tabel dan saldo diperbarui melalui `invokeLater`.

**Tampilan GUI setelah menambah data transaksi**

![Tampilan GUI setelah menambah data transaksi](screenshots/05.png)

**Isi tabel `transaksi` setelah simpan data transaksi baru**

![Isi tabel transaksi setelah simpan](screenshots/06.png)

**Isi tabel `dompet` setelah simpan data transaksi baru** (saldo dompet ikut berubah dalam satu transaksi database)

![Isi tabel dompet setelah simpan](screenshots/07.png)

### 9.4 Delete: Menghapus Transaksi

Penghapusan transaksi dilakukan dalam satu transaksi database dan mengembalikan saldo dompet seperti semula.

**Dialog konfirmasi hapus, lalu hasil sesudah dihapus (saldo kembali)**

![Dialog konfirmasi hapus dan hasil sesudah dihapus](screenshots/08.png)

**Isi tabel `transaksi` setelah hapus**

![Isi tabel transaksi setelah hapus](screenshots/09.png)

**Isi tabel `dompet` setelah hapus** (saldo kembali ke kondisi sebelum transaksi)

![Isi tabel dompet setelah hapus](screenshots/10.png)

## 10. Kesimpulan

Proyek ini menunjukkan penerapan konsep thread dan database pada aplikasi Java Swing. Penggunaan DAO memisahkan logika akses data dari antarmuka, `PreparedStatement` menjaga keamanan dan kerapian perintah SQL, serta transaksi database (`commit` dan `rollback`) menjaga konsistensi saldo ketika terjadi kegagalan. Pola eksekusi database pada `ExecutorService` yang dilanjutkan dengan `SwingUtilities.invokeLater` membuat antarmuka tetap responsif tanpa melanggar aturan bahwa hanya EDT yang boleh mengubah komponen Swing.