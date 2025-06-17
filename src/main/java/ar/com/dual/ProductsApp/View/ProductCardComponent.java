package ar.com.dual.ProductsApp.View; // O donde decidas ubicarlo

import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Services.PricingService;
import ar.com.dual.ProductsApp.View.DTO.ProductCardItemDTO;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.theme.lumo.LumoUtility;

import java.math.BigDecimal;
import java.util.Map;

public class ProductCardComponent extends Div {

    private final ProductCardItemDTO productDTO;
    private final PricingService pricingService;
    private final Product fullProduct; // Necesario para el precio base

    public ProductCardComponent(ProductCardItemDTO productDTO, PricingService pricingService, Product fullProduct) {
        this.productDTO = productDTO;
        this.pricingService = pricingService;
        this.fullProduct = fullProduct;

        addClassName("product-card");
        // Estilos básicos para la tarjeta
        getStyle()
                .set("border", "1px solid var(--lumo-contrast-20pct)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("padding", "var(--lumo-space-m)")
                .set("width", "300px") // Ancho fijo o adaptable
                .set("display", "flex")
                .set("flex-direction", "column");
        //.set("box-shadow", "var(--lumo-box-shadow-s)"); // Sombra opcional

        // Contenido de la tarjeta
        add(createImageSection());
        add(createInfoSection());
        add(new Hr()); // Separador
        add(createPaymentPlansSection());
        add(new Hr()); // Separador
        add(createActionsSection());
    }

    private Div createImageSection() {
        Div imageContainer = new Div();
        imageContainer.addClassName("product-card-image-container");
        imageContainer.getStyle()
                .set("height", "200px") // Altura fija para la imagen
                .set("display", "flex")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("overflow", "hidden")
                .set("margin-bottom", "var(--lumo-space-s)");


        Image image = new Image();
        if (productDTO.getMainImageSrc() != null && !productDTO.getMainImageSrc().isEmpty() && !"images/placeholder.png".equals(productDTO.getMainImageSrc())) {
            image.setSrc(productDTO.getMainImageSrc());
            image.setAlt(productDTO.getName());
        } else {
            image.setSrc("images/placeholder.png"); // Asegúrate que esta imagen exista
            image.setAlt("Imagen no disponible");
        }
        image.getStyle()
                .set("max-width", "100%")
                .set("max-height", "100%")
                .set("object-fit", "contain"); // o "cover" según prefieras

        imageContainer.add(image);
        return imageContainer;
    }

    private VerticalLayout createInfoSection() {
        VerticalLayout infoLayout = new VerticalLayout();
        infoLayout.setPadding(false);
        infoLayout.setSpacing(false);
        infoLayout.addClassName("product-card-info");

        H3 name = new H3(productDTO.getName());
        name.addClassNames(LumoUtility.FontSize.LARGE, LumoUtility.Margin.Bottom.SMALL, LumoUtility.Margin.Top.NONE);
        name.getStyle().set("min-height", "3em"); // Para alinear tarjetas con nombres de diferente longitud

        Span sku = new Span("SKU: " + (productDTO.getSku() != null ? productDTO.getSku() : "N/A"));
        sku.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.TextColor.SECONDARY, LumoUtility.Margin.Bottom.SMALL);

        Span price = new Span(productDTO.getFormattedPrice());
        price.addClassNames(LumoUtility.FontSize.XLARGE, LumoUtility.FontWeight.SEMIBOLD, LumoUtility.TextColor.PRIMARY);
        price.getStyle().set("margin-bottom", "var(--lumo-space-s)");


        Span stock = new Span();
        if (productDTO.getStockQuantity() != null && productDTO.getStockQuantity() > 0) {
            stock.setText("En Stock (" + productDTO.getStockQuantity() + ")");
            stock.addClassNames(LumoUtility.TextColor.SUCCESS, LumoUtility.FontSize.SMALL);
        } else {
            stock.setText("Sin Stock");
            stock.addClassNames(LumoUtility.TextColor.ERROR, LumoUtility.FontSize.SMALL);
        }
        stock.getStyle().set("margin-bottom", "var(--lumo-space-m)");

        infoLayout.add(name, sku, price, stock);
        return infoLayout;
    }

    private VerticalLayout createPaymentPlansSection() {
        VerticalLayout plansLayout = new VerticalLayout();
        plansLayout.setPadding(false);
        plansLayout.setSpacing(false);
        plansLayout.addClassName("product-card-payment-plans");
        plansLayout.getStyle().set("margin-bottom", "var(--lumo-space-m)");


        H5 plansTitle = new H5("Planes de Pago");
        plansTitle.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.TextColor.SECONDARY, LumoUtility.Margin.Bottom.XSMALL, LumoUtility.Margin.Top.NONE);
        plansLayout.add(plansTitle);

