package ar.com.dual.ProductsApp.Model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Data
public class PriceCoefficients {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(precision = 8, scale = 6)
    private BigDecimal creditCard3Installments;

    @Column(precision = 8, scale = 6)
    private BigDecimal creditCard6Installments;

    @Column(precision = 8, scale = 6)
    private BigDecimal creditCard9Installments;

    @Column(precision = 8, scale = 6)
    private BigDecimal creditCard12Installments;

    @Column(precision = 8, scale = 6)
    private BigDecimal creditCardOrangeZ;

    @Column(precision = 8, scale = 6)
    private BigDecimal days30;

    @Column(precision = 8, scale = 6)
    private BigDecimal days52;

    @Column(precision = 8, scale = 6)
    private BigDecimal days78;

    @Column(precision = 8, scale = 6)
    private BigDecimal days104;

    @Column(precision = 8, scale = 6)
    private BigDecimal days156;

    @Column(precision = 8, scale = 6)
    private BigDecimal days208;

    @Column(precision = 10, scale = 2)
    private BigDecimal roundingAmount;

    @Column(precision = 10, scale = 2)
    private BigDecimal minimalShow;

    @Column(precision = 5, scale = 2)
    private BigDecimal basePercentage; //porcentaje con respecto al PVP para calcular el precio por día.

    private Boolean showDecimals = true;

    private LocalDateTime lastUpdated;
}
