CREATE DATABASE IF NOT EXISTS nebula_mahasiswa
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE nebula_mahasiswa;

CREATE TABLE IF NOT EXISTS mahasiswa (
  nim         VARCHAR(20)  NOT NULL,
  nama        VARCHAR(100) NOT NULL,
  kelas       VARCHAR(10)  NOT NULL,
  dibuat_pada TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (nim)
) ENGINE = InnoDB;

INSERT IGNORE INTO mahasiswa (nim, nama, kelas)
VALUES ('F1D02510129', 'Nurlaeli Hidayati', '3D');
