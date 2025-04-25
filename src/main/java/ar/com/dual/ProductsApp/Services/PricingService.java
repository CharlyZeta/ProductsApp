package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.PriceCoefficients;
import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Repository.PriceCoefficientsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.text.NumberFormat;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PricingService {
    private final PriceCoefficientsRepository coefficientsRepository;

    // Calcula los precios con tarjeta de crédito y con sistema de pago diario
    public Map<String, String> calculateAllPrices(Product product) {
        PriceCoefficients coefficients = coefficientsRepository.findTopByOrderByLastUpdatedDesc()
                .orElseThrow(() -> new IllegalStateException("No hay coeficientes de precios configurados"));


        BigDecimal basePricePPD = product.getPrice().multiply( coefficients.getBasePercentage() ); //Genera el precio base para el cálculo de los precios por día.

        BigDecimal basePrice = product.getPrice(); // precio base para el cálculo de planes con tarjeta de crédito

        Map<String, String> calculatedPrices = new LinkedHashMap<>();

        // Formateo condicional basado en showDecimals
        NumberFormat currencyFormat = getCurrencyFormat(coefficients.getShowDecimals());

        // Precio base
        //calculatedPrices.put("Precio base", formatPrice(basePrice, coefficients, currencyFormat));

        // Precios con tarjeta de crédito
        calculatedPrices.put("3 cuotas", formatPrice(
                calculateInstallmentPrice(basePrice, coefficients.getCreditCard3Installments(), coefficients),
                coefficients, currencyFormat));

        calculatedPrices.put("6 cuotas", formatPrice(
                calculateInstallmentPrice(basePrice, coefficients.getCreditCard6Installments(), coefficients),
                coefficients, currencyFormat));

        calculatedPrices.put("9 cuotas", formatPrice(
                calculateInstallmentPrice(basePrice, coefficients.getCreditCard9Installments(), coefficients),
                coefficients, currencyFormat));

        calculatedPrices.put("12 cuotas", formatPrice(
                calculateInstallmentPrice(basePrice, coefficients.getCreditCard12Installments(), coefficients),
                coefficients, currencyFormat));

        calculatedPrices.put("Naranja Z", formatPrice(
                calculateInstallmentPrice(basePrice, coefficients.getCreditCardOrangeZ(), coefficients),
                coefficients, currencyFormat));


        // precios por día.
        calculatedPrices.put("30 días", formatPrice(
                calculateInstallmentPrice(basePricePPD, coefficients.getDays30(), coefficients),coefficients, currencyFormat));
        calculatedPrices.put("52 días", formatPrice(
                calculateInstallmentPrice(basePricePPD, coefficients.getDays52(), coefficients),coefficients, currencyFormat));
        calculatedPrices.put("78 días", formatPrice(
                calculateInstallmentPrice(basePricePPD, coefficients.getDays78(), coefficients),coefficients, currencyFormat));
        calculatedPrices.put("104 días", formatPrice(
                calculateInstallmentPrice(basePricePPD, coefficients.getDays104(), coefficients),coefficients, currencyFormat));
        calculatedPrices.put("156 días", formatPrice(
                calculateInstallmentPrice(basePricePPD, coefficients.getDays156(), coefficients),coefficients, currencyFormat));
        calculatedPrices.put("208 días", formatPrice(
                calculateInstallmentPrice(basePricePPD, coefficients.getDays208(), coefficients),coefficients, currencyFormat));


        return calculatedPrices;
    }

    private BigDecimal calculateInstallmentPrice(BigDecimal basePrice, BigDecimal coefficient, PriceCoefficients config) {
        BigDecimal price = basePrice.multiply(coefficient);

        // Aplicar redondeo si está configurado
        if (config.getRoundingAmount() != null && config.getRoundingAmount().compareTo(BigDecimal.ZERO) > 0) {
            price = price.divide(config.getRoundingAmount(), 0, RoundingMode.HALF_UP)
                    .multiply(config.getRoundingAmount());
        }

        return price.setScale(2, RoundingMode.HALF_UP);
    }

    private String formatPrice(BigDecimal price, PriceCoefficients config, NumberFormat format) {
        if (price == null) {
            return "0"; // o maneja el error como prefieras
        }

        try {
            BigDecimal formattedPrice = config.getShowDecimals()
                    ? price
                    : price.setScale(0, RoundingMode.HALF_UP);

            return format.format(formattedPrice);
        } catch (IllegalArgumentException e) {
            // Maneja errores de formato (ej: escala negativa)
            return format.format(price.setScale(2, RoundingMode.HALF_UP));
        }
    }

    private NumberFormat getCurrencyFormat(Boolean showDecimals) {
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("es", "AR"));

        // Configurar mínimo y máximo de decimales según el flag
        if (showDecimals != null && !showDecimals) {
            format.setMinimumFractionDigits(0);
            format.setMaximumFractionDigits(0);
        } else {
            format.setMinimumFractionDigits(2);
            format.setMaximumFractionDigits(2);
        }

        return format;
    }
}
