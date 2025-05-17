package ar.com.dual.ProductsApp.Services;

import ar.com.dual.ProductsApp.Model.PriceCoefficients;
import ar.com.dual.ProductsApp.Repository.PriceCoefficientsRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PriceCoefficientsAdminService {

    private static final Logger log = LoggerFactory.getLogger(PriceCoefficientsAdminService.class);
    private final PriceCoefficientsRepository coefficientsRepository;

    @Transactional(readOnly = true)
    public PriceCoefficients getCurrentCoefficients() {
        // Siempre trabajaremos con el último conjunto de coeficientes.
        // Si no existe ninguno, creamos uno nuevo para el formulario.
        return coefficientsRepository.findTopByOrderByLastUpdatedDesc()
                .orElseGet(() -> {
                    log.info("No se encontraron coeficientes existentes, creando uno nuevo para el formulario.");
                    PriceCoefficients newCoefficients = new PriceCoefficients();
                    // Podrías inicializar con valores por defecto si lo deseas
                    // newCoefficients.setShowDecimals(true);
                    return newCoefficients;
                });
    }

    @Transactional
    public PriceCoefficients saveCoefficients(PriceCoefficients coefficientsToSave) {
        // Para mantener un historial, podríamos crear siempre un nuevo registro.
        // Pero para una configuración simple, usualmente se actualiza el existente o se crea uno si no hay.
        // Si solo hay un "conjunto activo" de coeficientes, esta lógica es más simple.

        Optional<PriceCoefficients> existingOpt = coefficientsRepository.findTopByOrderByLastUpdatedDesc();

        if (existingOpt.isPresent() && coefficientsToSave.getId() != null && existingOpt.get().getId().equals(coefficientsToSave.getId())) {
            // Actualizar el existente si el ID coincide con el último
            PriceCoefficients existing = existingOpt.get();
            updateExistingFromUI(existing, coefficientsToSave);
            existing.setLastUpdated(LocalDateTime.now());
            log.info("Actualizando coeficientes existentes con ID: {}", existing.getId());
            return coefficientsRepository.save(existing);
        } else {
            // Crear un nuevo registro de coeficientes
            // Esto es útil si quieres versionar los coeficientes,
            // pero PricingService siempre tomará el último por lastUpdated.
            // Si el ID es null (viene de un formulario nuevo) o no coincide con el último, creamos uno nuevo.
            PriceCoefficients newCoefficients = new PriceCoefficients();
            updateExistingFromUI(newCoefficients, coefficientsToSave); // Copia los valores del form
            newCoefficients.setId(null); // Asegurar que sea una nueva entidad si se reusa el objeto
            newCoefficients.setLastUpdated(LocalDateTime.now());
            log.info("Guardando nuevo conjunto de coeficientes.");
            return coefficientsRepository.save(newCoefficients);
        }
    }

    private void updateExistingFromUI(PriceCoefficients target, PriceCoefficients source) {
        // Copiar todos los campos del objeto 'source' (del formulario) al 'target' (de la BD o nuevo)
        target.setCreditCard3Installments(source.getCreditCard3Installments());
        target.setCreditCard6Installments(source.getCreditCard6Installments());
        target.setCreditCard9Installments(source.getCreditCard9Installments());
        target.setCreditCard12Installments(source.getCreditCard12Installments());
        target.setCreditCardOrangeZ(source.getCreditCardOrangeZ());

        target.setDays30(source.getDays30());
        target.setDays52(source.getDays52());
        target.setDays78(source.getDays78());
        target.setDays104(source.getDays104());
        target.setDays156(source.getDays156());
        target.setDays208(source.getDays208());

        target.setBasePercentage(source.getBasePercentage());
        target.setRoundingAmount(source.getRoundingAmount());
        target.setMinimalShow(source.getMinimalShow());
        target.setShowDecimals(source.getShowDecimals());
    }
}