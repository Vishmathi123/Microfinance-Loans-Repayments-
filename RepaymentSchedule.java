package microfinance;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * RepaymentSchedule - builds amortization (monthly) installments and processes repayments.
 * Methods used by Loan:
 *  - generateSchedule()
 *  - activate(disbursementDate)
 *  - processRepayment(Repayment r, List<Penalty> penalties) -> returns receipt string
 *  - getInstallment(number)
 *  - isCompleted()
 *  - hasOverdueUnpaidInstallments(today)
 */
public class RepaymentSchedule {
    private final Loan loan;
    private final double annualRate;
    private final int months;
    private LocalDate startDate; // activation/disbursement date used to compute due dates
    private final List<Installment> installments = new ArrayList<>();
    private boolean active = false;

    public static class Installment {
        private final int number;
        private final LocalDate dueDate;
        private final double principalComponent;
        private final double interestComponent;
        private boolean paid = false;
        private double paidAmount = 0.0;
        private LocalDate paidOn = null;

        public Installment(int number, LocalDate dueDate, double principalComponent, double interestComponent) {
            this.number = number;
            this.dueDate = dueDate;
            this.principalComponent = Math.round(principalComponent * 100.0) / 100.0;
            this.interestComponent = Math.round(interestComponent * 100.0) / 100.0;
        }

        public int getNumber() { return number; }
        public LocalDate getDueDate() { return dueDate; }
        public double getPrincipalComponent() { return principalComponent; }
        public double getInterestComponent() { return interestComponent; }
        public double getAmount() { return Math.round((principalComponent + interestComponent) * 100.0) / 100.0; }
        public boolean isPaid() { return paid; }
        public void markPaid(double amount, LocalDate on) {
            this.paid = true;
            this.paidAmount = amount;
            this.paidOn = on;
        }
        public void markPartial(double amount, LocalDate on) {
            this.paid = false;
            this.paidAmount = amount;
            this.paidOn = on;
        }
    }

    public RepaymentSchedule(Loan loan, double annualRate, int months) {
        if (loan == null) throw new IllegalArgumentException("Loan required");
        if (months <= 0) throw new IllegalArgumentException("Months must be > 0");
        this.loan = loan;
        this.annualRate = annualRate;
        this.months = months;
    }

    public void generateSchedule() {
        installments.clear();
        double principal = loan.getRequestedAmount();
        double r = (annualRate / 12.0) / 100.0; // monthly rate
        int n = months;

        double monthlyPayment;
        if (r == 0.0) monthlyPayment = principal / n;
        else monthlyPayment = principal * r / (1 - Math.pow(1 + r, -n));
        monthlyPayment = Math.round(monthlyPayment * 100.0) / 100.0;

        // If schedule not active yet, use today's date as base; when disbursed, activate(disbursementDate) will set dates relative to disbursement.
        LocalDate due = LocalDate.now().plusMonths(1);
        double remaining = principal;

        for (int i = 1; i <= n; i++) {
            double interest = Math.round(remaining * r * 100.0) / 100.0;
            double princ = Math.round((monthlyPayment - interest) * 100.0) / 100.0;
            if (i == n) {
                // adjust last installment to clean up rounding
                princ = Math.round(remaining * 100.0) / 100.0;
                monthlyPayment = Math.round((princ + interest) * 100.0) / 100.0;
            }
            installments.add(new Installment(i, due, princ, interest));
            remaining = Math.round((remaining - princ) * 100.0) / 100.0;
            due = due.plusMonths(1);
        }
    }

    // Activate the schedule on disbursement date so due dates are relative to actual disbursement
    public void activate(LocalDate disbursementDate) {
        if (disbursementDate == null) throw new IllegalArgumentException("Disbursement date required");
        this.active = true;
        this.startDate = disbursementDate;
        // regenerate schedule so due dates align to disbursement
        // build with due dates starting one month after disbursement
        if (installments.isEmpty()) {
            generateSchedule();
        }
        // Update due dates based on disbursementDate
        LocalDate due = disbursementDate.plusMonths(1);
        for (int i = 0; i < installments.size(); i++) {
            Installment old = installments.get(i);
            Installment updated = new Installment(old.number, due, old.principalComponent, old.interestComponent);
            installments.set(i, updated);
            due = due.plusMonths(1);
        }
    }

