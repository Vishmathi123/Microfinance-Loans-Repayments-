package microfinance;

import java.time.LocalDate;

/**
 * Penalty extends Repayment to reuse amount/date fields; used to record penalty transactions.
 */
public class Penalty extends Repayment {
    private final String reason;

    public Penalty(String loanId, int installmentNumber, double amount, LocalDate date, String reason) {
        super(loanId, installmentNumber, amount, date);
        if (reason == null || reason.trim().isEmpty()) reason = "Penalty";
        this.reason = reason;
    }

    public String getReason() { return reason; }

    @Override
    public String toString() {
        return String.format("Penalty[loan=%s, inst=%d, amount=%.2f, date=%s, reason=%s]",
                getLoanId(), getInstallmentNumber(), getAmount(), getDate(), reason);
    }
}
