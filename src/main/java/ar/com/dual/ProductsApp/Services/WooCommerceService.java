package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.ProductDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;
import reactor.core.publisher.Mono;

@Slf4j
@Service
public class WooCommerceService {

    private final WebClient webClient;

    public WooCommerceService(WebClient webClient) {
        this.webClient = webClient;
    }

    public Flux<ProductDTO> getAllProducts() {
        return Flux.create(this::fetchFirstPage);
    }

    private void fetchFirstPage(FluxSink<ProductDTO> emitter) {
        fetchProducts(emitter, 1);
    }

    private void fetchProducts(FluxSink<ProductDTO> emitter, int page) {
        String uri = String.format("/products?per_page=100&page=%d", page);

        webClient.get()
                .uri(uri)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> {
                    log.error("Error fetching products (page {}): {}", page, response.statusCode());
                    return response.bodyToMono(String.class)
                            .flatMap(errorBody -> Mono.error(new WooCommerceApiException("Error from WooCommerce API (page " + page + "): " + errorBody)));
                })
                .bodyToFlux(ProductDTO.class)
                .doOnNext(product ->
                        log.info("ID: {} GTIN: {} ", product.getId(), product.getGlobal_unique_id())
                )
                .doOnComplete(() -> log.debug("Completed fetching page {}", page))
                .doOnError(emitter::error)
                .subscribe(
                        emitter::next,
                        emitter::error,
                        () -> {

                            webClient.get()
                                    .uri(uri)
                                    .retrieve()
                                    .toBodilessEntity()
                                    .subscribe(entity -> {
                                        if (entity.hasBody() || entity.getStatusCode() == HttpStatus.PARTIAL_CONTENT) {
                                            fetchProducts(emitter, page + 1);
                                        } else {
                                            emitter.complete();
                                        }
                                    }, error -> {
                                        log.warn("Error checking for more pages (page {}): {}", page, error.getMessage());
                                        emitter.complete();
                                    });
                        }
                );
    }

    public static class WooCommerceApiException extends RuntimeException {
        public WooCommerceApiException(String message) {
            super(message);
        }
    }
}