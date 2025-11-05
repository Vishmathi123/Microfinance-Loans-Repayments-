package microfinance;

import java.time.LocalDate;

public class Repayment {
    private final String loanId;
    private final int installmentNumber;
    private final double amount;
    private final LocalDate date;

    public Repayment(String loanId, int installmentNumber, double amount, LocalDate date) {
        if (loanId == null || loanId.trim().isEmpty()) throw new IllegalArgumentException("LoanId required");
        if (installmentNumber <= 0) throw new IllegalArgumentException("Installment number > 0 required");
        if (amount <= 0) throw new IllegalArgumentException("Amount must be > 0");
        if (date == null) throw new IllegalArgumentException("Date required");
        this.loanId = loanId;
        this.installmentNumber = installmentNumber;
        this.amount = Math.round(amount * 100.0) / 100.0;
        this.date = date;
    }

    public String getLoanId() { return loanId; }
    public int getInstallmentNumber() { return installmentNumber; }
    public double getAmount() { return amount; }
    public LocalDate getDate() { return date; }

    @Override
    public String toString() {
        return String.format("Repayment[loan=%s, inst=%d, amount=%.2f, date=%s]", loanId, installmentNumber, amount, date.toString());
    }
}
