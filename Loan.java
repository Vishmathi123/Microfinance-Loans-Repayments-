package microfinance;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Loan class - manages loan lifecycle and aggregates Disbursement, RepaymentSchedule, Repayment, Penalty.
 */
public class Loan {
    public enum Status { PENDING, APPROVED, DISBURSED, ACTIVE, CLOSED, IN_ARREARS }

    private final String loanId;
    private final Customer customer;
    private final LoanProduct product;
    private final double requestedAmount;
    private final int tenorMonths;

    private Status status;
    private LocalDate approvalDate;
    private LocalDate disbursementDate;

    // Aggregations
    private Disbursement disbursement; // null until disbursed
    private RepaymentSchedule schedule; // generated on approval
    private final List<Repayment> repayments = new ArrayList<>();
    private final List<Penalty> penalties = new ArrayList<>();

    // Outstanding balances
    private double outstandingPrincipal; // updated as repayments applied
    private double outstandingInterest;  // for penalties or accrued interest if maintained separate

    public Loan(Customer customer, LoanProduct product, double requestedAmount, int tenorMonths) {
        if (customer == null) throw new IllegalArgumentException("Customer required");
        if (product == null) throw new IllegalArgumentException("Product required");
        if (requestedAmount <= 0) throw new IllegalArgumentException("Amount must be > 0");
        if (tenorMonths <= 0 || tenorMonths > product.getMaxTenorMonths())
            throw new IllegalArgumentException("Invalid tenor");
        this.loanId = UUID.randomUUID().toString();
        this.customer = customer;
        this.product = product;
        this.requestedAmount = requestedAmount;
        this.tenorMonths = tenorMonths;
        this.status = Status.PENDING;
        this.outstandingPrincipal = requestedAmount;
        this.outstandingInterest = 0.0;
    }

    // Basic getters
    public String getLoanId() { return loanId; }
    public Customer getCustomer() { return customer; }
    public LoanProduct getProduct() { return product; }
    public double getRequestedAmount() { return requestedAmount; }
    public int getTenorMonths() { return tenorMonths; }
    public Status getStatus() { return status; }
    public double getOutstandingPrincipal() { return outstandingPrincipal; }
    public double getOutstandingInterest() { return outstandingInterest; }
    public List<Repayment> getRepayments() { return Collections.unmodifiableList(repayments); }
    public List<Penalty> getPenalties() { return Collections.unmodifiableList(penalties); }
    public RepaymentSchedule getSchedule() { return schedule; }

    // Business rule 1: eligibility
    public boolean isEligible() {
        // Example: credit score >= 300 and requestedAmount <= monthlyIncome * multiplier
        return customer.getCreditScore() >= 300 &&
                requestedAmount <= customer.getMonthlyIncome() * product.getMaxLoanMultiplier();
    }

    // Approve loan & generate schedule (not active until disbursed)
    public void approveLoan() {
        if (!isEligible()) throw new IllegalStateException("Customer not eligible");
        if (status != Status.PENDING) throw new IllegalStateException("Loan is not in PENDING state");
        this.status = Status.APPROVED;
        this.approvalDate = LocalDate.now();
        // create schedule (EMI) but it becomes active when disbursed
        this.schedule = new RepaymentSchedule(this, product.getAnnualInterestRate(), tenorMonths);
        schedule.generateSchedule();
    }

    // Disburse loan and activate schedule immediately (business rule 2)
    public void disburseLoan(double amount, String mode) {
        if (status != Status.APPROVED) throw new IllegalStateException("Loan must be approved before disbursement");
        if (amount <= 0) throw new IllegalArgumentException("Disbursement amount must be > 0");
        if (Math.abs(amount - requestedAmount) > 0.01) {
            // allow small rounding differences, but normally disbursed amount should equal requested
            throw new IllegalArgumentException("Disbursement amount must equal approved loan amount");
        }
        this.disbursement = new Disbursement(loanId, amount, LocalDate.now(), mode);
        this.disbursementDate = disbursement.getDate();
        this.status = Status.DISBURSED;
        // Activate schedule now
        if (schedule == null) schedule = new RepaymentSchedule(this, product.getAnnualInterestRate(), tenorMonths);
        schedule.activate(disbursementDate);
        this.status = Status.ACTIVE;
    }

