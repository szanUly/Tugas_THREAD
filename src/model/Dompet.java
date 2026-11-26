package model;

import java.math.BigDecimal;

public class Dompet {
    private int id;
    private String nama;
    private BigDecimal saldo;

    public Dompet(int id, String nama, BigDecimal saldo) {
        this.id = id;
        this.nama = nama;
        this.saldo = saldo;
    }

    public int getId() { return id; }
    public String getNama() { return nama; }
    public BigDecimal getSaldo() { return saldo; }

    @Override
    public String toString() { return nama; }
}