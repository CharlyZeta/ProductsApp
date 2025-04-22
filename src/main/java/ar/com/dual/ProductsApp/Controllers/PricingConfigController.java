package ar.com.dual.ProductsApp.Controllers;

import ar.com.dual.ProductsApp.Model.PriceCoefficients;
import ar.com.dual.ProductsApp.Repository.PriceCoefficientsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/pricing-config")
@RequiredArgsConstructor
public class PricingConfigController {
    private final PriceCoefficientsRepository coefficientsRepository;

    @GetMapping
    public ResponseEntity<PriceCoefficients> getCurrentConfig() {
        PriceCoefficients config = coefficientsRepository.findTopByOrderByLastUpdatedDesc()
                .orElseGet(PriceCoefficients::new);
        return ResponseEntity.ok(config);
    }

    @PostMapping
    public ResponseEntity<PriceCoefficients> updateConfig(@RequestBody PriceCoefficients newConfig) {
        newConfig.setLastUpdated(LocalDateTime.now());

        // Validar que los coeficientes sean positivos
        if (!validateCoefficients(newConfig)) {
            return ResponseEntity.badRequest().build();
        }

        PriceCoefficients savedConfig = coefficientsRepository.save(newConfig);
        return ResponseEntity.ok(savedConfig);
    }

    @PatchMapping("/show-decimals")
    public ResponseEntity<PriceCoefficients> toggleShowDecimals(@RequestParam Boolean show) {
        PriceCoefficients config = coefficientsRepository.findTopByOrderByLastUpdatedDesc()
                .orElseGet(PriceCoefficients::new);

        config.setShowDecimals(show);
        config.setLastUpdated(LocalDateTime.now());

        return ResponseEntity.ok(coefficientsRepository.save(config));
    }

    private boolean validateCoefficients(PriceCoefficients config) {
        return config.getCreditCard3Installments().compareTo(BigDecimal.ONE) >= 0 &&
                config.getCreditCard6Installments().compareTo(BigDecimal.ONE) >= 0 &&
                // ... validar todos los coeficientes
                config.getBasePercentage().compareTo(BigDecimal.ZERO) > 0;
    }
}

