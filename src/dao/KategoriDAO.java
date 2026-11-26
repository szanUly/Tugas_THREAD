package dao;

import db.DBConnection;
import model.Kategori;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class KategoriDAO {
    public List<Kategori> findAll() throws SQLException {
        String sql = "SELECT id, nama, tipe FROM kategori ORDER BY tipe, nama";
        List<Kategori> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Kategori(rs.getInt("id"),
                                      rs.getString("nama"),
                                      rs.getString("tipe")));
            }
        }
        return list;
    }
}