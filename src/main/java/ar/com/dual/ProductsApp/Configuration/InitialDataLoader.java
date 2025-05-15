package ar.com.dual.ProductsApp.Configuration;

import ar.com.dual.ProductsApp.Model.PriceCoefficients;
import ar.com.dual.ProductsApp.Repository.PriceCoefficientsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Configuration
public class InitialDataLoader {

    @Autowired
    private PriceCoefficientsRepository priceCoefficientsRepository;

    @Bean   //cargo los valores de coeficientes por defecto
    public PriceCoefficients defaultPriceCoefficients() {
        PriceCoefficients coefficients = new PriceCoefficients();
        coefficients.setCreditCard3Installments(new BigDecimal("1.057200"));
        coefficients.setCreditCard6Installments(new BigDecimal("1.115000"));
        coefficients.setCreditCard9Installments(new BigDecimal("1.414100"));
        coefficients.setCreditCard12Installments(new BigDecimal("1.557500"));
        coefficients.setCreditCardOrangeZ(new BigDecimal("1.05"));
        coefficients.setDays30(new BigDecimal("1.950000"));
        coefficients.setDays52(new BigDecimal("2.050000"));
        coefficients.setDays78(new BigDecimal("2.250000"));
        coefficients.setDays104(new BigDecimal("2.400000"));
        coefficients.setDays156(new BigDecimal("2.600000"));
        coefficients.setDays208(new BigDecimal("2.800000"));
        coefficients.setMinimalShow(new BigDecimal("2000.00"));
        coefficients.setRoundingAmount(new BigDecimal("100.00"));
        coefficients.setBasePercentage(new BigDecimal("8.00"));
        coefficients.setShowDecimals(false);
        coefficients.setLastUpdated(LocalDateTime.now());
        return coefficients;
    }

    @EventListener(ContextRefreshedEvent.class)
    @Transactional
    public void initializePriceCoefficients() {
        if (priceCoefficientsRepository.count() == 0) {
            PriceCoefficients defaultCoefficients = defaultPriceCoefficients();
            priceCoefficientsRepository.save(defaultCoefficients);
            System.out.println("Valores iniciales de PriceCoefficients guardados en la base de datos.");
        } else {
            System.out.println("La tabla PriceCoefficients ya contiene registros. No se insertaron valores iniciales.");
        }
    }
}