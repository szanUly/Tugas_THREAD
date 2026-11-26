package model;

public class Kategori {
    private int id;
    private String nama;
    private String tipe;

    public Kategori(int id, String nama, String tipe) {
        this.id = id;
        this.nama = nama;
        this.tipe = tipe;
    }

    public int getId() { return id; }
    public String getNama() { return nama; }
    public String getTipe() { return tipe; }

    @Override
    public String toString() { return nama + " (" + tipe + ")"; }
}