        if (fullProduct.getPrice() == null || fullProduct.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            Span noPriceSpan = new Span("Precio base no disponible para calcular planes.");
            noPriceSpan.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.TextColor.TERTIARY);
            plansLayout.add(noPriceSpan);
            return plansLayout;
        }

        try {
            Map<String, String> calculatedPrices = pricingService.calculateAllPrices(fullProduct);
            if (calculatedPrices.isEmpty() || (calculatedPrices.containsKey("Error") || calculatedPrices.containsKey("Info"))) {
                Span noPlansSpan = new Span(calculatedPrices.getOrDefault("Info", calculatedPrices.getOrDefault("Error", "No hay planes disponibles.")));
                noPlansSpan.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.TextColor.TERTIARY);
                plansLayout.add(noPlansSpan);
            } else {
                Div plansList = new Div(); // Usar Div para un control más fino del estilo si es necesario
                plansList.getStyle().set("font-size", "var(--lumo-font-size-s)");

                calculatedPrices.forEach((planName, planPrice) -> {
                    if (!planName.toLowerCase().contains("diaria")) { // Mostrar solo planes de tarjeta en la card
                        Span planEntry = new Span(planName + " " + planPrice);
                        planEntry.getStyle().set("display", "block") // Cada plan en una nueva línea
                                .set("margin-bottom", "var(--lumo-space-xxs)");
                        plansList.add(planEntry);
                    }
                });
                if (plansList.getChildren().count() == 0) {
                    Span noCardPlansSpan = new Span("No hay planes de tarjeta disponibles.");
                    noCardPlansSpan.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.TextColor.TERTIARY);
                    plansLayout.add(noCardPlansSpan);
                } else {
                    plansLayout.add(plansList);
                }
            }
        } catch (IllegalStateException e) {
            Span errorSpan = new Span(e.getMessage());
            errorSpan.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.TextColor.ERROR);
            plansLayout.add(errorSpan);
        } catch (Exception e) {
            Span errorSpan = new Span("Error al calcular planes.");
            errorSpan.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.TextColor.ERROR);
            plansLayout.add(errorSpan);
            // log.error("Error al calcular precios para tarjeta de producto ID {}: {}", productDTO.getId(), e.getMessage());
        }
        // Para asegurar que la sección de planes tenga una altura mínima y no desalinee las tarjetas
        plansLayout.getStyle().set("min-height", "6em");
        return plansLayout;
    }

    private HorizontalLayout createActionsSection() {
        HorizontalLayout actionsLayout = new HorizontalLayout();
        actionsLayout.setWidthFull();
        actionsLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END); // Botones a la derecha
        actionsLayout.setSpacing(true);
        actionsLayout.addClassName("product-card-actions");
        actionsLayout.getStyle().set("margin-top", "auto"); // Empuja esta sección al fondo de la tarjeta

        Button detailsButton = new Button("Ver Detalles");
        detailsButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        detailsButton.addClickListener(e -> {
            // Aquí podrías navegar a una vista de detalle del producto
            // o abrir un diálogo con más información.
            Notification.show("Ver detalles de: " + productDTO.getName());
            if (productDTO.getProductLink() != null && !productDTO.getProductLink().isEmpty()) {
                getUI().ifPresent(ui -> ui.getPage().open(productDTO.getProductLink(), "_blank"));
            }
        });

        Button whatsappButton = new Button("WhatsApp", new Icon(VaadinIcon.PAPERPLANE_O)); // Icono diferente
        whatsappButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS); // Color verde
        whatsappButton.addClickListener(e -> {
            if (productDTO.getProductLink() != null && !productDTO.getProductLink().isEmpty()) {
                String message = "¡Hola! Me interesa este producto: " + productDTO.getName() + " - " + productDTO.getProductLink();
                try {
                    String encodedMessage = java.net.URLEncoder.encode(message, java.nio.charset.StandardCharsets.UTF_8.name());
                    getUI().ifPresent(ui -> ui.getPage().open("https://api.whatsapp.com/send?text=" + encodedMessage, "_blank"));
                } catch (java.io.UnsupportedEncodingException ex) {
                    Notification.show("Error al codificar mensaje para WhatsApp.");
                }
            } else {
                Notification.show("No hay enlace de producto para compartir.");
            }
        });

        actionsLayout.add(detailsButton, whatsappButton);
        return actionsLayout;
    }
}