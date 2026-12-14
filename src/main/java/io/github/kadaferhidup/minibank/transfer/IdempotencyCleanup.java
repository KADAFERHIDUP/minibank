package io.github.kadaferhidup.minibank.transfer;

import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Menghapus kunci idempotensi yang sudah lewat masa simpan, supaya tabelnya tidak tumbuh selamanya.
 * Masa simpan jauh lebih lama daripada jeda kirim ulang yang wajar (detik sampai menit), jadi
 * perlindungan dari transfer ganda tetap utuh. Transaksinya sendiri tidak ikut dihapus.
 */
@Component
public class IdempotencyCleanup {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyCleanup.class);

    private final IdempotencyKeyRepository keys;
    private final Clock clock;
    private final Duration retention;

    public IdempotencyCleanup(IdempotencyKeyRepository keys, Clock clock,
                              @Value("${minibank.idempotency.retention:30d}") Duration retention) {
        this.keys = keys;
        this.clock = clock;
        this.retention = retention;
    }

    @Scheduled(cron = "${minibank.idempotency.cleanup-cron:0 30 2 * * *}", zone = "${minibank.zone:Asia/Jakarta}")
    @Transactional
    public int purge() {
        int deleted = keys.deleteOlderThan(clock.instant().minus(retention));
        if (deleted > 0) {
            log.info("Menghapus {} kunci idempotensi yang lebih tua dari {}", deleted, retention);
        }
        return deleted;
    }
}
