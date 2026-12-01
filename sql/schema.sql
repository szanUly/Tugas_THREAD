CREATE DATABASE IF NOT EXISTS keuangan_db;
USE keuangan_db;

CREATE TABLE dompet (
    id     INT AUTO_INCREMENT PRIMARY KEY,
    nama   VARCHAR(50) NOT NULL,
    saldo  DECIMAL(15,2) NOT NULL DEFAULT 0
);

CREATE TABLE kategori (
    id    INT AUTO_INCREMENT PRIMARY KEY,
    nama  VARCHAR(50) NOT NULL,
    tipe  ENUM('PEMASUKAN','PENGELUARAN') NOT NULL
);

CREATE TABLE transaksi (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    dompet_id   INT NOT NULL,
    kategori_id INT NOT NULL,
    jumlah      DECIMAL(15,2) NOT NULL,
    keterangan  VARCHAR(100),
    tanggal     DATE NOT NULL,
    FOREIGN KEY (dompet_id)   REFERENCES dompet(id),
    FOREIGN KEY (kategori_id) REFERENCES kategori(id)
);

-- Data awal
INSERT INTO dompet (nama, saldo) VALUES ('Tunai', 500000), ('Rekening', 1000000);
INSERT INTO kategori (nama, tipe) VALUES
 ('Uang Saku','PEMASUKAN'), ('Gaji','PEMASUKAN'),
 ('Makan','PENGELUARAN'), ('Transport','PENGELUARAN'), ('Transfer','PENGELUARAN'),
 ('Transfer Masuk','PEMASUKAN');