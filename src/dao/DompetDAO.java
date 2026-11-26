package dao;

import db.DBConnection;
import model.Dompet;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DompetDAO {
    public List<Dompet> findAll() throws SQLException {
        String sql = "SELECT id, nama, saldo FROM dompet ORDER BY nama";
        List<Dompet> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Dompet(rs.getInt("id"),
                                    rs.getString("nama"),
                                    rs.getBigDecimal("saldo")));
            }
        }
        return list;
    }
}