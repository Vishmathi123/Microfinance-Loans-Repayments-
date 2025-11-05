package microfinance;

import java.time.LocalDate;

public class Disbursement {
    private final String loanId;
    private final double amount;
    private final LocalDate date;
    private final String mode;

    public Disbursement(String loanId, double amount, LocalDate date, String mode) {
        if (loanId == null || loanId.trim().isEmpty()) throw new IllegalArgumentException("LoanId required");
        if (amount <= 0) throw new IllegalArgumentException("Amount must be > 0");
        if (date == null) throw new IllegalArgumentException("Date required");
        this.loanId = loanId;
        this.amount = amount;
        this.date = date;
        this.mode = (mode == null || mode.trim().isEmpty()) ? "TRANSFER" : mode.trim().toUpperCase();
    }

    public String getLoanId() { return loanId; }
    public double getAmount() { return amount; }
    public LocalDate getDate() { return date; }
    public String getMode() { return mode; }

    @Override
    public String toString() {
        return String.format("Disbursement[loan=%s, amount=%.2f, date=%s, mode=%s]", loanId, amount, date.toString(), mode);
    }
}
