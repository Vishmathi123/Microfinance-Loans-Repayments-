package microfinance;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Menu-driven console application using only the classes required.
 */
public class MicroFinance {
    private static final Scanner scanner = new Scanner(System.in);
    private static final List<Customer> customers = new ArrayList<>();
    private static final List<LoanProduct> products = new ArrayList<>();
    private static final List<Loan> loans = new ArrayList<>();

    public static void main(String[] args) {
        System.out.println("=== Microfinance Management System ===");
        boolean exit = false;
        while (!exit) {
            printMenu();
            int choice = readInt("Choice: ");
            switch (choice) {
                case 1 -> addCustomer();
                case 2 -> addLoanProduct();
                case 3 -> applyAndApproveLoan();
                case 4 -> disburseLoan();
                case 5 -> recordRepayment();
                case 6 -> generateOrViewSchedule();
                case 7 -> viewOutstanding();
                case 0 -> exit = true;
                default -> System.out.println("Invalid choice");
            }
        }
        System.out.println("Goodbye!");
    }

    private static void printMenu() {
        System.out.println("\n1. Add Customer");
        System.out.println("2. Add Loan Product");
        System.out.println("3. Approve Loan");
        System.out.println("4. Disburse Loan");
        System.out.println("5. Record Repayment");
        System.out.println("6. Generate / View Repayment Schedule");
        System.out.println("7. View Outstanding / Loan Status");
        System.out.println("0. Exit");
    }

    // Utilities for input
    private static String readString(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
    private static int readInt(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                String s = scanner.nextLine().trim();
                return Integer.parseInt(s);
            } catch (Exception e) {
                System.out.println("Enter valid integer.");
            }
        }
    }
    private static double readDouble(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                String s = scanner.nextLine().trim();
                return Double.parseDouble(s);
            } catch (Exception e) {
                System.out.println("Enter valid number.");
            }
        }
    }

    // Menu actions
    private static void addCustomer() {
        try {
            String name = readString("Name: ");
            String phone = readString("Phone: ");
            double income = readDouble("Monthly Income: ");
            int credit = readInt("Credit Score (0-1000): ");
            Customer c = new Customer(name, phone, income, credit);
            customers.add(c);
            System.out.println("Customer added: " + c);
        } catch (Exception e) {
            System.out.println("Error adding customer: " + e.getMessage());
        }
    }

    private static void addLoanProduct() {
        try {
            String code = readString("Product code: ");
            String name = readString("Name: ");
            double rate = readDouble("Annual interest rate (%): ");
            int maxTenor = readInt("Max tenor (months): ");
            double mult = readDouble("Max loan multiplier (e.g., 10): ");
            LoanProduct p = new LoanProduct(code, name, rate, maxTenor, mult);
            products.add(p);
            System.out.println("Product added: " + p);
        } catch (Exception e) {
            System.out.println("Error adding product: " + e.getMessage());
        }
    }

    private static void applyAndApproveLoan() {
        if (customers.isEmpty() || products.isEmpty()) {
            System.out.println("Add at least one customer and one product first.");
            return;
        }
        Customer c = chooseCustomer();
        LoanProduct p = chooseProduct();
        if (c == null || p == null) {
            System.out.println("Selection invalid.");
            return;
        }
        double amount = readDouble("Loan amount: ");
        int tenor = readInt("Tenor (months): ");
        try {
            Loan loan = new Loan(c, p, amount, tenor);
            if (!loan.isEligible()) {
                System.out.println("Customer not eligible for this loan per product rules.");
                return;
            }
            loan.approveLoan();
            loans.add(loan);
            System.out.println("Loan approved: " + loan);
        } catch (Exception e) {
            System.out.println("Error creating loan: " + e.getMessage());
        }
    }

    private static void disburseLoan() {
        Loan loan = chooseLoan();
        if (loan == null) return;
        if (loan.getStatus() != Loan.Status.APPROVED) {
            System.out.println("Loan is not in APPROVED status.");
            return;
        }
        double amt = readDouble("Disbursement amount: ");
        String mode = readString("Mode (TRANSFER/CASH): ");
        try {
            loan.disburseLoan(amt, mode);
            System.out.println("Loan disbursed. Schedule activated.");
        } catch (Exception e) {
            System.out.println("Error disbursing loan: " + e.getMessage());
        }
    }

    private static void recordRepayment() {
        Loan loan = chooseLoan();
        if (loan == null) return;
        if (loan.getStatus() != Loan.Status.ACTIVE && loan.getStatus() != Loan.Status.IN_ARREARS) {
            System.out.println("Loan not active.");
            return;
        }
        int instNo = readInt("Installment number: ");
        double amt = readDouble("Amount paid: ");
        LocalDate paidOn = LocalDate.now();
        try {
            String receipt = loan.recordRepayment(instNo, amt, paidOn);
            System.out.println(receipt);
        } catch (Exception e) {
            System.out.println("Error recording repayment: " + e.getMessage());
        }
    }

    private static void generateOrViewSchedule() {
        Loan loan = chooseLoan();
        if (loan == null) return;
        if (loan.getSchedule() == null) {
            System.out.println("Schedule not generated; approve loan first.");
            return;
        }
        loan.getSchedule().viewSchedule();
    }

    private static void viewOutstanding() {
        Loan loan = chooseLoan();
        if (loan == null) return;
        System.out.println("Loan status: " + loan.getStatus());
        System.out.printf("Outstanding principal: %.2f, outstanding interest/penalties: %.2f%n",
                loan.getOutstandingPrincipal(), loan.getOutstandingInterest());
        System.out.println("Schedule:");
        if (loan.getSchedule() != null) loan.getSchedule().viewSchedule();
    }

    // Choosers
    private static Customer chooseCustomer() {
        System.out.println("Customers:");
        for (int i = 0; i < customers.size(); i++) {
            System.out.printf("%d) %s%n", i + 1, customers.get(i).toString());
        }
        int idx = readInt("Choose customer (number): ") - 1;
        if (idx < 0 || idx >= customers.size()) return null;
        return customers.get(idx);
    }

    private static LoanProduct chooseProduct() {
        System.out.println("Products:");
        for (int i = 0; i < products.size(); i++) {
            System.out.printf("%d) %s%n", i + 1, products.get(i).toString());
        }
        int idx = readInt("Choose product (number): ") - 1;
        if (idx < 0 || idx >= products.size()) return null;
        return products.get(idx);
    }

    private static Loan chooseLoan() {
        if (loans.isEmpty()) {
            System.out.println("No loans available.");
            return null;
        }
        System.out.println("Loans:");
        for (int i = 0; i < loans.size(); i++) {
            System.out.printf("%d) %s%n", i + 1, loans.get(i).toString());
        }
        int idx = readInt("Choose loan (number): ") - 1;
        if (idx < 0 || idx >= loans.size()) return null;
        return loans.get(idx);
    }
}
