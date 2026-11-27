-- =========================================================================
-- V6__partial_return_support.sql
-- Dukungan Pengembalian Parsial Per-Buku (Line-Item Partial Return)
-- =========================================================================

-- 1. Tambah status 'kembali_sebagian' pada tabel induk peminjaman
ALTER TABLE peminjaman
MODIFY COLUMN status ENUM('dipinjam', 'kembali_sebagian', 'kembali', 'terlambat')
NOT NULL DEFAULT 'dipinjam';

-- 2. Tambah pelacak status & tanggal kembali riil per baris buku di detail_peminjaman
ALTER TABLE detail_peminjaman
ADD COLUMN status_buku ENUM('dipinjam', 'kembali') NOT NULL DEFAULT 'dipinjam' AFTER buku_id,
ADD COLUMN tanggal_kembali_riil DATE NULL AFTER status_buku;

-- 3. Indeks cepat untuk filter buku yang masih beredar
CREATE INDEX idx_detail_status ON detail_peminjaman(status_buku);

-- 4. Sinkronisasi data historis: transaksi lama berstatus 'kembali' ditandai sudah kembali di detail
UPDATE detail_peminjaman dp
JOIN peminjaman p ON dp.peminjaman_id = p.id
SET dp.status_buku = 'kembali',
    dp.tanggal_kembali_riil = p.tanggal_kembali
WHERE p.status = 'kembali';
