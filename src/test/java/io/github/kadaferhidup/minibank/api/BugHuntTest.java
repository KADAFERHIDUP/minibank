package io.github.kadaferhidup.minibank.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

/**
 * Tes pemburu bug: tiap tes menulis perilaku yang BENAR. Tes yang gagal berarti bug-nya nyata.
 */
class BugHuntTest extends IntegrationTest {

    /** Password 42 karakter lolos @Size(max = 72), tapi 82 byte, padahal BCrypt maksimal 72 byte. */
    @Test
    void registerWithMultibytePasswordOver72BytesGetsCleanValidationError() {
        String password = "é".repeat(40) + "a1";
        Resp r = post("/api/auth/register", Map.of(
                "fullName", "Ahmad Umraithi", "email", "byte." + UUID.randomUUID().toString().substring(0, 8) + "@test.id",
                "phone", "081234567890", "password", password, "pin", PIN), null);
        assertThat(r.status()).as(r.body().toString()).isEqualTo(400);
    }

    /** Login dengan password sangat panjang harus ditolak biasa (401), bukan error sistem. */
    @Test
    void loginWithVeryLongPasswordReturns401() {
        Customer c = newCustomer("Ahmad Umraithi");
        Resp r = post("/api/auth/login", Map.of("email", c.email(), "password", "a1".repeat(50)), null);
        assertThat(r.status()).as(r.body().toString()).isEqualTo(401);
    }

    /** Daftar dengan email yang sama secara bersamaan: satu berhasil, sisanya 409, tidak boleh 500. */
    @Test
    void concurrentRegisterWithSameEmailNeverReturns500() throws Exception {
        String email = "kembar." + UUID.randomUUID().toString().substring(0, 8) + "@test.id";
        int n = 8;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return post("/api/auth/register", Map.of(
                        "fullName", "Ahmad Umraithi", "email", email, "phone", "081234567890",
                        "password", PASSWORD, "pin", PIN), null).status();
            }));
        }
        start.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> f : results) {
            statuses.add(f.get());
        }
        pool.shutdown();
        assertThat(statuses).as(statuses.toString()).containsOnly(201, 409);
        assertThat(statuses.stream().filter(s -> s == 201).count()).isEqualTo(1);
    }

    /** Teller tidak boleh punya rekening nasabah sendiri, karena dia bisa setor tunai ke rekening mana pun. */
    @Test
    void tellerCannotOpenSavingsAccountForThemselves() {
        Resp r = post("/api/accounts", null, adminToken());
        assertThat(r.status()).as(r.body().toString()).isEqualTo(403);
    }

    /** Kirim ulang transfer yang SUDAH berhasil (kunci sama) harus mengembalikan struk lama walau PIN sedang terkunci. */
    @Test
    void replayOfSuccessfulTransferStillWorksWhilePinLocked() {
        Customer sender = newCustomer("Ahmad Umraithi");
        Customer receiver = newCustomer("Ahmad Umraithi");
        deposit(sender.account(), "500000");
        String k = key();
        assertThat(transfer(sender, k, receiver.account(), "100000", PIN).status()).isEqualTo(201);
        for (int i = 0; i < 3; i++) {
            transfer(sender, key(), receiver.account(), "100000", "975310");
        }
        Resp replay = transfer(sender, k, receiver.account(), "100000", PIN);
        assertThat(replay.status()).as(replay.body().toString()).isEqualTo(200);
        assertThat(replay.headers().getFirst("Idempotent-Replayed")).isEqualTo("true");
    }
}
