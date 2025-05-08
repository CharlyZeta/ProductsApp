package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.ProductDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.env.Environment; // Importar Environment
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

import java.util.Collections;
import java.util.List;
import java.util.function.Function;

@Slf4j
@Service
public class WooCommerceService {

    private final WebClient webClient;
    private final String consumerKey;
    private final String consumerSecret;
    private static final int PER_PAGE = 100;

    // Inyectar Environment
    public WooCommerceService(WebClient.Builder webClientBuilder, Environment env) {
        // Usar env.getProperty() para obtener las variables
        String baseUrl = env.getProperty("WOOCOMMERCE_BASE_URL");
        this.consumerKey = env.getProperty("WOOCOMMERCE_CONSUMER_KEY");
        this.consumerSecret = env.getProperty("WOOCOMMERCE_CONSUMER_SECRET");

        if (baseUrl == null || consumerKey == null || consumerSecret == null) {
            log.error("Faltan variables de entorno de WooCommerce (WOOCOMMERCE_BASE_URL, WOOCOMMERCE_CONSUMER_KEY, WOOCOMMERCE_CONSUMER_SECRET)");
            // Puedes verificar si vienen de .env o del sistema
            log.info("Verifica tu archivo .env o las variables de entorno del sistema.");
            throw new IllegalStateException("Configuración de WooCommerce incompleta.");
        }

        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
        log.info("WooCommerceService inicializado con URL base: {}", baseUrl);
    }

    // ... Resto de los métodos (getAllProducts, getTotalPagesFromHeaders) sin cambios ...
    public Flux<ProductDTO> getAllProducts() {
        log.info("Iniciando obtención de todos los productos de WooCommerce (con paginación)...");

        // Función reutilizable para obtener una página específica
        // Devuelve un Mono que contiene la lista de productos de esa página Y las cabeceras
        Function<Integer, Mono<Tuple2<List<ProductDTO>, HttpHeaders>>> fetchPage = page ->
                webClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/products")
                                .queryParam("consumer_key", consumerKey)
                                .queryParam("consumer_secret", consumerSecret)
                                .queryParam("per_page", PER_PAGE)
                                .queryParam("page", page)
                                .build())
                        .exchangeToMono(response -> { // Usamos exchangeToMono para acceder a las cabeceras
                            if (response.statusCode().isError()) {
                                log.error("Error en respuesta de WooCommerce [página {}]: Status={}, Body={}",
                                        page, response.statusCode(), response.bodyToMono(String.class).defaultIfEmpty("[empty body]"));
                                return response.createException().flatMap(Mono::error);
                            }
                            // Importante consumir el cuerpo para obtener las cabeceras correctamente
                            return response.bodyToMono(new ParameterizedTypeReference<List<ProductDTO>>() {})
                                    .defaultIfEmpty(Collections.emptyList()) // Devolver lista vacía si el cuerpo está vacío
                                    .map(body -> Tuples.of(body, response.headers().asHttpHeaders())); // Devolver cuerpo y cabeceras
                        })
                        .doOnError(e -> log.error("Error al obtener página {} de WooCommerce", page, e));

        // 1. Obtener la primera página para saber el total de páginas
        return fetchPage.apply(1)
                .flatMapMany(firstPageResult -> {
                    List<ProductDTO> firstPageProducts = firstPageResult.getT1();
                    HttpHeaders headers = firstPageResult.getT2();
                    int totalPages = getTotalPagesFromHeaders(headers);

                    log.info("Página 1 obtenida. Total de páginas detectado: {}. Productos en página 1: {}", totalPages, firstPageProducts.size());

                    // Si solo hay una página (o no se pudo determinar), devolver solo los productos de la primera
                    if (totalPages <= 1) {
                        return Flux.fromIterable(firstPageProducts);
                    }

                    // 2. Crear un Flux para los números de página restantes (2 hasta totalPages)
                    Flux<Integer> remainingPages = Flux.range(2, totalPages - 1); // range(start, count)

                    // 3. Para cada número de página restante, llamar a fetchPage y obtener los productos
                    Flux<ProductDTO> remainingProductsFlux = remainingPages
                            .flatMap(page -> fetchPage.apply(page) // Obtiene Mono<Tuple2<List<ProductDTO>, HttpHeaders>>
                                    .flatMapMany(pageResult -> Flux.fromIterable(pageResult.getT1())) // Extrae y aplana la lista de productos
                            );

                    // 4. Concatenar los productos de la primera página con los de las páginas restantes
                    return Flux.concat(Flux.fromIterable(firstPageProducts), remainingProductsFlux);
                })
                .doOnError(e -> log.error("Error fatal durante el proceso de paginación de WooCommerce", e))
                .doOnComplete(() -> log.info("Obtención de todos los productos de WooCommerce completada."));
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
        return 1; // Valor por defecto si la cabecera no existe o es inválida
    }
}
    