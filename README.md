<div align="center">

<img src="assets/banner.svg" alt="Nebula Data Mahasiswa" width="100%"/>

<br/>

![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-XAMPP-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![JDBC](https://img.shields.io/badge/JDBC-Connector%2FJ-0EA5E9?style=for-the-badge)
![Swing](https://img.shields.io/badge/GUI-Java%20Swing-8B5CF6?style=for-the-badge)
![Thread](https://img.shields.io/badge/Thread-invokeLater-14B8A6?style=for-the-badge)

**Aplikasi CRUD Data Mahasiswa dengan arsitektur *Model · DAO · GUI*,<br/>koneksi database MySQL lewat JDBC, dan operasi database yang berjalan di *thread* terpisah.**

</div>

---

## 👤 Identitas

| | |
|---|---|
| **NIM** | F1D02510129 |
| **Nama** | Nurlaeli Hidayati |
| **Kelas** | Informatika 3D |
| **Mata Kuliah** | Pemrograman Berorientasi Objek |
| **Tugas** | Java Coding Practice - *Thread and Database* - 2026 |

---

## 📌 Ringkasan

**Nebula Data Mahasiswa** adalah aplikasi desktop (Java Swing) untuk mengelola data mahasiswa
(**NIM, Nama, Kelas**) yang tersimpan di database **MySQL**. Semua operasi database
dilakukan lewat lapisan **DAO** dan dijalankan di **thread terpisah** agar tampilan tidak
*freeze*. Hasilnya dikembalikan ke GUI dengan `SwingUtilities.invokeLater()`.

---

## ✨ Fitur

- 🗃️ **CRUD lengkap** — *Simpan* (Create), *Muat ulang* (Read), *Ubah* (Update), *Hapus* (Delete).
- 🧵 **Database di background thread** (`db-worker`) — GUI tetap responsif.
- ⏳ **Umpan balik proses** — tombol dinonaktifkan, label `Saving...`, *progress bar* berjalan.
- 🔒 **Transaction** — `commit` bila sukses, `rollback` bila gagal (termasuk impor banyak data sekaligus).
- 🛡️ **PreparedStatement** pada semua query → aman dari SQL Injection.
- 🔎 **Pencarian** langsung pada tabel (filter NIM / Nama / Kelas).
- 📜 **Thread log** di jendela aplikasi — menunjukkan *thread* mana yang sedang bekerja.
- 🟢 **Indikator koneksi** MySQL (Terhubung / Terputus) dan pesan error yang ramah.
- 🌌 Tampilan tema gelap **Nebula** (gradasi, kartu transparan, tombol berhover).

---

## 🏗️ Arsitektur

Mengikuti pola **DAO (Data Access Object)** dari materi JDBC: logika database dipisah dari GUI.

```mermaid
flowchart LR
    GUI["<b>gui/MainFrame</b><br/>Event + Validasi<br/>(Controller)"] -->|"panggil method"| DAO["<b>dao/MahasiswaDAO</b><br/>Semua SQL / CRUD<br/>+ Transaction"]
    DAO -->|"getConnection()"| UTIL["<b>dao/DBUtil</b><br/>Koneksi JDBC"]
    UTIL -->|"Connector/J"| DB[("MySQL<br/>nebula_mahasiswa")]
    DAO -. "membuat / mengembalikan" .-> MODEL["<b>model/Mahasiswa</b><br/>Objek data"]
    GUI -. "memakai" .-> MODEL
```

| Layer | Kelas | Tanggung jawab |
|---|---|---|
| **Model** | `model/Mahasiswa` | Objek data `nim`, `nama`, `kelas` |
| **DAO** | `dao/DBUtil` | Membuka koneksi (`DriverManager`) |
| | `dao/MahasiswaDAO` | CRUD dengan `PreparedStatement`, `ResultSet`, dan transaksi |
| **GUI** | `gui/MainFrame` | Event handler, validasi, **pola thread**, memperbarui tampilan |
| | `gui/Theme`, `Backdrop`, `Card`, `NebulaButton`, `DarkScrollBarUI` | Komponen tampilan tema Nebula |

### 📁 Struktur Project

```text
NebulaStudentDB/
├── assets/
│   └── banner.svg
├── docs/                      ← taruh screenshot di sini
├── lib/
│   └── mysql-connector-j-x.x.x.jar     ← driver JDBC (download dari dev.mysql.com)
├── sql/
│   └── schema.sql             ← skrip pembuat database & tabel
├── src/
│   ├── model/
│   │   └── Mahasiswa.java
│   ├── dao/
│   │   ├── DBUtil.java
│   │   └── MahasiswaDAO.java
│   └── gui/
│       ├── MainFrame.java     ← titik masuk (main)
│       ├── Theme.java
│       ├── Backdrop.java
│       ├── Card.java
│       ├── NebulaButton.java
│       └── DarkScrollBarUI.java
├── .vscode/settings.json      ← Referenced Libraries otomatis
├── .gitignore
└── README.md
```

---

## 🧵 Pola Thread: `DB di thread → invokeLater → UI`

**Masalah:** jika query database dijalankan langsung di *event handler*, GUI akan *freeze* karena
event handler berjalan di **Event Dispatch Thread (EDT)** — thread yang juga menggambar tampilan.

**Solusi:** pekerjaan database dipindah ke thread lain (`db-worker`), lalu hasilnya dikirim kembali
ke EDT dengan `SwingUtilities.invokeLater()`, karena komponen Swing **hanya boleh disentuh dari EDT**.

```mermaid
sequenceDiagram
    autonumber
    actor U as Pengguna
    participant EDT as UI Thread (EDT)
    participant W as db-worker (thread)
    participant DB as MySQL

    U->>EDT: Klik tombol Simpan
    Note over EDT: 1. disable tombol<br/>2. label "Saving..."
    EDT->>W: dbWorker.execute(...)
    Note over EDT: UI tetap responsif
    W->>DB: INSERT (PreparedStatement + transaction)
    DB-->>W: sukses / commit
    W->>EDT: SwingUtilities.invokeLater(...)
    Note over EDT: 3. perbarui tabel<br/>4. enable tombol<br/>5. label "Saved"
```

### Kode intinya — `MainFrame.runAsync()`

```java
private <T> void runAsync(String busyMsg, Callable<T> work, Consumer<T> onSuccess, String okMsg) {

    // 1) Masih di UI thread (event handler): disable tombol + tampilkan label
    setBusy(true);                          // semua tombol dinonaktifkan
    setStatus(busyMsg, Theme.AMBER);        // contoh: "Saving..."

    // 2) Pindah ke thread background untuk pekerjaan database
    dbWorker.execute(() -> {
        try {
            T result = work.call();         // <- query ke MySQL lewat DAO

            // 3) Kembali ke UI thread untuk memperbarui tampilan
            SwingUtilities.invokeLater(() -> {
                onSuccess.accept(result);   // isi tabel
                setBusy(false);             // tombol aktif lagi
                setStatus(okMsg, Theme.GREEN);
            });
        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> { /* tampilkan error */ });
        }
    });
}
```

### Pemakaian pada tombol **Simpan**

```java
private void onSimpan() {
    Mahasiswa m = readForm();               // validasi input
    if (m == null) return;

    runAsync("Saving...",                   // label saat proses berjalan
        () -> { dao.insert(m); return dao.getAll(); },   // dijalankan di db-worker
        this::showRows,                                  // dijalankan di UI thread
        "Saved ✓  " + m.getNim() + " berhasil disimpan");
}
```

### Bukti di konsol & panel *Thread log*

```text
[AWT-EventQueue-0] handler klik -> tombol dinonaktifkan, label "Saving..."
[db-worker]        mulai pekerjaan database (di luar UI thread)
[db-worker]        query selesai -> kirim hasil ke UI dengan invokeLater
[AWT-EventQueue-0] memperbarui UI, tombol diaktifkan kembali
```

> Nama di dalam `[...]` adalah nama thread. Terlihat jelas bahwa query berjalan di **`db-worker`**,
> sedangkan tampilan hanya diubah oleh **`AWT-EventQueue-0`** (EDT).

> 💡 **Catatan:** pada `MainFrame` ada konstanta `SIMULATED_DELAY_MS = 900` — jeda buatan 0,9 detik
> agar label `Saving...` sempat terlihat saat demo (query lokal biasanya selesai < 50 ms).
> Ubah menjadi `0` untuk mematikannya.

---

## 🗄️ Lapisan DAO

### Koneksi — `DBUtil`

```java
DriverManager.getConnection(URL, USER, PASS);
// URL default: jdbc:mysql://localhost:3306/nebula_mahasiswa
```

Nilai bawaan cocok untuk **XAMPP** (`root`, tanpa password). Bila berbeda, cukup atur
*environment variable* `DB_URL`, `DB_USER`, `DB_PASS` — password tidak perlu ditulis di kode.

### Operasi CRUD — `MahasiswaDAO`

| Method | SQL | Keterangan |
|---|---|---|
| `getAll()` | `SELECT nim, nama, kelas FROM mahasiswa ORDER BY nim` | **ResultSet** dibaca dengan `while (rs.next())` |
| `insert(m)` | `INSERT INTO mahasiswa (nim, nama, kelas) VALUES (?, ?, ?)` | **PreparedStatement** + transaksi |
| `insertBatch(list)` | `INSERT ...` + `addBatch()` / `executeBatch()` | Banyak data dalam **1 transaksi** |
| `update(m)` | `UPDATE mahasiswa SET nama = ?, kelas = ? WHERE nim = ?` | NIM = *primary key*, tidak diubah |
| `delete(nim)` | `DELETE FROM mahasiswa WHERE nim = ?` | Meminta konfirmasi di GUI |

### Transaction

Setiap operasi tulis melewati satu *template* transaksi:

```java
private <T> T inTransaction(TxWork<T> work) throws SQLException {
    try (Connection conn = DBUtil.getConnection()) {
        conn.setAutoCommit(false);          // mulai transaksi
        try {
            T hasil = work.run(conn);       // jalankan query
            conn.commit();                  // ✅ sukses -> simpan permanen
            return hasil;
        } catch (SQLException | RuntimeException e) {
            conn.rollback();                // ❌ gagal -> batalkan semuanya
            throw e;
        }
    }
}
```

**Demo rollback:** klik **Data contoh** (menyimpan 3 data dalam 1 transaksi), lalu klik **sekali lagi**.
NIM sudah ada → transaksi gagal → **seluruh** data dibatalkan (tidak ada data setengah tersimpan).

---

## 🚀 Cara Menjalankan

### Prasyarat

| Kebutuhan | Keterangan |
|---|---|
| **JDK 17+** | Cek dengan `java -version` |
| **XAMPP** | *Start* modul **MySQL** (dan Apache bila ingin memakai phpMyAdmin) |
| **VS Code** | + ekstensi **Extension Pack for Java** |
| **MySQL Connector/J** | Download: <https://dev.mysql.com/downloads/connector/j/> → *Platform Independent* |

### Langkah

**1. Clone repositori**

```bash
git clone https://github.com/nurlaelihdyti/NebulaStudentDB.git
cd NebulaStudentDB
```

**2. Siapkan driver JDBC**
Pastikan file `mysql-connector-j-x.x.x.jar` berada di folder **`lib/`**.
Di VS Code buka **JAVA PROJECTS → Referenced Libraries** dan pastikan jar tersebut muncul
(otomatis lewat `.vscode/settings.json`; jika belum, klik tombol **＋** lalu pilih file jar-nya).

**3. Buat database**
Nyalakan **MySQL** di XAMPP → buka <http://localhost/phpmyadmin> → tab **SQL** →
tempel isi [`sql/schema.sql`](sql/schema.sql) → **Go**.
Atau lewat terminal:

```bash
mysql -u root < sql/schema.sql
```

**4. Jalankan aplikasi**
Buka `src/gui/MainFrame.java` → klik **Run** di atas method `main` (atau tekan `F5`).

**Tanpa IDE (terminal):**

```bash
# Windows (CMD / PowerShell)
javac -cp "lib/*" -d out src/model/*.java src/dao/*.java src/gui/*.java
java  -cp "out;lib/*" gui.MainFrame

# Linux / macOS
javac -cp "lib/*" -d out src/model/*.java src/dao/*.java src/gui/*.java
java  -cp "out:lib/*" gui.MainFrame
```

### Pengaturan koneksi (opsional)

Jika user/password MySQL berbeda atau port bukan 3306, atur *environment variable* sebelum menjalankan:

| Variable | Bawaan |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/nebula_mahasiswa?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `DB_USER` | `root` |
| `DB_PASS` | *(kosong)* |

---

## 🎮 Cara Menggunakan Aplikasi

| Tombol | Fungsi | Label status |
|---|---|---|
| **Simpan** | Menambah data baru (aktif saat tidak ada baris yang dipilih) | `Saving...` |
| **Ubah** | Mengubah Nama / Kelas baris terpilih (NIM terkunci) | `Updating...` |
| **Hapus** | Menghapus baris terpilih (ada dialog konfirmasi) | `Deleting...` |
| **Baru** | Mengosongkan form untuk input baru | – |
| **Muat ulang** | Membaca ulang seluruh data dari database | `Loading...` |
| **Data contoh** | Menyimpan 3 data demo dalam **satu transaksi** | `Importing...` |

Klik sebuah baris pada tabel untuk memuat datanya ke form. Gunakan kolom **Cari** untuk menyaring tabel.

---

## 📸 Screenshot

> Screenshot tersimpan di folder [`docs/`](docs).

| Aplikasi setelah dimuat | Saat menyimpan (`Saving...`) |
|:-:|:-:|
| ![Aplikasi](docs/01-aplikasi.png) | ![Saving](docs/02-saving.png) |

| Data berhasil disimpan + Thread log | Data tersimpan di MySQL (phpMyAdmin) |
|:-:|:-:|
| ![Saved](docs/03-saved-thread-log.png) | ![phpMyAdmin](docs/04-phpmyadmin.png) |

---

## 🧯 Troubleshooting

| Masalah | Penyebab | Solusi |
|---|---|---|
| `Driver MySQL tidak ditemukan` | Jar belum masuk classpath | Taruh jar di `lib/` dan cek **Referenced Libraries** di VS Code |
| `Tidak bisa terhubung ke MySQL` | MySQL belum jalan / port berbeda | Klik **Start** pada MySQL di XAMPP; cek port (bawaan 3306) |
| `Unknown database 'nebula_mahasiswa'` | `schema.sql` belum dijalankan | Jalankan langkah 3 |
| `Access denied for user 'root'` | Password root tidak kosong | Atur `DB_PASS` |
| `NIM sudah terdaftar` | *Primary key* kembar | Pakai NIM lain; transaksi otomatis di-*rollback* |
| Tabel tidak muncul di aplikasi | Salah database | Pastikan tabel `mahasiswa` ada di database `nebula_mahasiswa` |

---

## 🛠️ Teknologi

- **Java 17+** — Swing (`JFrame`, `JTable`, `JPanel`, dll.), `ExecutorService`, `SwingUtilities`
- **JDBC** — `DriverManager`, `Connection`, `PreparedStatement`, `ResultSet`, transaksi
- **MySQL / MariaDB** (XAMPP) dengan engine **InnoDB**
- **MySQL Connector/J** sebagai driver

## 📚 Referensi

- Materi dosen: *Java - JDBC* (PSTI FT Unram)
- [JDBC Basics — Oracle Java Tutorials](https://docs.oracle.com/javase/tutorial/jdbc/overview/index.html)
- [Getting Started with JDBC — Oracle](https://docs.oracle.com/javase/tutorial/jdbc/basics/gettingstarted.html)
- [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/)

---

<div align="center">

Dibuat oleh **Nurlaeli Hidayati** · F1D02510129 · Informatika 3D

</div>