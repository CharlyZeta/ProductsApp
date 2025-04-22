package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.ProductDTO;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.List;

@Service
public class WooCommerceService {
    private final WebClient webClient;

    public WooCommerceService(WebClient webClient) {
        this.webClient = webClient;
    }

    public Flux<ProductDTO> getAllProducts() {
        return Flux.create(emitter -> {
            int page = 1;
            while (true) {
                String uri = String.format("/products?per_page=100&page=%d", page);
                List<ProductDTO> products = webClient.get()
                        .uri(uri)
                        .retrieve()
                        .bodyToFlux(ProductDTO.class)
                        .collectList()
                        .block(); // Bloqueamos para obtener la lista de productos de la página actual

                if (products == null || products.isEmpty()) {
                    emitter.complete(); // No hay más productos, completamos el Flux
                    break;
                }

                products.forEach(emitter::next); // Emitimos los productos de la página actual
                page++; // Incrementamos el número de página para la siguiente solicitud
            }
        });
    }
}