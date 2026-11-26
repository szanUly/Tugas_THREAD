package model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Transaksi {
    private int id;
    private int dompetId;
    private int kategoriId;
    private BigDecimal jumlah;
    private String keterangan;
    private LocalDate tanggal;

    private String namaDompet;
    private String namaKategori;
    private String tipe;

    public Transaksi(int dompetId, int kategoriId, BigDecimal jumlah,
                     String keterangan, LocalDate tanggal) {
        this.dompetId = dompetId;
        this.kategoriId = kategoriId;
        this.jumlah = jumlah;
        this.keterangan = keterangan;
        this.tanggal = tanggal;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getDompetId() { return dompetId; }
    public int getKategoriId() { return kategoriId; }
    public BigDecimal getJumlah() { return jumlah; }
    public String getKeterangan() { return keterangan; }
    public LocalDate getTanggal() { return tanggal; }

    public String getNamaDompet() { return namaDompet; }
    public String getNamaKategori() { return namaKategori; }
    public String getTipe() { return tipe; }
    public void setInfoTampilan(String namaDompet, String namaKategori, String tipe) {
        this.namaDompet = namaDompet;
        this.namaKategori = namaKategori;
        this.tipe = tipe;
    }
}