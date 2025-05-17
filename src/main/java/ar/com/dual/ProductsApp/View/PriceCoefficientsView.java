package ar.com.dual.ProductsApp.View;

import ar.com.dual.ProductsApp.Model.PriceCoefficients;
import ar.com.dual.ProductsApp.Services.PriceCoefficientsAdminService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.binder.Result;        // <-- AÑADIR IMPORT
import com.vaadin.flow.data.binder.ValueContext;  // <-- AÑADIR IMPORT
import com.vaadin.flow.data.converter.Converter; // <-- AÑADIR IMPORT
import com.vaadin.flow.data.binder.ValidationException;
// No necesitas StringToBigDecimalConverter aquí si usas NumberField y conviertes Double <-> BigDecimal
// import com.vaadin.flow.data.converter.StringToBigDecimalConverter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.math.BigDecimal;
import java.text.DecimalFormat; // Para formateo si fuera necesario, pero NumberField lo maneja
import java.text.NumberFormat;  // Para formateo si fuera necesario
import java.util.Locale;        // Para formateo si fuera necesario

@Route(value = "admin/price-coefficients", layout = MainLayout.class)
@PageTitle("Configurar Coeficientes de Precios")
public class PriceCoefficientsView extends VerticalLayout {

    private final PriceCoefficientsAdminService adminService;
    private final Binder<PriceCoefficients> binder = new Binder<>(PriceCoefficients.class);
    private PriceCoefficients currentCoefficients;

    // Campos para Tarjetas de Crédito
    private NumberField creditCard3Field;
    private NumberField creditCard6Field;
    private NumberField creditCard9Field;
    private NumberField creditCard12Field;
    private NumberField creditCardOrangeZField;

    // Campos para Pago Diario
    private NumberField days30Field;
    private NumberField days52Field;
    private NumberField days78Field;
    private NumberField days104Field;
    private NumberField days156Field;
    private NumberField days208Field;

    // Campos para Configuración General y de Salida
    private NumberField basePercentageField; // Para el descuento de planes diarios
    private NumberField roundingAmountField;
    private NumberField minimalShowField;
    private Checkbox showDecimalsCheckbox;

    private Button saveButton;
    private Button cancelButton;

    public PriceCoefficientsView(PriceCoefficientsAdminService adminService) {
        this.adminService = adminService;

        addClassName("price-coefficients-view");
        setSizeFull();
        setAlignItems(Alignment.CENTER); // Centrar el contenido del VerticalLayout

        VerticalLayout formContainer = new VerticalLayout();
        formContainer.setWidth("800px"); // Ancho máximo del formulario
        formContainer.setMaxWidth("100%");
        formContainer.setPadding(true);


        formContainer.add(new H2("Configuración de Coeficientes de Precios"));

        createCreditCardFields();
        createDailyPaymentFields();
        createOutputSettingsFields();

        FormLayout creditCardLayout = new FormLayout(creditCard3Field, creditCard6Field, creditCard9Field, creditCard12Field, creditCardOrangeZField);
        creditCardLayout.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("500px", 2));

