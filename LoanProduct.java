package microfinance;

public class LoanProduct {
    private final String code;
    private final String name;
    private final double annualInterestRate; // percent
    private final int maxTenorMonths;
    private final double maxLoanMultiplier; // e.g. 10 => loan <= monthlyIncome * 10

    public LoanProduct(String code, String name, double annualInterestRate, int maxTenorMonths, double maxLoanMultiplier) {
        if (code == null || code.trim().isEmpty()) throw new IllegalArgumentException("Product code required");
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Product name required");
        if (annualInterestRate < 0) throw new IllegalArgumentException("Interest rate invalid");
        if (maxTenorMonths <= 0) throw new IllegalArgumentException("Max tenor must be > 0");
        if (maxLoanMultiplier <= 0) throw new IllegalArgumentException("Max loan multiplier must be > 0");
        this.code = code.trim();
        this.name = name.trim();
        this.annualInterestRate = annualInterestRate;
        this.maxTenorMonths = maxTenorMonths;
        this.maxLoanMultiplier = maxLoanMultiplier;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public double getAnnualInterestRate() { return annualInterestRate; }
    public int getMaxTenorMonths() { return maxTenorMonths; }
    public double getMaxLoanMultiplier() { return maxLoanMultiplier; }

    @Override
    public String toString() {
        return String.format("LoanProduct[code=%s, name=%s, rate=%.2f%%, maxTenor=%d, maxMultiplier=%.2f]",
                code, name, annualInterestRate, maxTenorMonths, maxLoanMultiplier);
    }
}
