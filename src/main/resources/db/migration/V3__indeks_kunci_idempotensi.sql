-- Kunci idempotensi yang sudah lewat masa simpan dihapus tiap malam (IdempotencyCleanup).
-- Indeks ini membuat penghapusan berdasarkan umur tidak perlu membaca seluruh tabel.
CREATE INDEX idx_idem_created ON idempotency_keys (created_at);
