package com.moneymate.currency.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.moneymate.config.AppProperties;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Talks to the live-rate provider. The provider answers "units of currency per 1 INR", we store the inverse. */
@Component
public class ExchangeRateClient {

    public static final String PROVIDER = "open.er-api.com";

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProviderResponse(String result, Map<String, BigDecimal> rates) {}

    private final RestClient restClient;
    private final String url;

    public ExchangeRateClient(RestClient.Builder builder, AppProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(10_000);
        this.restClient = builder.requestFactory(factory).build();
        this.url = properties.rates().url();
    }

    /** Returns rate_to_inr for every currency the provider knows. Throws if the answer is not usable. */
    public Map<String, BigDecimal> fetchRatesToInr() {
        ProviderResponse response = restClient.get().uri(url).retrieve().body(ProviderResponse.class);
        if (response == null || !"success".equals(response.result()) || response.rates() == null) {
            throw new IllegalStateException("Exchange-rate provider returned no usable rates");
        }
        Map<String, BigDecimal> ratesToInr = new HashMap<>();
        response.rates().forEach((code, perInr) -> {
            if (perInr != null && perInr.signum() > 0) {
                ratesToInr.put(code, BigDecimal.ONE.divide(perInr, new MathContext(20)));
            }
        });
        return ratesToInr;
    }
}
