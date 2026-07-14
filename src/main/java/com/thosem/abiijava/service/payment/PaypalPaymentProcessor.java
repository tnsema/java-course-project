package com.thosem.abiijava.service.payment;

import com.thosem.abiijava.config.PaymentProperties;
import com.thosem.abiijava.entity.payment.Payment;
import com.thosem.abiijava.enums.payment.PaymentProvider;
import com.thosem.abiijava.exception.PaymentException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class PaypalPaymentProcessor implements PaymentProcessor {
    private final PaymentProperties.Paypal properties;
    private final RestClient restClient;

    public PaypalPaymentProcessor(PaymentProperties paymentProperties) {
        this.properties = paymentProperties.getPaypal();
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(nonNull(properties.getConnectTimeout(), Duration.ofSeconds(5)))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(nonNull(properties.getReadTimeout(), Duration.ofSeconds(20)));
        this.restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public PaymentProvider provider() { return PaymentProvider.PAYPAL; }

    @Override
    public PaymentStartResult start(Payment payment, String returnUrl, String cancelUrl) {
        requireConfigured();
        Map<String, Object> response = createOrder(payment, returnUrl, cancelUrl);
        String orderId = asString(response.get("id"));
        String approvalUrl = approvalUrl(response);
        if (orderId == null || approvalUrl == null) {
            throw new PaymentException("PayPal did not return an approval link.");
        }
        return new PaymentStartResult(approvalUrl, orderId);
    }

    public String capture(String orderId, String requestId) {
        requireConfigured();
        try {
            Map<?, ?> response = restClient.post()
                    .uri("/v2/checkout/orders/{orderId}/capture", orderId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken())
                    .header("PayPal-Request-Id", requestId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of())
                    .retrieve()
                    .body(Map.class);
            String status = asString(response == null ? null : response.get("status"));
            if (!"COMPLETED".equals(status)) {
                throw new PaymentException("PayPal capture did not complete. Status: " + (status == null ? "UNKNOWN" : status));
            }
            return captureId(response);
        } catch (RestClientException ex) {
            throw new PaymentException("PayPal capture failed. Please try again or contact support.");
        }
    }

    private Map<String, Object> createOrder(Payment payment, String returnUrl, String cancelUrl) {
        Map<String, Object> payload = Map.of(
                "intent", "CAPTURE",
                "purchase_units", List.of(Map.of(
                        "reference_id", payment.getPublicId().toString(),
                        "invoice_id", payment.getInvoice().getInvoiceNumber(),
                        "description", payment.getCourse().getTitle(),
                        "amount", Map.of(
                                "currency_code", payment.getCurrencyCode(),
                                "value", payment.getAmount().toPlainString()
                        )
                )),
                "payment_source", Map.of("paypal", Map.of(
                        "experience_context", Map.of(
                                "return_url", returnUrl,
                                "cancel_url", cancelUrl,
                                "user_action", "PAY_NOW"
                        )
                ))
        );
        try {
            return restClient.post()
                    .uri("/v2/checkout/orders")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken())
                    .header("PayPal-Request-Id", payment.getPublicId().toString())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientException ex) {
            throw new PaymentException("Could not start PayPal checkout. Please try again.");
        }
    }

    private String accessToken() {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "client_credentials");
        try {
            Map<?, ?> response = restClient.post()
                    .uri("/v1/oauth2/token")
                    .headers(headers -> headers.setBasicAuth(properties.getClientId(), properties.getClientSecret()))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            String token = asString(response == null ? null : response.get("access_token"));
            if (token == null || token.isBlank()) throw new PaymentException("PayPal authentication failed.");
            return token;
        } catch (RestClientException ex) {
            throw new PaymentException("PayPal authentication failed.");
        }
    }

    private void requireConfigured() {
        if (!properties.isEnabled()) throw new PaymentException("PayPal is not enabled.");
        if (properties.getClientId() == null || properties.getClientId().isBlank()
                || properties.getClientSecret() == null || properties.getClientSecret().isBlank()) {
            throw new PaymentException("PayPal credentials are not configured.");
        }
    }

    private String approvalUrl(Map<String, Object> response) {
        Object links = response.get("links");
        if (!(links instanceof List<?> list)) return null;
        return list.stream()
                .filter(Map.class::isInstance)
                .map(Map.class::cast)
                .filter(link -> Objects.equals(link.get("rel"), "approve"))
                .map(link -> asString(link.get("href")))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private String captureId(Map<?, ?> response) {
        Object purchaseUnits = response.get("purchase_units");
        if (!(purchaseUnits instanceof List<?> units) || units.isEmpty() || !(units.getFirst() instanceof Map<?, ?> unit)) return asString(response.get("id"));
        Object payments = unit.get("payments");
        if (!(payments instanceof Map<?, ?> paymentMap)) return asString(response.get("id"));
        Object captures = paymentMap.get("captures");
        if (!(captures instanceof List<?> captureList) || captureList.isEmpty() || !(captureList.getFirst() instanceof Map<?, ?> capture)) return asString(response.get("id"));
        return asString(capture.get("id"));
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private Duration nonNull(Duration duration, Duration fallback) {
        return duration == null ? fallback : duration;
    }
}
