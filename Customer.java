package microfinance;

import java.util.UUID;

public class Customer {
    private final String id;
    private String name;
    private String phone;
    private double monthlyIncome;
    private int creditScore;

    public Customer(String name, String phone, double monthlyIncome, int creditScore) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Name required");
        if (phone == null || phone.trim().length() < 7) throw new IllegalArgumentException("Phone invalid");
        if (monthlyIncome <= 0) throw new IllegalArgumentException("Monthly income must be positive");
        if (creditScore < 0 || creditScore > 1000) throw new IllegalArgumentException("Credit score out of range");
        this.id = UUID.randomUUID().toString();
        this.name = name.trim();
        this.phone = phone.trim();
        this.monthlyIncome = monthlyIncome;
        this.creditScore = creditScore;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Name required");
        this.name = name.trim();
    }
    public String getPhone() { return phone; }
    public void setPhone(String phone) {
        if (phone == null || phone.trim().length() < 7) throw new IllegalArgumentException("Phone invalid");
        this.phone = phone.trim();
    }
    public double getMonthlyIncome() { return monthlyIncome; }
    public void setMonthlyIncome(double monthlyIncome) {
        if (monthlyIncome <= 0) throw new IllegalArgumentException("Monthly income must be positive");
        this.monthlyIncome = monthlyIncome;
    }
    public int getCreditScore() { return creditScore; }
    public void setCreditScore(int creditScore) {
        if (creditScore < 0 || creditScore > 1000) throw new IllegalArgumentException("Credit score out of range");
        this.creditScore = creditScore;
    }

    @Override
    public String toString() {
        return String.format("Customer[id=%s, name=%s, phone=%s, income=%.2f, credit=%d]",
                id, name, phone, monthlyIncome, creditScore);
    }
}
