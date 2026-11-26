package dao;

import db.DBConnection;
import model.Transaksi;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TransaksiDAO {
    private interface Aksi<T> {
        T jalankan(Connection con) throws SQLException;
}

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

    public int insert(Transaksi t) throws SQLException {
        return dalamTransaksi(con -> {
            int id = simpanBaris(con, t);
            ubahSaldo(con, t.getDompetId(), ambilTipe(con, t.getKategoriId()), t.getJumlah(), 1);
            pastikanSaldoCukup(con, t.getDompetId());
            return id;
        });
    }

    public boolean update(Transaksi t) throws SQLException {
        return dalamTransaksi(con -> {
            Transaksi lama = ambilUntukDikunci(con, t.getId());
            if (lama == null) return false;
            ubahSaldo(con, lama.getDompetId(), ambilTipe(con, lama.getKategoriId()), lama.getJumlah(), -1);
            String sql = "UPDATE transaksi SET dompet_id=?, kategori_id=?, jumlah=?, keterangan=?, tanggal=? WHERE id=?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, t.getDompetId());
                ps.setInt(2, t.getKategoriId());
                ps.setBigDecimal(3, t.getJumlah());
                ps.setString(4, t.getKeterangan());
                ps.setDate(5, Date.valueOf(t.getTanggal()));
                ps.setInt(6, t.getId());
                ps.executeUpdate();
            }
            ubahSaldo(con, t.getDompetId(), ambilTipe(con, t.getKategoriId()), t.getJumlah(), 1);
            pastikanSaldoCukup(con, lama.getDompetId());
            pastikanSaldoCukup(con, t.getDompetId());
            return true;
        });
    }

    public boolean delete(int id) throws SQLException {
        return dalamTransaksi(con -> {
            Transaksi lama = ambilUntukDikunci(con, id);
            if (lama == null) return false;
            ubahSaldo(con, lama.getDompetId(), ambilTipe(con, lama.getKategoriId()), lama.getJumlah(), -1);
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM transaksi WHERE id = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
            pastikanSaldoCukup(con, lama.getDompetId());
            return true;
        });
    }

    public void transfer(int dariId, int keId, BigDecimal jumlah, LocalDate tanggal) throws SQLException {
        dalamTransaksi(con -> {
            int katKeluar = ambilIdKategori(con, "Transfer");
            int katMasuk  = ambilIdKategori(con, "Transfer Masuk");
            simpanBaris(con, new Transaksi(dariId, katKeluar, jumlah, "Transfer keluar", tanggal));
            simpanBaris(con, new Transaksi(keId,   katMasuk,  jumlah, "Transfer masuk",  tanggal));
            ubahSaldo(con, dariId, "PENGELUARAN", jumlah, 1);
            ubahSaldo(con, keId,   "PEMASUKAN",   jumlah, 1);
            pastikanSaldoCukup(con, dariId);   // gagal -> rollback semuanya
            return null;
        });
    }

    public List<Transaksi> findAll() throws SQLException {
        String sql = "SELECT t.id, t.dompet_id, t.kategori_id, t.jumlah, t.keterangan, t.tanggal, "
                + "       d.nama AS nama_dompet, k.nama AS nama_kategori, k.tipe "
                + "FROM transaksi t "
                + "JOIN dompet d   ON d.id = t.dompet_id "
                + "JOIN kategori k ON k.id = t.kategori_id "
                + "ORDER BY t.tanggal DESC, t.id DESC";
        List<Transaksi> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Transaksi findById(int id) throws SQLException {
        String sql = "SELECT t.id, t.dompet_id, t.kategori_id, t.jumlah, t.keterangan, t.tanggal, "
                + "       d.nama AS nama_dompet, k.nama AS nama_kategori, k.tipe "
                + "FROM transaksi t "
                + "JOIN dompet d   ON d.id = t.dompet_id "
                + "JOIN kategori k ON k.id = t.kategori_id "
                + "WHERE t.id = ?";
        try (Connection con = DBConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    private Transaksi mapRow(ResultSet rs) throws SQLException {
        Transaksi t = new Transaksi(
            rs.getInt("dompet_id"),
            rs.getInt("kategori_id"),
            rs.getBigDecimal("jumlah"),
            rs.getString("keterangan"),
            rs.getDate("tanggal").toLocalDate());
        t.setId(rs.getInt("id"));
        t.setInfoTampilan(rs.getString("nama_dompet"),
                        rs.getString("nama_kategori"),
                        rs.getString("tipe"));
        return t;
    }

    private int simpanBaris(Connection con, Transaksi t) throws SQLException {
        String sql = "INSERT INTO transaksi (dompet_id, kategori_id, jumlah, keterangan, tanggal) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, t.getDompetId());
            ps.setInt(2, t.getKategoriId());
            ps.setBigDecimal(3, t.getJumlah());
            ps.setString(4, t.getKeterangan());
            ps.setDate(5, Date.valueOf(t.getTanggal()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    private Transaksi ambilUntukDikunci(Connection con, int id) throws SQLException {
        String sql = "SELECT dompet_id, kategori_id, jumlah FROM transaksi WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                    ? new Transaksi(rs.getInt(1), rs.getInt(2), rs.getBigDecimal(3), null, null)
                    : null;
            }
        }
    }

    private String ambilTipe(Connection con, int kategoriId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT tipe FROM kategori WHERE id = ?")) {
            ps.setInt(1, kategoriId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString(1);
                throw new SQLException("Kategori tidak ditemukan");
            }
        }
    }

    private int ambilIdKategori(Connection con, String nama) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM kategori WHERE nama = ?")) {
            ps.setString(1, nama);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
                throw new SQLException("Kategori '" + nama + "' tidak ada di database");
            }
        }
    }

    private void ubahSaldo(Connection con, int dompetId, String tipe, BigDecimal jumlah, int arah) throws SQLException {
        BigDecimal delta = "PEMASUKAN".equals(tipe) ? jumlah : jumlah.negate();
        if (arah < 0) delta = delta.negate();
        try (PreparedStatement ps = con.prepareStatement("UPDATE dompet SET saldo = saldo + ? WHERE id = ?")) {
            ps.setBigDecimal(1, delta);
            ps.setInt(2, dompetId);
            ps.executeUpdate();
        }
    }

    private void pastikanSaldoCukup(Connection con, int dompetId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT nama, saldo FROM dompet WHERE id = ?")) {
            ps.setInt(1, dompetId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getBigDecimal("saldo").signum() < 0) {
                    throw new SQLException("Saldo dompet '" + rs.getString("nama") + "' tidak mencukupi");
                }
            }
        }
    }
}