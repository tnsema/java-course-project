package com.thosem.abiijava.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConfigurationProperties(prefix = "app.payments")
public class PaymentProperties {
    private Manual manual = new Manual();
    private Paypal paypal = new Paypal();

    public Manual getManual() { return manual; }
    public void setManual(Manual manual) { this.manual = manual; }
    public Paypal getPaypal() { return paypal; }
    public void setPaypal(Paypal paypal) { this.paypal = paypal; }

    public static class Manual {
        private String instructions = "Pay by EFT or bank transfer, then upload your proof of payment.";
        private String bankName = "";
        private String accountName = "";
        private String accountNumber = "";
        private String branchCode = "";
        private int invoiceDueDays = 7;

        public String getInstructions() { return instructions; }
        public void setInstructions(String instructions) { this.instructions = instructions; }
        public String getBankName() { return bankName; }
        public void setBankName(String bankName) { this.bankName = bankName; }
        public String getAccountName() { return accountName; }
        public void setAccountName(String accountName) { this.accountName = accountName; }
        public String getAccountNumber() { return accountNumber; }
        public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }
        public String getBranchCode() { return branchCode; }
        public void setBranchCode(String branchCode) { this.branchCode = branchCode; }
        public int getInvoiceDueDays() { return invoiceDueDays; }
        public void setInvoiceDueDays(int invoiceDueDays) { this.invoiceDueDays = invoiceDueDays; }
    }

    public static class Paypal {
        private boolean enabled;
        private String baseUrl = "https://api-m.sandbox.paypal.com";
        private String clientId = "";
        private String clientSecret = "";
        private Duration connectTimeout = Duration.ofSeconds(5);
        private Duration readTimeout = Duration.ofSeconds(20);

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getClientId() { return clientId; }
        public void setClientId(String clientId) { this.clientId = clientId; }
        public String getClientSecret() { return clientSecret; }
        public void setClientSecret(String clientSecret) { this.clientSecret = clientSecret; }
        public Duration getConnectTimeout() { return connectTimeout; }
        public void setConnectTimeout(Duration connectTimeout) { this.connectTimeout = connectTimeout; }
        public Duration getReadTimeout() { return readTimeout; }
        public void setReadTimeout(Duration readTimeout) { this.readTimeout = readTimeout; }
    }
}