    /**
     * Process a repayment. Returns a receipt string.
     * If partial or late, adds a Penalty to penalties list.
     */
    public String processRepayment(Repayment r, List<Penalty> penalties) {
        if (r == null) throw new IllegalArgumentException("Repayment required");
        int instNo = r.getInstallmentNumber();
        if (instNo <= 0 || instNo > installments.size()) throw new IllegalArgumentException("Invalid installment number");
        Installment inst = installments.get(instNo - 1);

        double paid = Math.round(r.getAmount() * 100.0) / 100.0;
        double dueAmount = inst.getAmount();
        boolean late = r.getDate().isAfter(inst.getDueDate());
        double penaltyAmt = 0.0;

        if (paid < dueAmount) {
            // Partial payment penalty: 2% of shortfall
            double shortfall = Math.round((dueAmount - paid) * 100.0) / 100.0;
            penaltyAmt = Math.round(shortfall * 0.02 * 100.0) / 100.0;
            Penalty p = new Penalty(r.getLoanId(), instNo, penaltyAmt, LocalDate.now(), "Partial payment penalty");
            penalties.add(p);
            inst.markPartial(paid, r.getDate());
        } else {
            // Full or overpayment
            inst.markPaid(paid, r.getDate());
            if (late) {
                // Late fee: 1% of due
                penaltyAmt = Math.round(dueAmount * 0.01 * 100.0) / 100.0;
                Penalty p = new Penalty(r.getLoanId(), instNo, penaltyAmt, LocalDate.now(), "Late payment penalty");
                penalties.add(p);
            }
        }

        // Build receipt (principal/interest split shown from schedule)
        double princ = inst.getPrincipalComponent();
        double interest = inst.getInterestComponent();

        StringBuilder sb = new StringBuilder();
        sb.append("---- Repayment Receipt ----\n");
        sb.append("Loan: ").append(r.getLoanId()).append("\n");
        sb.append("Installment No: ").append(instNo).append("\n");
        sb.append(String.format("Due Date: %s\n", inst.getDueDate()));
        sb.append(String.format("Amount Due: %.2f (Principal: %.2f, Interest: %.2f)\n", dueAmount, princ, interest));
        sb.append(String.format("Amount Paid: %.2f\n", paid));
        sb.append(String.format("Principal Component: %.2f\n", princ));
        sb.append(String.format("Interest Component: %.2f\n", interest));
        sb.append(String.format("Penalty Applied: %.2f\n", penaltyAmt));
        sb.append(String.format("Paid On: %s\n", r.getDate()));
        if (late) sb.append("Note: Late payment.\n");
        if (paid < dueAmount) sb.append("Note: Partial payment; installment not fully settled.\n");
        sb.append("----------------------------\n");

        return sb.toString();
    }

    public Installment getInstallment(int number) {
        if (number <= 0 || number > installments.size()) return null;
        return installments.get(number - 1);
    }

    public List<Installment> getInstallments() {
        return Collections.unmodifiableList(installments);
    }

    public boolean isCompleted() {
        for (Installment it : installments) {
            if (!it.isPaid()) return false;
        }
        return true;
    }

    // Check if there are overdue unpaid installments as of date
    public boolean hasOverdueUnpaidInstallments(LocalDate asOf) {
        for (Installment it : installments) {
            if (!it.isPaid() && it.getDueDate().isBefore(asOf)) return true;
        }
        return false;
    }

    // View schedule utility for console
    public void viewSchedule() {
        System.out.println("#  DueDate     Principal   Interest   Amount   Paid");
        for (Installment it : installments) {
            System.out.printf("%2d  %s   %9.2f   %8.2f   %7.2f   %s%n",
                    it.getNumber(),
                    it.getDueDate(),
                    it.getPrincipalComponent(),
                    it.getInterestComponent(),
                    it.getAmount(),
                    it.isPaid() ? "YES" : "NO");
        }
    }
}
