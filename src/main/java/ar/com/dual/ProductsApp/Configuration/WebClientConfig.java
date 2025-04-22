package ar.com.dual.ProductsApp.Configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${woocommerce.api.url}")
    private String apiUrl;

    @Value("${woocommerce.api.consumer-key}")
    private String consumerKey;

    @Value("${woocommerce.api.consumer-secret}")
    private String consumerSecret;

    @Bean
    public WebClient wooCommerceWebClient() {
        return WebClient.builder()
                .baseUrl(apiUrl)
                .defaultHeaders(headers -> {
                    headers.setBasicAuth(consumerKey, consumerSecret);
                    headers.set("Accept", "application/json");
                })
                .build();
    }
}