        FormLayout dailyPaymentLayout = new FormLayout(days30Field, days52Field, days78Field, days104Field, days156Field, days208Field);
        dailyPaymentLayout.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("500px", 2), new FormLayout.ResponsiveStep("700px", 3));

        FormLayout outputSettingsLayout = new FormLayout(basePercentageField, roundingAmountField, minimalShowField, showDecimalsCheckbox);
        outputSettingsLayout.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("500px", 2));
        outputSettingsLayout.setColspan(showDecimalsCheckbox, 2); // Checkbox ocupa 2 columnas

        formContainer.add(new H3("Tarjetas de Crédito"), creditCardLayout, new Hr());
        formContainer.add(new H3("Pago Diario"), dailyPaymentLayout, new Hr());
        formContainer.add(new H3("Configuración General y de Salida"), outputSettingsLayout);

        createButtons();
        HorizontalLayout buttonsLayout = new HorizontalLayout(saveButton, cancelButton);
        buttonsLayout.getStyle().set("margin-top", "var(--lumo-space-l)");
        formContainer.add(buttonsLayout);

        add(formContainer);

        bindFields();
        loadCoefficients();
    }

    private void createCreditCardFields() {
        creditCard3Field = createCoefficientNumberField("3 Cuotas");
        creditCard6Field = createCoefficientNumberField("6 Cuotas");
        creditCard9Field = createCoefficientNumberField("9 Cuotas");
        creditCard12Field = createCoefficientNumberField("12 Cuotas");
        creditCardOrangeZField = createCoefficientNumberField("Naranja Z");
    }

    private void createDailyPaymentFields() {
        days30Field = createCoefficientNumberField("30 Días");
        days52Field = createCoefficientNumberField("52 Días");
        days78Field = createCoefficientNumberField("78 Días");
        days104Field = createCoefficientNumberField("104 Días");
        days156Field = createCoefficientNumberField("156 Días");
        days208Field = createCoefficientNumberField("208 Días");
    }

    private void createOutputSettingsFields() {
        basePercentageField = new NumberField("Porcentaje Base (para descuento planes diarios)");
        basePercentageField.setSuffixComponent(new Span("%"));
        basePercentageField.setStep(0.01);
        basePercentageField.setMin(0);
        basePercentageField.setMax(99.99); // Un descuento del 100% no tiene sentido

        roundingAmountField = new NumberField("Redondear Montos a (ej. 10, 50, 100)");
        roundingAmountField.setHelperText("Múltiplo para redondear. 0 o vacío para no redondear.");
        roundingAmountField.setStep(1);
        roundingAmountField.setMin(0);


        minimalShowField = new NumberField("Monto Mínimo para Mostrar Plan");
        minimalShowField.setHelperText("Planes con cuota menor a este valor no se mostrarán. 0 o vacío para mostrar todos.");
        minimalShowField.setStep(1);
        minimalShowField.setMin(0);
        minimalShowField.setPrefixComponent(new Span("$"));


        showDecimalsCheckbox = new Checkbox("Mostrar Decimales en Precios Calculados");
    }

    private NumberField createCoefficientNumberField(String label) {
        NumberField nf = new NumberField(label);
        nf.setStep(0.0001); // Precisión para coeficientes
        nf.setMin(0); // Coeficientes no deberían ser negativos
        // nf.setHelperText("Ej: 1.25 para un 25% de recargo");
        return nf;
    }

    // Convertidor genérico de Double (NumberField) a BigDecimal (Bean) y viceversa
    private Converter<Double, BigDecimal> doubleToBigDecimalConverter(String fieldName) {
        return new Converter<Double, BigDecimal>() {
            @Override
            public Result<BigDecimal> convertToModel(Double fieldValue, ValueContext context) {
                if (fieldValue == null) {
                    return Result.ok(null);
                }
                try {
                    return Result.ok(BigDecimal.valueOf(fieldValue));
                } catch (NumberFormatException e) {
                    return Result.error("Valor inválido para " + fieldName);
                }
            }

            @Override
            public Double convertToPresentation(BigDecimal modelValue, ValueContext context) {
                if (modelValue == null) {
                    return null;
                }
                return modelValue.doubleValue();
            }
        };
    }


    private void bindFields() {
        // Tarjetas
        binder.forField(creditCard3Field)
                .withConverter(doubleToBigDecimalConverter("3 Cuotas"))
                .bind(PriceCoefficients::getCreditCard3Installments, PriceCoefficients::setCreditCard3Installments);
        binder.forField(creditCard6Field)
                .withConverter(doubleToBigDecimalConverter("6 Cuotas"))
                .bind(PriceCoefficients::getCreditCard6Installments, PriceCoefficients::setCreditCard6Installments);
        binder.forField(creditCard9Field)
                .withConverter(doubleToBigDecimalConverter("9 Cuotas"))
                .bind(PriceCoefficients::getCreditCard9Installments, PriceCoefficients::setCreditCard9Installments);
        binder.forField(creditCard12Field)
                .withConverter(doubleToBigDecimalConverter("12 Cuotas"))
                .bind(PriceCoefficients::getCreditCard12Installments, PriceCoefficients::setCreditCard12Installments);
        binder.forField(creditCardOrangeZField)
                .withConverter(doubleToBigDecimalConverter("Naranja Z"))
                .bind(PriceCoefficients::getCreditCardOrangeZ, PriceCoefficients::setCreditCardOrangeZ);

        // Pago Diario
        binder.forField(days30Field)
                .withConverter(doubleToBigDecimalConverter("30 Días"))
                .bind(PriceCoefficients::getDays30, PriceCoefficients::setDays30);
        binder.forField(days52Field)
                .withConverter(doubleToBigDecimalConverter("52 Días"))
                .bind(PriceCoefficients::getDays52, PriceCoefficients::setDays52);
        binder.forField(days78Field)
                .withConverter(doubleToBigDecimalConverter("78 Días"))
                .bind(PriceCoefficients::getDays78, PriceCoefficients::setDays78);
        binder.forField(days104Field)
                .withConverter(doubleToBigDecimalConverter("104 Días"))
                .bind(PriceCoefficients::getDays104, PriceCoefficients::setDays104);
        binder.forField(days156Field)
                .withConverter(doubleToBigDecimalConverter("156 Días"))
                .bind(PriceCoefficients::getDays156, PriceCoefficients::setDays156);
        binder.forField(days208Field)
                .withConverter(doubleToBigDecimalConverter("208 Días"))
                .bind(PriceCoefficients::getDays208, PriceCoefficients::setDays208);

        // Configuración
        binder.forField(basePercentageField)
                .withConverter(doubleToBigDecimalConverter("Porcentaje Base"))
                .bind(PriceCoefficients::getBasePercentage, PriceCoefficients::setBasePercentage);
        binder.forField(roundingAmountField)
                .withConverter(doubleToBigDecimalConverter("Redondear Montos a"))
                .bind(PriceCoefficients::getRoundingAmount, PriceCoefficients::setRoundingAmount);
        binder.forField(minimalShowField)
                .withConverter(doubleToBigDecimalConverter("Monto Mínimo para Mostrar"))
                .bind(PriceCoefficients::getMinimalShow, PriceCoefficients::setMinimalShow);

        // Checkbox no necesita convertidor para Boolean
        binder.forField(showDecimalsCheckbox)
                .bind(PriceCoefficients::getShowDecimals, PriceCoefficients::setShowDecimals);
    }

    private void createButtons() {
        saveButton = new Button("Guardar Cambios");
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(event -> saveCoefficients());

        cancelButton = new Button("Cancelar");
        cancelButton.addClickListener(event -> loadCoefficients()); // Recarga los datos originales
    }

    private void loadCoefficients() {
        currentCoefficients = adminService.getCurrentCoefficients();
        binder.setBean(currentCoefficients); // Usar setBean para establecer el objeto en el binder
        Notification.show("Coeficientes cargados.", 2000, Notification.Position.BOTTOM_START);
    }

    private void saveCoefficients() {
        try {
            if (binder.validate().isOk()) {
                // Es importante llamar a writeBean() ANTES de pasar el bean al servicio
                // si el bean que se bindeó es el mismo que se va a guardar.
                // Si binder.setBean() crea una copia, entonces no sería estrictamente necesario
                // pero es buena práctica asegurar que el bean esté actualizado.
                binder.writeBean(currentCoefficients);
                adminService.saveCoefficients(currentCoefficients);
                Notification.show("Coeficientes guardados exitosamente.", 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                loadCoefficients();
            } else {
                Notification.show("Por favor, corrija los errores en el formulario.", 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        } catch (ValidationException e) {
            Notification.show("Error de validación al guardar: " + e.getMessage(), 4000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        } catch (Exception e) {
            Notification.show("Error al guardar coeficientes: " + e.getMessage(), 5000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            // Considera loguear el stack trace completo en el servidor para depuración
            // log.error("Error al guardar coeficientes", e);
        }
    }
}