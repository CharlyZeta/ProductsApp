package ar.com.dual.common.Services;

import ar.com.dual.CustomersApp.Model.CustomerDTO; // Asumiendo que CustomerDTO está en su propio módulo/paquete
import ar.com.dual.ProductsApp.Model.ProductDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException; // Asegúrate de tener este import
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

@Slf4j
@Service
public class WooCommerceService {

    private final WebClient webClient;
    private final String consumerKey;
    private final String consumerSecret;
    private static final int PER_PAGE = 50; // Reducido para ser más amable con el servidor
    private static final long DELAY_BETWEEN_PAGES_MS = 500; // Pausa de 500ms entre páginas

    public WooCommerceService(WebClient.Builder webClientBuilder, Environment env) {
        String baseUrl = env.getProperty("WOOCOMMERCE_BASE_URL");
        this.consumerKey = env.getProperty("WOOCOMMERCE_CONSUMER_KEY");
        this.consumerSecret = env.getProperty("WOOCOMMERCE_CONSUMER_SECRET");

        if (baseUrl == null || consumerKey == null || consumerSecret == null) {
            log.error("Faltan variables de entorno de WooCommerce (WOOCOMMERCE_BASE_URL, WOOCOMMERCE_CONSUMER_KEY, WOOCOMMERCE_CONSUMER_SECRET)");
            log.info("Verifica tu archivo .env o las variables de entorno del sistema.");
            throw new IllegalStateException("Configuración de WooCommerce incompleta.");
        }

        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
        log.info("WooCommerceService inicializado con URL base: {}", baseUrl);
    }

    private <T> Flux<T> fetchAllWooCommerceItems(String apiPath, ParameterizedTypeReference<List<T>> listTypeReference) {
        log.info("Iniciando obtención de todos los items de WooCommerce desde '{}' (con paginación)...", apiPath);

        Function<Integer, Mono<Tuple2<List<T>, HttpHeaders>>> fetchPage = page ->
                webClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path(apiPath)
                                .queryParam("consumer_key", consumerKey)
                                .queryParam("consumer_secret", consumerSecret)
                                .queryParam("per_page", PER_PAGE)
                                .queryParam("page", page)
                                .build())
                        .exchangeToMono(response -> {
                            if (response.statusCode().isError()) {
                                log.error("Error en respuesta de WooCommerce (path: {}, página {}): Status={}, Body={}",
                                        apiPath, page, response.statusCode(), response.bodyToMono(String.class).defaultIfEmpty("[empty body]"));
                                return response.createException().flatMap(Mono::error);
                            }
                            return response.bodyToMono(listTypeReference)
                                    .defaultIfEmpty(Collections.emptyList())
                                    .map(body -> Tuples.of(body, response.headers().asHttpHeaders()));
                        })
                        .retryWhen(Retry.backoff(3, Duration.ofSeconds(5))
                                .maxBackoff(Duration.ofSeconds(60))
                                .filter(throwable -> throwable instanceof WebClientResponseException &&
                                        ((WebClientResponseException) throwable).getStatusCode().is5xxServerError())
                                .doBeforeRetry(retrySignal -> log.warn("Reintentando petición para path: {}, página: {} debido a error 5xx. Intento #{}. Causa: {}",
                                        apiPath, page,
                                        retrySignal.totalRetriesInARow() + 1, // CORREGIDO AQUÍ
                                        retrySignal.failure().getMessage()))
                                .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) -> {
                                    log.error("Reintentos agotados para path: {}, página: {}. Error final: {}", apiPath, page, retrySignal.failure().getMessage());
                                    return retrySignal.failure();
                                })
                        )
                        .doOnError(e -> log.error("Error final al obtener página {} de WooCommerce (path: {}) después de reintentos (si aplicó)", page, apiPath, e));


        return fetchPage.apply(1)
                .flatMapMany(firstPageResult -> {
                    List<T> firstPageItems = firstPageResult.getT1();
                    HttpHeaders headers = firstPageResult.getT2();
                    int totalPages = getTotalPagesFromHeaders(headers);

                    log.info("Path: '{}', Página 1 obtenida. Total de páginas detectado: {}. Items en página 1: {}", apiPath, totalPages, firstPageItems.size());

                    if (totalPages <= 1) {
                        return Flux.fromIterable(firstPageItems);
                    }

                    Flux<Integer> remainingPages = Flux.range(2, totalPages - 1);

                    Flux<T> remainingItemsFlux = remainingPages
                            .concatMap(page -> {
                                try {
                                    log.trace("Path: '{}', Pausando por {} ms antes de solicitar página {}", apiPath, DELAY_BETWEEN_PAGES_MS, page);
                                    Thread.sleep(DELAY_BETWEEN_PAGES_MS);
                                } catch (InterruptedException e) {
                                    Thread.currentThread().interrupt();
                                    log.warn("Pausa entre páginas interrumpida para path: {}, página {}", apiPath, page, e);
                                    return Flux.error(e);
                                }
                                return fetchPage.apply(page)
                                        .flatMapMany(pageResult -> Flux.fromIterable(pageResult.getT1()));
                            });

                    return Flux.concat(Flux.fromIterable(firstPageItems), remainingItemsFlux);
                })
                .doOnError(e -> log.error("Error fatal durante el proceso de paginación de WooCommerce (path: {})", apiPath, e))
                .doOnComplete(() -> log.info("Obtención de todos los items de WooCommerce (path: {}) completada.", apiPath));
    }

    public Flux<ProductDTO> getAllProducts() {
        return fetchAllWooCommerceItems("/products", new ParameterizedTypeReference<List<ProductDTO>>() {});
    }

    public Flux<CustomerDTO> getAllCustomers() {
        return fetchAllWooCommerceItems("/customers", new ParameterizedTypeReference<List<CustomerDTO>>() {});
    }

    private int getTotalPagesFromHeaders(HttpHeaders headers) {
        String totalPagesHeader = headers.getFirst("X-WP-TotalPages");
        if (totalPagesHeader != null) {
            try {
                return Integer.parseInt(totalPagesHeader);
            } catch (NumberFormatException e) {
                log.warn("No se pudo parsear la cabecera X-WP-TotalPages: '{}'. Asumiendo 1 página.", totalPagesHeader);
            }
        } else {
            log.warn("No se encontró la cabecera X-WP-TotalPages. Asumiendo 1 página.");
        }
        return 1;
    }
}