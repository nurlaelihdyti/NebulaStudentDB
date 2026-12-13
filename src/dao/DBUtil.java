package dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBUtil {

    private static final String URL = env("DB_URL",
            "jdbc:mysql://localhost:3306/nebula_mahasiswa"
                    + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
    private static final String USER = env("DB_USER", "root");
    private static final String PASS = env("DB_PASS", "");

    static {
        try {
            // Memuat driver MySQL Connector/J dari mysql-connector-j-x.x.x.jar (folder lib/)
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("[DBUtil] Driver MySQL tidak ditemukan. Pastikan file "
                    + "mysql-connector-j-x.x.x.jar ada di folder lib/ dan sudah masuk "
                    + "Referenced Libraries (VS Code).");
        }
    }

    private DBUtil() {
    }

    /** Membuka koneksi baru. Pemanggil wajib menutupnya (gunakan try-with-resources). */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isEmpty()) ? fallback : value;
    }
}
