package ar.com.dual.ProductsApp.Configuration;

// Mantén los imports existentes
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    // Ajusta este valor según necesites. 10MB debería ser más que suficiente para 100 productos.
    private static final int MAX_IN_MEMORY_SIZE = 10 * 1024 * 1024;

    /**
     * Configura las estrategias de intercambio, incluyendo el tamaño máximo del buffer.
     * @return ExchangeStrategies personalizadas.
     */
    @Bean
    public ExchangeStrategies customExchangeStrategies() {
        return ExchangeStrategies.builder()
                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(MAX_IN_MEMORY_SIZE)) // Aumentar el límite aquí
                .build();
    }

    /**
     * Crea el WebClient. Builder usando las ExchangeStrategies personalizadas.
     * @param env El entorno para obtener la URL base.
     * @param exchangeStrategies Las estrategias de intercambio personalizadas (inyectadas por Spring).
     * @return WebClient.Builder configurado.
     */
    @Bean
    public WebClient.Builder webClientBuilder(Environment env, ExchangeStrategies exchangeStrategies /* <-- Inyecta las estrategias */) {

        String baseUrl = env.getProperty("WOOCOMMERCE_BASE_URL"); // <-- Usa el nombre del .env

        if (baseUrl == null) {

            throw new IllegalStateException("La propiedad WOOCOMMERCE_BASE_URL no se encontró en .env");
        }

        return WebClient.builder()
                .baseUrl(baseUrl) // Configura la URL base aquí
                .exchangeStrategies(exchangeStrategies) // <-- Aplica las estrategias personalizadas
                .defaultHeader("Content-Type", "application/json");
    }


}