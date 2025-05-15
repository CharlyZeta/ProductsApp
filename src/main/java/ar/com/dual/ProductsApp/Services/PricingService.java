package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.PriceCoefficients;
import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Repository.PriceCoefficientsRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
    private static final Logger log = LoggerFactory.getLogger(PricingService.class);
    private final PriceCoefficientsRepository coefficientsRepository;

    public Map<String, String> calculateAllPrices(Product product) {
        PriceCoefficients coefficients = coefficientsRepository.findTopByOrderByLastUpdatedDesc()
                .orElseThrow(() -> {
                    log.error("No se encontraron coeficientes de precios configurados en la base de datos.");
                    return new IllegalStateException("No hay coeficientes de precios configurados.");
                });

        if (product.getPrice() == null) {
            log.warn("El producto con ID {} (SKU: {}) no tiene un precio base definido.", product.getId(), product.getSku());
            Map<String, String> errorMap = new LinkedHashMap<>();
            errorMap.put("Error", "Producto sin precio base.");
            return errorMap;
        }
        if (product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("El producto con ID {} (SKU: {}) tiene un precio base de cero o negativo.", product.getId(), product.getSku());
            Map<String, String> errorMap = new LinkedHashMap<>();
            errorMap.put("Info", "Precio base no válido para cálculos.");
            return errorMap;
        }

        BigDecimal pvp = product.getPrice();
        BigDecimal basePriceForCreditCard = pvp;
        BigDecimal basePriceForDailyPlansCalculation;

        if (coefficients.getBasePercentage() != null &&
                coefficients.getBasePercentage().compareTo(BigDecimal.ZERO) >= 0 &&
                coefficients.getBasePercentage().compareTo(new BigDecimal("100")) < 0) {
            BigDecimal discountFactor = BigDecimal.ONE.subtract(
                    coefficients.getBasePercentage().divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP)
            );
            basePriceForDailyPlansCalculation = pvp.multiply(discountFactor);
            log.trace("PVP: {}, BasePercentage (Descuento): {}%, Factor Descuento Aplicado: {}, BasePrecioDiario (para cálculo): {}",
                    pvp, coefficients.getBasePercentage(), discountFactor, basePriceForDailyPlansCalculation);
        } else {
            log.warn("BasePercentage para planes diarios no está configurado, es negativo o >= 100%. Usando el PVP como base. BasePercentage: {}", coefficients.getBasePercentage());
            basePriceForDailyPlansCalculation = pvp;
        }

        Map<String, String> calculatedPrices = new LinkedHashMap<>();

        // Configurar formateador de moneda basado en showDecimals de PriceCoefficients
        NumberFormat currencyFormatterForPlans = NumberFormat.getCurrencyInstance(new Locale("es", "AR"));
        boolean showDecimalsFlag = coefficients.getShowDecimals() != null ? coefficients.getShowDecimals() : true; // Default a true si es null

        if (showDecimalsFlag) {
            currencyFormatterForPlans.setMinimumFractionDigits(2);
            currencyFormatterForPlans.setMaximumFractionDigits(2);
        } else {
            currencyFormatterForPlans.setMinimumFractionDigits(0);
            currencyFormatterForPlans.setMaximumFractionDigits(0);
        }
        log.trace("Configuración de decimales para planes de pago: showDecimals={}, minDigits={}, maxDigits={}",
                showDecimalsFlag, currencyFormatterForPlans.getMinimumFractionDigits(), currencyFormatterForPlans.getMaximumFractionDigits());


        // Precios con tarjeta de crédito (valor de la cuota)
        addCreditCardInstallmentPlan(calculatedPrices, "3 cuotas de", basePriceForCreditCard, coefficients.getCreditCard3Installments(), 3, coefficients, currencyFormatterForPlans);
        addCreditCardInstallmentPlan(calculatedPrices, "6 cuotas de", basePriceForCreditCard, coefficients.getCreditCard6Installments(), 6, coefficients, currencyFormatterForPlans);
        addCreditCardInstallmentPlan(calculatedPrices, "9 cuotas de", basePriceForCreditCard, coefficients.getCreditCard9Installments(), 9, coefficients, currencyFormatterForPlans);
        addCreditCardInstallmentPlan(calculatedPrices, "12 cuotas de", basePriceForCreditCard, coefficients.getCreditCard12Installments(), 12, coefficients, currencyFormatterForPlans);

        if (coefficients.getCreditCardOrangeZ() != null) {
            BigDecimal naranjaZTotalPrice = calculateTotalPriceOfPlan(basePriceForCreditCard, coefficients.getCreditCardOrangeZ());
            if (naranjaZTotalPrice != null) {
                // Aplicar redondeo y minimalShow a Naranja Z si es un precio final
                BigDecimal finalNaranjaZPrice = naranjaZTotalPrice;
                if (coefficients.getRoundingAmount() != null && coefficients.getRoundingAmount().compareTo(BigDecimal.ZERO) > 0) {
                    finalNaranjaZPrice = finalNaranjaZPrice.divide(coefficients.getRoundingAmount(), 0, RoundingMode.HALF_UP)
                            .multiply(coefficients.getRoundingAmount());
                }
                if (coefficients.getMinimalShow() != null && coefficients.getMinimalShow().compareTo(BigDecimal.ZERO) > 0 &&
                        finalNaranjaZPrice.compareTo(coefficients.getMinimalShow()) < 0) {
                    log.trace("Plan 'Naranja Z' con valor {} es menor que minimalShow {}, no se mostrará.", finalNaranjaZPrice, coefficients.getMinimalShow());
                } else {
                    calculatedPrices.put("Naranja Z", formatPrice(finalNaranjaZPrice, currencyFormatterForPlans));
                }
            }
        }

        // Precios por día (valor de la cuota diaria)
        addDailyInstallmentPlan(calculatedPrices, "30 cuotas diarias de", basePriceForDailyPlansCalculation, coefficients.getDays30(), 30, coefficients, currencyFormatterForPlans);
        addDailyInstallmentPlan(calculatedPrices, "52 cuotas diarias de", basePriceForDailyPlansCalculation, coefficients.getDays52(), 52, coefficients, currencyFormatterForPlans);
        addDailyInstallmentPlan(calculatedPrices, "78 cuotas diarias de", basePriceForDailyPlansCalculation, coefficients.getDays78(), 78, coefficients, currencyFormatterForPlans);
        addDailyInstallmentPlan(calculatedPrices, "104 cuotas diarias de", basePriceForDailyPlansCalculation, coefficients.getDays104(), 104, coefficients, currencyFormatterForPlans);
        addDailyInstallmentPlan(calculatedPrices, "156 cuotas diarias de", basePriceForDailyPlansCalculation, coefficients.getDays156(), 156, coefficients, currencyFormatterForPlans);
        addDailyInstallmentPlan(calculatedPrices, "208 cuotas diarias de", basePriceForDailyPlansCalculation, coefficients.getDays208(), 208, coefficients, currencyFormatterForPlans);

        return calculatedPrices;
    }

    private void addCreditCardInstallmentPlan(Map<String, String> pricesMap, String planNameKey,
                                              BigDecimal basePrice, BigDecimal coefficient, int numberOfInstallments,
                                              PriceCoefficients config, NumberFormat formatter) {
        if (coefficient == null) {
            log.trace("Coeficiente nulo para el plan de tarjeta '{}', no se calculará.", planNameKey);
            return;
        }
        BigDecimal totalPlanPrice = calculateTotalPriceOfPlan(basePrice, coefficient);

        if (totalPlanPrice != null) {
            if (numberOfInstallments > 0) {
                BigDecimal installmentValue = totalPlanPrice.divide(new BigDecimal(numberOfInstallments), 2, RoundingMode.HALF_UP);

                // Aplicar roundingAmount a la cuota
                if (config.getRoundingAmount() != null && config.getRoundingAmount().compareTo(BigDecimal.ZERO) > 0) {
                    installmentValue = installmentValue.divide(config.getRoundingAmount(), 0, RoundingMode.HALF_UP)
                            .multiply(config.getRoundingAmount());
                    log.trace("Plan '{}', cuota antes de redondeo: {}, después de redondeo (a {}): {}", planNameKey,
                            totalPlanPrice.divide(new BigDecimal(numberOfInstallments), 2, RoundingMode.HALF_UP), config.getRoundingAmount(), installmentValue);
                }

                // Aplicar minimalShow
                if (config.getMinimalShow() != null && config.getMinimalShow().compareTo(BigDecimal.ZERO) > 0 &&
                        installmentValue.compareTo(config.getMinimalShow()) < 0) {
                    log.trace("Plan '{}' con valor de cuota {} es menor que minimalShow {}, no se mostrará.", planNameKey, installmentValue, config.getMinimalShow());
                    return;
                }
                pricesMap.put(planNameKey, formatPrice(installmentValue, formatter));
            } else { // Caso de 1 solo pago (precio total del plan)
                BigDecimal finalPrice = totalPlanPrice;
                if (config.getRoundingAmount() != null && config.getRoundingAmount().compareTo(BigDecimal.ZERO) > 0) {
                    finalPrice = finalPrice.divide(config.getRoundingAmount(), 0, RoundingMode.HALF_UP)
                            .multiply(config.getRoundingAmount());
                }
                if (config.getMinimalShow() != null && config.getMinimalShow().compareTo(BigDecimal.ZERO) > 0 &&
                        finalPrice.compareTo(config.getMinimalShow()) < 0) {
                    return;
                }
                pricesMap.put(planNameKey.replace(" de", ""), formatPrice(finalPrice, formatter));
            }
        }
    }

    private void addDailyInstallmentPlan(Map<String, String> pricesMap, String planNameKey,
                                         BigDecimal basePriceForDailyCalc, BigDecimal planCoefficient, int numberOfDays,
                                         PriceCoefficients config, NumberFormat formatter) {
        if (planCoefficient == null) {
            log.trace("Coeficiente nulo para el plan diario '{}', no se calculará.", planNameKey);
            return;
        }
        BigDecimal totalPlanDailyPrice = calculateTotalPriceOfPlan(basePriceForDailyCalc, planCoefficient);
        log.trace("Plan Diario: {}, Base para Cálculo: {}, Coeficiente Plan: {}, Costo Total del Plan Diario: {}",
                planNameKey, basePriceForDailyCalc, planCoefficient, totalPlanDailyPrice);

        if (totalPlanDailyPrice != null) {
            if (numberOfDays > 0) {
                BigDecimal dailyInstallmentValue = totalPlanDailyPrice.divide(new BigDecimal(numberOfDays), 2, RoundingMode.HALF_UP);

                // Aplicar roundingAmount a la cuota diaria
                if (config.getRoundingAmount() != null && config.getRoundingAmount().compareTo(BigDecimal.ZERO) > 0) {
                    dailyInstallmentValue = dailyInstallmentValue.divide(config.getRoundingAmount(), 0, RoundingMode.HALF_UP)
                            .multiply(config.getRoundingAmount());
                    log.trace("Plan Diario '{}', cuota diaria antes de redondeo: {}, después de redondeo (a {}): {}", planNameKey,
                            totalPlanDailyPrice.divide(new BigDecimal(numberOfDays), 2, RoundingMode.HALF_UP), config.getRoundingAmount(), dailyInstallmentValue);
                }

                // Aplicar minimalShow
                if (config.getMinimalShow() != null && config.getMinimalShow().compareTo(BigDecimal.ZERO) > 0 &&
                        dailyInstallmentValue.compareTo(config.getMinimalShow()) < 0) {
                    log.trace("Plan Diario '{}' con valor de cuota {} es menor que minimalShow {}, no se mostrará.", planNameKey, dailyInstallmentValue, config.getMinimalShow());
                    return;
                }
                pricesMap.put(planNameKey, formatPrice(dailyInstallmentValue, formatter));
                log.trace("Valor Cuota Diaria para {}: {}", planNameKey, formatPrice(dailyInstallmentValue, formatter));
            } else {
                BigDecimal finalPrice = totalPlanDailyPrice;
                if (config.getRoundingAmount() != null && config.getRoundingAmount().compareTo(BigDecimal.ZERO) > 0) {
                    finalPrice = finalPrice.divide(config.getRoundingAmount(), 0, RoundingMode.HALF_UP)
                            .multiply(config.getRoundingAmount());
                }
                if (config.getMinimalShow() != null && config.getMinimalShow().compareTo(BigDecimal.ZERO) > 0 &&
                        finalPrice.compareTo(config.getMinimalShow()) < 0) {
                    return;
                }
                pricesMap.put(planNameKey.replace(" cuotas diarias de", " total"), formatPrice(finalPrice, formatter));
            }
        }
    }

    // Calcula el precio TOTAL de un plan ANTES de dividir en cuotas y ANTES del redondeo de la cuota.
    private BigDecimal calculateTotalPriceOfPlan(BigDecimal basePrice, BigDecimal coefficient) {
        if (basePrice == null || coefficient == null) {
            return null;
        }
        BigDecimal price = basePrice.multiply(coefficient);
        // El redondeo general del plan (roundingAmount) se aplicará a la cuota individual, no aquí.
        return price.setScale(2, RoundingMode.HALF_UP); // Devolver con 2 decimales para precisión intermedia
    }

    private String formatPrice(BigDecimal price, NumberFormat format) {
        if (price == null) {
            return "N/D";
        }
        // El formateador ya está configurado para mostrar (o no) decimales
        // y se encarga del redondeo final según su configuración.
        return format.format(price);
    }
}