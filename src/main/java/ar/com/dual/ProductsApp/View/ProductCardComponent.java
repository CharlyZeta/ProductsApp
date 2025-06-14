// D:/ProyectosDual/ProductsApp/src/main/java/ar/com/dual/ProductsApp/View/ProductCardComponent.java
package ar.com.dual.ProductsApp.View;

import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Services.PricingService;
import ar.com.dual.ProductsApp.View.DTO.ProductCardItemDTO;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H5;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.theme.lumo.LumoUtility;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ProductCardComponent extends VerticalLayout {

    private static final Logger log = LoggerFactory.getLogger(ProductCardComponent.class);

    private final ProductCardItemDTO productDTO;
    private final PricingService pricingService;
    private final Product productEntity;

    private Image coverImageDisplay;
    private int currentImageIndex = 0;
    private HorizontalLayout imageControlsLayout;

    public ProductCardComponent(ProductCardItemDTO productDTO, PricingService pricingService, Product productEntity) {
        this.productDTO = productDTO;
        this.pricingService = pricingService;
        this.productEntity = productEntity;

        setWidth("320px");
        setHeight("550px");
        getStyle().set("display", "flex");
        getStyle().set("flex-direction", "column");
        getStyle().set("box-shadow", "var(--lumo-box-shadow-s)");
        getStyle().set("border-radius", "var(--lumo-border-radius-l)");
        getStyle().set("overflow", "hidden"); // Crucial para que el contenido no se desborde de los bordes redondeados
        // Asegurar que el fondo del card sea blanco
        getStyle().set("background-color", "var(--lumo-base-color)");


        VerticalLayout imageSection = createImageSection();

        // --- AJUSTE TÍTULO ---
        Div titleContainer = new Div();
        titleContainer.setWidthFull();
        // Padding para que el texto no toque los bordes. TextAlignment.CENTER para centrar el H5 si es más corto.
        titleContainer.addClassNames(LumoUtility.Padding.Horizontal.MEDIUM, LumoUtility.TextAlignment.CENTER);


        H5 headerTitle = new H5(productDTO.getName());
        headerTitle.setWidthFull(); // El H5 ocupa el ancho del titleContainer
        headerTitle.addClassNames(LumoUtility.FontSize.MEDIUM, LumoUtility.Margin.Vertical.SMALL, LumoUtility.TextColor.PRIMARY);
        headerTitle.getStyle().set("white-space", "nowrap");
        headerTitle.getStyle().set("overflow", "hidden"); // Necesario para text-overflow
        headerTitle.getStyle().set("text-overflow", "ellipsis"); // Muestra "..."
        // El text-align: center en el titleContainer debería centrar el H5 si su contenido es más corto que el H5.
        // Si el H5 en sí es más corto que titleContainer, titleContainer lo centrará.
        // Si el texto dentro del H5 es más corto que el H5, el texto se alineará a la izquierda por defecto.
        // Para centrar el texto DENTRO del H5:
        headerTitle.getStyle().set("text-align", "center");
        headerTitle.setTitle(productDTO.getName()); // Tooltip para nombre completo
        titleContainer.add(headerTitle);
        // --- FIN AJUSTE TÍTULO ---


        Div bodyContent = new Div();
        bodyContent.addClassNames(LumoUtility.Padding.Horizontal.MEDIUM, LumoUtility.Padding.Bottom.MEDIUM);
        bodyContent.getStyle().set("flex-grow", "1");
        bodyContent.getStyle().set("overflow-y", "auto"); // Scroll vertical si la descripción es muy larga
        bodyContent.getStyle().set("overflow-x", "hidden"); // Evitar scroll horizontal en el bodyContent
        bodyContent.getStyle().set("background-color", "var(--lumo-base-color)"); // Fondo blanco para el cuerpo


        String rawHtmlFromDto = productDTO.getShortDescription();
        String contentForHtmlComponent;

        if (rawHtmlFromDto == null || rawHtmlFromDto.trim().isEmpty()) {
            contentForHtmlComponent = "<p style='margin:0; text-align: left;'>Sin descripción corta.</p>";
        } else {
            // Envolver en un div con estilos para controlar el contenido interno
            // overflow-wrap: break-word; para cortar palabras largas.
            // text-align: left; para el contenido de la descripción.
            contentForHtmlComponent = "<div style='margin:0; padding:0; overflow-wrap: break-word; word-break: break-word; text-align: left;'>" + rawHtmlFromDto + "</div>";
        }

        Html descriptionHtml = new Html(contentForHtmlComponent);
        descriptionHtml.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.TextColor.SECONDARY);
        descriptionHtml.getStyle().set("min-height", "60px");
        descriptionHtml.getStyle().set("width", "100%");
        descriptionHtml.getStyle().set("display", "block"); // Asegurar que se comporte como bloque
        // descriptionHtml.getStyle().set("overflow-x", "hidden"); // Ocultar desbordamiento horizontal del componente Html mismo


        bodyContent.add(descriptionHtml);
        bodyContent.add(createPriceDisplay());

        HorizontalLayout footerButtons = createFooterButtons();

        add(imageSection, titleContainer, bodyContent, footerButtons);
        setFlexGrow(1, bodyContent);
    }

    private VerticalLayout createImageSection() {
        VerticalLayout imageContainer = new VerticalLayout();
        imageContainer.setPadding(false);
        imageContainer.setSpacing(false);
        imageContainer.setAlignItems(FlexComponent.Alignment.CENTER);
        imageContainer.setHeight("200px");
        imageContainer.setWidthFull();
        imageContainer.getStyle().set("background-color", "var(--lumo-base-color)");

        coverImageDisplay = new Image(productDTO.getMainImageSrc(), productDTO.getName());
        coverImageDisplay.setHeight("calc(100% - 30px)");
        coverImageDisplay.setWidth("auto");
        coverImageDisplay.getStyle().set("object-fit", "contain");
        coverImageDisplay.getStyle().set("max-height", "170px");

        imageContainer.add(coverImageDisplay);

        imageControlsLayout = new HorizontalLayout();
        imageControlsLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        imageControlsLayout.setWidthFull();
        imageControlsLayout.setHeight("30px");
        imageControlsLayout.setAlignItems(FlexComponent.Alignment.CENTER);
        imageControlsLayout.setVisible(false);

        if (productDTO.getAllImageSrcs() != null && productDTO.getAllImageSrcs().size() > 1) {
            Button prevImg = new Button(VaadinIcon.CHEVRON_LEFT_SMALL.create());
            Button nextImg = new Button(VaadinIcon.CHEVRON_RIGHT_SMALL.create());
            prevImg.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY_INLINE);
            nextImg.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY_INLINE);

            prevImg.addClickListener(e -> showPreviousImage());
            nextImg.addClickListener(e -> showNextImage());

            imageControlsLayout.add(prevImg, nextImg);
            imageControlsLayout.setVisible(true);
        }
        imageContainer.add(imageControlsLayout);
        return imageContainer;
    }

    private HorizontalLayout createFooterButtons() {
        Button dailyPricesButton = new Button("P. por Día", VaadinIcon.CALENDAR_CLOCK.create());
        dailyPricesButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        dailyPricesButton.addClickListener(e -> {
            log.info("Botón 'P. por Día' clickeado para producto ID: {}", productDTO.getId());
            showPricingDialog("Planes de Pago Diario", true);
        });

        Button cardPricesButton = new Button("P. Tarjetas", VaadinIcon.CREDIT_CARD.create());
        cardPricesButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        cardPricesButton.addClickListener(e -> {
            log.info("Botón 'P. Tarjetas' clickeado para producto ID: {}", productDTO.getId());
            showPricingDialog("Planes con Tarjeta", false);
        });

        HorizontalLayout footerButtonsLayout = new HorizontalLayout(dailyPricesButton, cardPricesButton);
        footerButtonsLayout.setWidthFull();
        footerButtonsLayout.setPadding(false);
        footerButtonsLayout.setSpacing(true);
        footerButtonsLayout.getStyle().set("padding", "var(--lumo-space-s)");

        footerButtonsLayout.setFlexGrow(1, dailyPricesButton);
        footerButtonsLayout.setFlexGrow(1, cardPricesButton);

        footerButtonsLayout.getStyle().set("border-top", "1px solid var(--lumo-contrast-10pct)");
        return footerButtonsLayout;
    }


    private void showPreviousImage() {
        List<String> images = productDTO.getAllImageSrcs();
        if (images != null && !images.isEmpty()) {
            currentImageIndex = (currentImageIndex - 1 + images.size()) % images.size();
            coverImageDisplay.setSrc(images.get(currentImageIndex));
        }
    }

    private void showNextImage() {
        List<String> images = productDTO.getAllImageSrcs();
        if (images != null && !images.isEmpty()) {
            currentImageIndex = (currentImageIndex + 1) % images.size();
            coverImageDisplay.setSrc(images.get(currentImageIndex));
        }
    }

    private Div createPriceDisplay() {
        Div priceContainer = new Div();
        priceContainer.addClassNames(LumoUtility.Margin.Vertical.SMALL);
        priceContainer.getStyle().set("text-align", "center");

        Span priceSpan = new Span(productDTO.getFormattedPrice());
        priceSpan.addClassNames(LumoUtility.FontSize.LARGE, LumoUtility.FontWeight.BOLD);

        if (productDTO.isOnSale() && productDTO.getFormattedSalePrice() != null) {
            priceSpan.getStyle().set("color", "var(--lumo-success-text-color)");

            Span regularPriceSpan = new Span(productDTO.getFormattedSalePrice());
            regularPriceSpan.getStyle().set("text-decoration", "line-through");
            regularPriceSpan.getStyle().set("color", "var(--lumo-secondary-text-color)");
            regularPriceSpan.getStyle().set("margin-left", "var(--lumo-space-s)");
            regularPriceSpan.addClassNames(LumoUtility.FontSize.SMALL);

            Div priceLine = new Div(priceSpan, regularPriceSpan);
            priceContainer.add(priceLine);

            Span offerLabel = new Span("¡EN OFERTA!");
            offerLabel.getStyle().set("color", "var(--lumo-success-text-color)");
            offerLabel.getStyle().set("font-size", "var(--lumo-font-size-s)");
            offerLabel.getStyle().set("font-weight", "bold");
            offerLabel.getStyle().set("display", "block");
            offerLabel.getStyle().set("margin-top", "var(--lumo-space-xs)");
            priceContainer.add(offerLabel);

        } else {
            priceContainer.add(priceSpan);
        }
        return priceContainer;
    }

    private void showPricingDialog(String title, boolean isDaily) {
        log.debug("showPricingDialog llamado para: {} - Es diario: {}", title, isDaily);
        if (productEntity == null) {
            log.warn("productEntity es nulo en showPricingDialog para producto DTO ID: {}", productDTO.getId());
            Notification.show("Error interno: Información del producto no disponible.", 3000, Notification.Position.MIDDLE);
            return;
        }
        if (productEntity.getPrice() == null) {
            log.warn("Precio base nulo para producto ID: {}", productEntity.getId());
            Notification.show("Precio base no disponible para este producto.", 3000, Notification.Position.MIDDLE);
            return;
        }

        try {
            Map<String, String> allPrices = pricingService.calculateAllPrices(productEntity);
            log.debug("Precios calculados: {}", allPrices);
            Map<String, String> filteredPrices;

            if (isDaily) {
                filteredPrices = allPrices.entrySet().stream()
                        .filter(entry -> entry.getKey().toLowerCase().contains("diaria"))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (v1, v2) -> v1, LinkedHashMap::new));
            } else {
                filteredPrices = allPrices.entrySet().stream()
                        .filter(entry -> entry.getKey().toLowerCase().contains("cuota") && !entry.getKey().toLowerCase().contains("diaria") || entry.getKey().toLowerCase().contains("naranja z"))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (v1, v2) -> v1, LinkedHashMap::new));
            }
            log.debug("Precios filtrados para '{}': {}", title, filteredPrices);

            if (filteredPrices.isEmpty()) {
                log.info("No hay precios filtrados para mostrar en el diálogo '{}'", title);
            }

            PricingDialog dialog = new PricingDialog(title, filteredPrices);
            dialog.open();

        } catch (IllegalStateException e) {
            log.error("IllegalStateException al calcular precios para producto ID {}: {}", productEntity.getId(), e.getMessage());
            Notification.show(e.getMessage(), 4000, Notification.Position.MIDDLE);
        } catch (Exception e) {
            log.error("Excepción general al calcular precios para producto ID {}: {}", productEntity.getId(), e.getMessage(), e);
            Notification.show("Error al calcular precios.", 3000, Notification.Position.MIDDLE);
        }
    }
}