CREATE DATABASE IF NOT EXISTS gigshub_db;

USE gigshub_db;

-- 1. Tabel Pengguna (ADMIN & PEMBELI)
CREATE TABLE IF NOT EXISTS pengguna (
    id_user VARCHAR(20) PRIMARY KEY,
    nama VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'PEMBELI') NOT NULL,
    kode_akses_admin VARCHAR(50) NULL,
    kota_domisili VARCHAR(100) NULL,
    latitude DOUBLE NULL,
    longitude DOUBLE NULL
);

-- 2. Tabel Konser
CREATE TABLE IF NOT EXISTS konser (
    id_konser VARCHAR(20) PRIMARY KEY,
    nama_konser VARCHAR(150) NOT NULL,
    artis VARCHAR(100) NOT NULL,
    tanggal_konser DATE NOT NULL,
    kota VARCHAR(100) NOT NULL,
    alamat_venue VARCHAR(255) NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL
);

-- 3. Tabel Tiket (VIP & FESTIVAL)
CREATE TABLE IF NOT EXISTS tiket (
    id_tiket VARCHAR(20) PRIMARY KEY,
    id_konser VARCHAR(20) NOT NULL,
    kategori ENUM('VIP', 'FESTIVAL') NOT NULL,
    harga DOUBLE NOT NULL,
    kuota_maksimal INT NOT NULL,
    sisa_kuota INT NOT NULL,
    akses_backstage BOOLEAN NULL,
    nomor_kursi VARCHAR(50) NULL,
    gate_masuk VARCHAR(50) NULL,
    CONSTRAINT fk_tiket_konser FOREIGN KEY (id_konser) REFERENCES konser(id_konser) ON DELETE CASCADE
);

-- 4. Tabel Promosi
CREATE TABLE IF NOT EXISTS promosi (
    kode_promo VARCHAR(30) PRIMARY KEY,
    deskripsi VARCHAR(255) NOT NULL,
    id_konser VARCHAR(20) NULL,
    jenis_promo ENUM('EARLY_BIRD', 'POTONGAN_TETAP', 'TANPA_DISKON') NOT NULL,
    nilai_diskon DOUBLE NOT NULL,
    max_tiket_promo INT NOT NULL,
    tiket_terpakai INT NOT NULL DEFAULT 0,
    tanggal_mulai DATE NOT NULL,
    tanggal_selesai DATE NOT NULL,
    CONSTRAINT fk_promo_konser FOREIGN KEY (id_konser) REFERENCES konser(id_konser) ON DELETE SET NULL
);

-- 5. Tabel Pesanan
CREATE TABLE IF NOT EXISTS pesanan (
    id_pesanan VARCHAR(20) PRIMARY KEY,
    id_pembeli VARCHAR(20) NOT NULL,
    id_tiket VARCHAR(20) NOT NULL,
    jumlah_beli INT NOT NULL,
    status_pesanan ENUM('PENDING', 'LUNAS', 'DIBATALKAN') NOT NULL DEFAULT 'PENDING',
    waktu_pesan DATETIME NOT NULL,
    batas_bayar DATETIME NOT NULL,
    CONSTRAINT fk_pesanan_pembeli FOREIGN KEY (id_pembeli) REFERENCES pengguna(id_user),
    CONSTRAINT fk_pesanan_tiket FOREIGN KEY (id_tiket) REFERENCES tiket(id_tiket)
);

-- 6. Tabel Pembayaran (QRIS & Virtual Account ATM)
CREATE TABLE IF NOT EXISTS pembayaran (
    id_pembayaran VARCHAR(20) PRIMARY KEY,
    id_pesanan VARCHAR(20) NOT NULL UNIQUE,
    kode_promo VARCHAR(30) NULL,
    metode_pembayaran ENUM('QRIS', 'VA_ATM') NOT NULL,
    detail_bank_atau_merchant VARCHAR(50) NULL,
    total_akhir DOUBLE NOT NULL,
    referensi_gateway VARCHAR(255) NULL,
    status_gateway ENUM('PENDING', 'SETTLEMENT', 'EXPIRED') NOT NULL DEFAULT 'PENDING',
    kode_eticket VARCHAR(100) UNIQUE NULL,
    sudah_checkin BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pembayaran_pesanan FOREIGN KEY (id_pesanan) REFERENCES pesanan(id_pesanan),
    CONSTRAINT fk_pembayaran_promo FOREIGN KEY (kode_promo) REFERENCES promosi(kode_promo)
);

-- ==================== DATA AWAL (SEED DATA) ====================
INSERT INTO pengguna VALUES
('USR-001', 'Syauqi Admin', 'admin@gigshub.com', 'admin123', 'ADMIN', 'ADM-999', NULL, NULL, NULL),
('USR-002', 'Budi Santoso', 'budi@mail.com', 'budi123', 'PEMBELI', NULL, 'Bandung', -6.9175, 107.6191);

INSERT INTO konser VALUES
('KSR-001', 'Bandung Indie Fest 2026', 'Hindia & Sal Priadi', '2026-12-20', 'Bandung', 'Eldorado Dome, Jl. Dr. Setiabudi No. 438', -6.8548, 107.5943),
('KSR-002', 'Jakarta Night Live', 'Tulus & Nadin Amizah', '2026-12-28', 'Jakarta', 'Istora Senayan, Jl. Pintu Satu Senayan', -6.2206, 106.8058);

INSERT INTO tiket VALUES
('VIP-001', 'KSR-001', 'VIP', 1500000, 50, 50, TRUE, 'Blok A1-A50', NULL),
('FES-001', 'KSR-001', 'FESTIVAL', 500000, 200, 200, NULL, NULL, 'Gate 2'),
('VIP-002', 'KSR-002', 'VIP', 1800000, 40, 40, TRUE, 'Blok V1-V40', NULL),
('FES-002', 'KSR-002', 'FESTIVAL', 650000, 300, 300, NULL, NULL, 'Gate Utara');

INSERT INTO promosi VALUES
('EARLYBIRD', 'Diskon Early Bird 20% Bandung Indie Fest', 'KSR-001', 'EARLY_BIRD', 0.20, 30, 0, '2026-11-01', '2026-12-15'),
('HEMAT50', 'Potongan Langsung Rp50.000 Semua Konser', NULL, 'POTONGAN_TETAP', 50000, 100, 0, '2026-11-01', '2026-12-31');