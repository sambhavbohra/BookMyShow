public interface PaymentProcessor {
    PaymentStatus pay(double amount);

    PaymentStatus refund(double amount);

    String getMethodName();
}
