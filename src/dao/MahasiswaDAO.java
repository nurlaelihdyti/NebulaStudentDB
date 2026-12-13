package dao;

import model.Mahasiswa;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MahasiswaDAO {

    /** Potongan pekerjaan yang dijalankan di dalam satu transaksi. */
    @FunctionalInterface
    private interface TxWork<T> {
        T run(Connection conn) throws SQLException;
    }

    // READ
    public List<Mahasiswa> getAll() throws SQLException {
        String sql = "SELECT nim, nama, kelas FROM mahasiswa ORDER BY nim";
        List<Mahasiswa> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Mahasiswa(
                        rs.getString("nim"),
                        rs.getString("nama"),
                        rs.getString("kelas")));
            }
        }
        return list;
    }

    // CREATE
    public int insert(Mahasiswa m) throws SQLException {
        String sql = "INSERT INTO mahasiswa (nim, nama, kelas) VALUES (?, ?, ?)";
        return inTransaction(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, m.getNim());
                ps.setString(2, m.getNama());
                ps.setString(3, m.getKelas());
                return ps.executeUpdate();
            }
        });
    }

    /**
     * Menyimpan BANYAK data dalam SATU transaksi: kalau satu baris gagal
     * (misalnya NIM kembar), SEMUA baris dibatalkan (rollback).
     */
    public int insertBatch(List<Mahasiswa> daftar) throws SQLException {
        String sql = "INSERT INTO mahasiswa (nim, nama, kelas) VALUES (?, ?, ?)";
        return inTransaction(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Mahasiswa m : daftar) {
                    ps.setString(1, m.getNim());
                    ps.setString(2, m.getNama());
                    ps.setString(3, m.getKelas());
                    ps.addBatch();
                }
                ps.executeBatch();
                return daftar.size();
            }
        });
    }

    // UPDATE
    public int update(Mahasiswa m) throws SQLException {
        String sql = "UPDATE mahasiswa SET nama = ?, kelas = ? WHERE nim = ?";
        return inTransaction(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, m.getNama());
                ps.setString(2, m.getKelas());
                ps.setString(3, m.getNim());
                return ps.executeUpdate();
            }
        });
    }

    // DELETE
    public int delete(String nim) throws SQLException {
        String sql = "DELETE FROM mahasiswa WHERE nim = ?";
        return inTransaction(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, nim);
                return ps.executeUpdate();
            }
        });
    }

    // TRANSACTION
    /**
     * Template transaksi: setAutoCommit(false) -> jalankan pekerjaan ->
     * commit() bila sukses, rollback() bila ada error.
     */
    private <T> T inTransaction(TxWork<T> work) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            boolean autoCommitSemula = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T hasil = work.run(conn);
                conn.commit();
                return hasil;
            } catch (SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                    // koneksi sudah putus; tidak ada yang bisa di-rollback
                }
                throw e;
            } finally {
                try {
                    conn.setAutoCommit(autoCommitSemula);
                } catch (SQLException ignored) {
                    // koneksi akan ditutup oleh try-with-resources
                }
            }
        }
    }
}