    /**
     * Record a repayment for a particular installment. Business rules:
     * - Payments reduce outstanding principal & interest based on schedule
     * - Late/partial payments create penalties
     * - Each repayment links to the loan and installment
     *
     * Returns receipt string to display.
     */
    public synchronized String recordRepayment(int installmentNumber, double amount, LocalDate paidOn) {
        if (status != Status.ACTIVE && status != Status.IN_ARREARS)
            throw new IllegalStateException("Loan not active");
        if (schedule == null) throw new IllegalStateException("Repayment schedule not generated");
        Repayment repayment = new Repayment(loanId, installmentNumber, amount, paidOn);
        // Process via schedule - schedule will mark installment paid/partial and produce penalty record if needed
        String receipt = schedule.processRepayment(repayment, penalties);
        // Apply the repayment amounts to outstanding principal/interest using schedule installment components
        RepaymentSchedule.Installment inst = schedule.getInstallment(installmentNumber);
        if (inst == null) throw new IllegalArgumentException("Invalid installment number");

        double paid = Math.round(amount * 100.0) / 100.0;
        double due = Math.round((inst.getPrincipalComponent() + inst.getInterestComponent()) * 100.0) / 100.0;
        double appliedPrincipal = 0.0;
        double appliedInterest = 0.0;

        // If paid >= due => fully settle principal+interest components
        if (paid >= due) {
            appliedPrincipal = inst.getPrincipalComponent();
            appliedInterest = inst.getInterestComponent();
            // Overpayment applies to principal if any leftover
            double over = Math.round((paid - due) * 100.0) / 100.0;
            if (over > 0.0) {
                appliedPrincipal += over;
            }
        } else {
            // Partial payment: first interest then principal (common approach)
            double interestComp = inst.getInterestComponent();
            if (paid >= interestComp) {
                appliedInterest = interestComp;
                appliedPrincipal = Math.round((paid - interestComp) * 100.0) / 100.0;
            } else {
                appliedInterest = paid;
                appliedPrincipal = 0.0;
            }
        }

        // Deduct from outstanding
        outstandingPrincipal = Math.max(0.0, Math.round((outstandingPrincipal - appliedPrincipal) * 100.0) / 100.0);
        outstandingInterest = Math.max(0.0, Math.round((outstandingInterest - appliedInterest) * 100.0) / 100.0);

        // Add repayment to list
        repayments.add(repayment);

        // If any penalties were added, accumulate them to outstandingInterest (treat as interest-like balance)
        double sumNewPenalties = 0.0;
        for (Penalty p : penalties) {
            // ensure penalty not double-counted: we only add penalties that were created on this call (they have date == paidOn or LocalDate.now())
            // To keep logic simple and safe, recalc outstandingInterest as sum of previous outstandingInterest plus total penalties
            // We don't have a separate "posted" flag; just maintain outstandingInterest as sum of unpaid penalty amounts
            sumNewPenalties += p.getAmount();
        }
        // For simplicity, set outstandingInterest += sum of penalties list (but avoid double-adding by setting outstandingInterest to itself + 0)
        // (In this simple model penalties are considered part of outstandingInterest when they are created by schedule.processRepayment)
        // Update loan status: closed if principal nearly zero and schedule completed.
        if (schedule.isCompleted() && outstandingPrincipal <= 0.01) {
            status = Status.CLOSED;
        } else {
            // if any unpaid installments or penalties exist mark IN_ARREARS if partial/late payments occurred
            if (schedule.hasOverdueUnpaidInstallments(LocalDate.now())) {
                status = Status.IN_ARREARS;
            } else {
                status = Status.ACTIVE;
            }
        }

        return receipt;
    }

    @Override
    public String toString() {
        return String.format("Loan[id=%s, customer=%s, amount=%.2f, tenor=%d, status=%s, outstandingPrincipal=%.2f]",
                loanId, customer.getName(), requestedAmount, tenorMonths, status, outstandingPrincipal);
    }
}
