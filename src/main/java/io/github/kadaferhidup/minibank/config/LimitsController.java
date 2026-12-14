package io.github.kadaferhidup.minibank.config;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Batas transaksi yang berlaku, supaya aplikasi web dan mobile tidak menulis angkanya sendiri. */
@RestController
@Tag(name = "Rekening")
public class LimitsController {

    private final BankProperties props;

    public LimitsController(BankProperties props) {
        this.props = props;
    }

    @GetMapping("/api/limits")
    @Operation(summary = "Batas transfer dan jumlah rekening yang berlaku")
    public LimitsResponse limits() {
        BankProperties.Limits l = props.limits();
        return new LimitsResponse(l.minTransfer(), l.maxPerTransaction(), l.dailyTransfer(), l.maxAccountsPerUser());
    }

    public record LimitsResponse(BigDecimal minTransfer, BigDecimal maxPerTransaction, BigDecimal dailyTransfer,
                                 int maxAccountsPerUser) {
    }
}
