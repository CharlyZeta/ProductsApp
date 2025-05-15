// En: D:/ProyectosDual/ProductsApp/src/main/java/ar/com/dual/ProductsApp/View/ProductListView.java
package ar.com.dual.ProductsApp.View;

import ar.com.dual.ProductsApp.Model.Category;
import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Model.ProductImage;
import ar.com.dual.ProductsApp.Repository.ProductSpecifications;
import ar.com.dual.ProductsApp.Services.PricingService;
import ar.com.dual.ProductsApp.Services.ProductViewService;
import ar.com.dual.ProductsApp.View.DTO.CategoryFilterDTO;
import ar.com.dual.ProductsApp.View.DTO.ProductGridItemDTO;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.details.DetailsVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.*;
import java.util.stream.Collectors;

@Route(value = "products", layout = MainLayout.class)
@PageTitle("Productos | Dual Equipamientos")
public class ProductListView extends VerticalLayout {

    private final ProductViewService productViewService;
    private final PricingService pricingService;
    private final Grid<ProductGridItemDTO> grid = new Grid<>(ProductGridItemDTO.class, false);

    private TextField filterText;
    private ComboBox<String> stockFilterComboBox;
    private MultiSelectComboBox<CategoryFilterDTO> categoryFilterComboBox;

    private final String STOCK_ALL = "Todos los Estados";
    private final String STOCK_IN_STOCK = "Con Stock";
    private final String STOCK_OUT_OF_STOCK = "Sin Stock";

    private final NumberFormat currencyFormatter;
    private static final BigDecimal TAX_RATE = new BigDecimal("0.21"); // Ejemplo: 21% IVA

    public ProductListView(ProductViewService productViewService, PricingService pricingService) {
        this.productViewService = productViewService;
        this.pricingService = pricingService;

        Locale argentinaLocale = new Locale("es", "AR");
        this.currencyFormatter = NumberFormat.getCurrencyInstance(argentinaLocale);
        this.currencyFormatter.setMaximumFractionDigits(2);
        this.currencyFormatter.setMinimumFractionDigits(2);

        addClassName("product-list-view");
        setSizeFull();
        configureGrid();
        List<CategoryFilterDTO> availableCategories = productViewService.getAvailableCategoriesForFilter();
        add(new H2("Listado de Productos"), createToolbar(availableCategories), grid);
        updateList();
    }

    private HorizontalLayout createToolbar(List<CategoryFilterDTO> availableCategories) {
        filterText = new TextField();
        filterText.setPlaceholder("Buscar por nombre o SKU...");
        filterText.setClearButtonVisible(true);
        filterText.setValueChangeMode(ValueChangeMode.LAZY);
        filterText.addValueChangeListener(e -> updateList());

        stockFilterComboBox = new ComboBox<>("Filtrar por Stock");
        stockFilterComboBox.setItems(STOCK_ALL, STOCK_IN_STOCK, STOCK_OUT_OF_STOCK);
        stockFilterComboBox.setValue(STOCK_IN_STOCK);
        stockFilterComboBox.addValueChangeListener(e -> updateList());

        categoryFilterComboBox = new MultiSelectComboBox<>("Categorías");
        categoryFilterComboBox.setItems(availableCategories);
        categoryFilterComboBox.setItemLabelGenerator(CategoryFilterDTO::getName);
        categoryFilterComboBox.addValueChangeListener(e -> updateList());

        HorizontalLayout toolbar = new HorizontalLayout(filterText, stockFilterComboBox, categoryFilterComboBox);
        toolbar.addClassName("toolbar");
        toolbar.setWidthFull();
        toolbar.setAlignItems(Alignment.BASELINE);
        return toolbar;
    }

    private void configureGrid() {
        grid.addColumn(new ComponentRenderer<>(dto -> {
            if (dto.getMainImageSrc() != null && !dto.getMainImageSrc().isEmpty()) {
                Image img = new Image(dto.getMainImageSrc(), "Imagen producto " + dto.getName());
                img.setWidth("60px");
                img.setHeight("60px");
                img.getStyle().set("object-fit", "cover");
                return img;
            }
            Span placeholder = new Span("S/I");
            placeholder.getStyle().set("font-size", "0.8em").set("color", "grey");
            return placeholder;
        })).setHeader("Imagen").setKey("image").setAutoWidth(false).setWidth("100px").setFlexGrow(0);

        grid.addColumn(ProductGridItemDTO::getName).setHeader("Nombre").setSortable(true).setKey("name").setFlexGrow(2);
        grid.addColumn(ProductGridItemDTO::getSku).setHeader("SKU").setSortable(true).setKey("sku");
        grid.addColumn(ProductGridItemDTO::getFormattedPrice).setHeader("Precio").setSortable(true).setKey("price");
        grid.addColumn(ProductGridItemDTO::getStockQuantity).setHeader("Stock").setSortable(true).setKey("stockQuantity");
        //grid.addColumn(ProductGridItemDTO::getStockStatusApi).setHeader("Estado Stock API").setSortable(true).setKey("stockStatusApi");

        // Columna con el componente Details
        grid.addComponentColumn(productGridItemDTO -> {
            Details details = new Details();
            details.setSummaryText("Ver Detalles");
            details.addThemeVariants(DetailsVariant.REVERSE, DetailsVariant.SMALL); // Estilos opcionales

            // Listener para cargar el contenido cuando se abre
            details.addOpenedChangeListener(event -> {
                if (event.isOpened() && details.getContent().count() == 0) {
                    if (productGridItemDTO.getId() == null) {
                        details.setContent(new Span("ID de producto no disponible."));
                        return;
                    }
                    try {
                        Product fullProduct = productViewService.findProductByIdForDetailView(productGridItemDTO.getId());
                        details.setContent(createProductDetailContentLayout(fullProduct));
                    } catch (NoSuchElementException ex) {
                        details.setContent(new Span("Producto no encontrado."));
                        Notification.show(ex.getMessage(), 3000, Notification.Position.MIDDLE);
                    } catch (Exception ex) {
                        details.setContent(new Span("Error al cargar detalles."));
                        Notification.show("Error al cargar detalles del producto.", 3000, Notification.Position.MIDDLE);
                        // log.error("Error al cargar contenido de Details para producto ID {}: {}", productGridItemDTO.getId(), ex.getMessage(), ex);
                    }
                }
            });
            return details;
        }).setHeader("Detalles").setKey("details").setFlexGrow(1).setWidth("150px");

        grid.addComponentColumn(productGridItemDTO -> {
            Details pricingDetails = new Details();
            pricingDetails.setSummaryText("Planes de Pago");
            pricingDetails.addThemeVariants(DetailsVariant.REVERSE, DetailsVariant.SMALL, DetailsVariant.FILLED); // Estilo un poco diferente

            pricingDetails.addOpenedChangeListener(event -> {
                if (event.isOpened() && pricingDetails.getContent().count() == 0) { // Carga perezosa
                    if (productGridItemDTO.getId() == null) {
                        pricingDetails.setContent(new Span("ID de producto no disponible."));
                        return;
                    }
                    try {
                        Product fullProduct = productViewService.findProductByIdForDetailView(productGridItemDTO.getId());

                        // Verificar si el producto tiene precio base antes de calcular
                        if (fullProduct.getPrice() == null || fullProduct.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                            pricingDetails.setContent(new Span("Precio base no disponible para calcular planes."));
                            return;
                        }

                        Map<String, String> calculatedPrices = pricingService.calculateAllPrices(fullProduct);
                        pricingDetails.setContent(createPricingDetailsContentLayout(calculatedPrices));

                    } catch (NoSuchElementException ex) {
                        pricingDetails.setContent(new Span("Producto no encontrado."));
                        Notification.show(ex.getMessage(), 3000, Notification.Position.MIDDLE);
                    } catch (IllegalStateException ex) { // Captura específica para errores de PricingService
                        pricingDetails.setContent(new Span(ex.getMessage())); // Muestra el mensaje del servicio
                        Notification.show(ex.getMessage(), 4000, Notification.Position.MIDDLE);
                    }
                    catch (Exception ex) {
                        pricingDetails.setContent(new Span("Error al calcular precios."));
                        Notification.show("Error al calcular planes de pago.", 3000, Notification.Position.MIDDLE);
                        // log.error("Error al cargar contenido de PricingDetails para producto ID {}: {}", productGridItemDTO.getId(), ex.getMessage(), ex);
                    }
                }
            });
            return pricingDetails;
        }).setHeader("Precios").setKey("pricingDetails").setFlexGrow(1).setWidth("150px");

        grid.getColumns().forEach(col -> {
            if (!"image".equals(col.getKey()) && !"details".equals(col.getKey())) {
                col.setAutoWidth(true);
            }
        });
        grid.setSizeFull();
    }

    private VerticalLayout createProductDetailContentLayout(Product product) {
        VerticalLayout contentLayout = new VerticalLayout();
        contentLayout.setSpacing(false); // Menos espaciado para contenido compacto
        contentLayout.setPadding(false);
        contentLayout.getStyle().set("padding-left", "var(--lumo-space-m)"); // Indentación para el contenido
        contentLayout.setWidthFull();

        // Sección de Imágenes (Carrusel Simple)
        contentLayout.add(createImageCarouselSectionForDetails(product));
        contentLayout.add(new Hr());

        // Sección de Información Básica
        DescriptionListFlex basicInfoDl = new DescriptionListFlex();
        basicInfoDl.add("SKU: ", product.getSku() != null ? product.getSku() : "N/A");

        if (product.getShortDescription() != null && !product.getShortDescription().isEmpty()) {
            basicInfoDl.add("Resumen: ", product.getShortDescription());
        }
        contentLayout.add(basicInfoDl);

        if (product.getDescription() != null && !product.getDescription().isEmpty()) {
            Div descriptionDiv = new Div();
            descriptionDiv.getElement().setProperty("innerHTML", product.getDescription());
            descriptionDiv.getStyle()
                    .set("max-height", "100px") // Más compacto para el Details
                    .set("overflow-y", "auto")
                    .set("font-size", "var(--lumo-font-size-s)")
                    .set("margin-top", "var(--lumo-space-s)");
            contentLayout.add(new H6("Descripción Completa: "), descriptionDiv);
        }
        contentLayout.add(new Hr());


        // Sección de Atributos
        if (product.getAttributes() != null && !product.getAttributes().isEmpty()) {
            contentLayout.add(new H6("Características:"));
            DescriptionListFlex attributesDl = new DescriptionListFlex();
            product.getAttributes().forEach(attributesDl::add);
            contentLayout.add(attributesDl);
            contentLayout.add(new Hr());
        }

        // Sección de Categorías
        if (product.getCategories() != null && !product.getCategories().isEmpty()) {
            contentLayout.add(new H6("Categorías:"));
            String categoriesString = product.getCategories().stream()
                    .map(Category::getName)
                    .collect(Collectors.joining(", "));
            contentLayout.add(new Span(categoriesString));
            contentLayout.add(new Hr());
        }

        // Sección de Cálculo de Precios
        //contentLayout.add(createPriceCalculationSectionForDetails(product));
        //contentLayout.add(new Hr());

        // Botones al pie del contenido del Details
        HorizontalLayout footerButtons = new HorizontalLayout();
        footerButtons.setSpacing(true);
        footerButtons.setJustifyContentMode(FlexComponent.JustifyContentMode.END); // Alinea a la derecha
        footerButtons.setWidthFull();

        /*
        Button editButton = new Button("Editar", VaadinIcon.EDIT.create());
        editButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        editButton.addClickListener(e -> Notification.show("Editar: " + product.getName()));

        Button addToCartButton = new Button("Añadir al Carrito", VaadinIcon.CART.create());
        addToCartButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
        addToCartButton.addClickListener(e -> Notification.show("Añadido al carrito: " + product.getName()));

        footerButtons.add(editButton, addToCartButton);
        contentLayout.add(footerButtons);
        */
        return contentLayout;
    }

    private VerticalLayout createImageCarouselSectionForDetails(Product product) {
        VerticalLayout imageSection = new VerticalLayout();
        imageSection.setAlignItems(FlexComponent.Alignment.CENTER);
        imageSection.setSpacing(false);
        imageSection.setPadding(false);
        imageSection.getStyle().set("margin-bottom", "var(--lumo-space-s)");


        List<ProductImage> allImages = product.getImages().stream()
                .filter(img -> img.getSrc() != null && !img.getSrc().isEmpty())
                .sorted(Comparator.comparing(ProductImage::getPosition, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        Image displayedImage = new Image();
        displayedImage.setMaxWidth("100%");
        displayedImage.setMaxHeight("200px"); // Más compacto para Details
        displayedImage.getStyle().set("object-fit", "contain");

        final int[] currentImageIndex = {0};

        Button prevButton = new Button(VaadinIcon.CHEVRON_LEFT_SMALL.create());
        prevButton.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY_INLINE);
        Button nextButton = new Button(VaadinIcon.CHEVRON_RIGHT_SMALL.create());
        nextButton.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY_INLINE);
        Span imageCounter = new Span();
        imageCounter.getStyle().set("font-size", "var(--lumo-font-size-s)");

        Runnable updateImageDisplay = () -> {
            if (allImages.isEmpty() || currentImageIndex[0] < 0 || currentImageIndex[0] >= allImages.size()) {
                displayedImage.setSrc("images/placeholder.png"); // Asegúrate que esta imagen exista en 'src/main/resources/META-INF/resources/images/'
                displayedImage.setAlt("No disponible");
                prevButton.setEnabled(false);
                nextButton.setEnabled(false);
                imageCounter.setText("0 / " + allImages.size());
                return;
            }
            ProductImage currentImg = allImages.get(currentImageIndex[0]);
            displayedImage.setSrc(currentImg.getSrc());
            displayedImage.setAlt(currentImg.getAlt() != null ? currentImg.getAlt() : product.getName());
            prevButton.setEnabled(allImages.size() > 1);
            nextButton.setEnabled(allImages.size() > 1);
            imageCounter.setText((currentImageIndex[0] + 1) + " / " + allImages.size());
        };

        prevButton.addClickListener(e -> {
            if (!allImages.isEmpty()) {
                currentImageIndex[0] = (currentImageIndex[0] - 1 + allImages.size()) % allImages.size();
                updateImageDisplay.run();
            }
        });
        nextButton.addClickListener(e -> {
            if (!allImages.isEmpty()) {
                currentImageIndex[0] = (currentImageIndex[0] + 1) % allImages.size();
                updateImageDisplay.run();
            }
        });

        if (!allImages.isEmpty()) {
            Optional<ProductImage> primaryOpt = allImages.stream().filter(img -> Boolean.TRUE.equals(img.getIsPrimary())).findFirst();
            if (primaryOpt.isPresent()) {
                currentImageIndex[0] = allImages.indexOf(primaryOpt.get());
                if (currentImageIndex[0] == -1) currentImageIndex[0] = 0;
            } else {
                currentImageIndex[0] = 0;
            }
        }
        updateImageDisplay.run(); // Carga inicial

        HorizontalLayout controls = new HorizontalLayout(prevButton, imageCounter, nextButton);
        controls.setAlignItems(FlexComponent.Alignment.CENTER);
        controls.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        controls.setWidthFull();
        controls.getStyle().set("margin-top", "var(--lumo-space-xs)");

        imageSection.add(displayedImage, controls);
        return imageSection;
    }

    private VerticalLayout createPriceCalculationSectionForDetails(Product product) {
        VerticalLayout priceSection = new VerticalLayout();
        priceSection.setSpacing(false); // Compacto
        priceSection.setPadding(false);
        priceSection.add(new H6("Cálculo de Precios:"));

        BigDecimal basePrice = product.getPrice() != null ? product.getPrice() : BigDecimal.ZERO;
        Span basePriceText = new Span("Precio Base: " + currencyFormatter.format(basePrice));
        basePriceText.getStyle().set("font-weight", "bold").set("font-size", "var(--lumo-font-size-s)");

        NumberField discountField = new NumberField("Descuento");
        discountField.setValue(0.0);
        discountField.setMin(0);
        discountField.setMax(100);
        discountField.setStep(1);
        discountField.setSuffixComponent(new Span("%"));
        discountField.getStyle().set("font-size", "var(--lumo-font-size-s)");
        discountField.setWidth("120px");


        Checkbox taxCheckbox = new Checkbox("IVA (21%)");
        taxCheckbox.getStyle().set("font-size", "var(--lumo-font-size-s)");

        Span finalPriceSpan = new Span();
        finalPriceSpan.getStyle().set("font-size", "var(--lumo-font-size-m)").set("font-weight", "bold");

        Runnable calculateAndDisplay = () -> {
            BigDecimal currentBasePrice = product.getPrice() != null ? product.getPrice() : BigDecimal.ZERO;
            BigDecimal discountedPrice = currentBasePrice;
            Double discountPercentage = discountField.getValue();

            if (discountPercentage != null && discountPercentage > 0) {
                BigDecimal discountMultiplier = BigDecimal.ONE.subtract(BigDecimal.valueOf(discountPercentage / 100.0));
                discountedPrice = currentBasePrice.multiply(discountMultiplier);
            }

            BigDecimal finalPriceValue = discountedPrice;
            if (taxCheckbox.getValue()) {
                finalPriceValue = discountedPrice.multiply(BigDecimal.ONE.add(TAX_RATE));
            }
            finalPriceSpan.setText("Precio Final: " + currencyFormatter.format(finalPriceValue.setScale(2, RoundingMode.HALF_UP)));
        };

        discountField.addValueChangeListener(e -> calculateAndDisplay.run());
        taxCheckbox.addValueChangeListener(e -> calculateAndDisplay.run());

        HorizontalLayout priceInputsLayout = new HorizontalLayout(discountField, taxCheckbox);
        priceInputsLayout.setAlignItems(Alignment.BASELINE);

        priceSection.add(basePriceText, priceInputsLayout, finalPriceSpan);
        calculateAndDisplay.run();
        return priceSection;
    }

    private VerticalLayout createPricingDetailsContentLayout(Map<String, String> calculatedPrices) {
        VerticalLayout contentLayout = new VerticalLayout();
        contentLayout.setSpacing(false);
        contentLayout.setPadding(false);
        contentLayout.getStyle().set("padding-left", "var(--lumo-space-m)");
        contentLayout.setWidthFull();

        if (calculatedPrices == null || calculatedPrices.isEmpty()) {
            contentLayout.add(new Span("No hay planes de pago disponibles para mostrar."));
            return contentLayout;
        }

        // Usaremos la clase auxiliar DescriptionListFlex para mostrar los precios
        DescriptionListFlex pricesDl = new DescriptionListFlex();
        pricesDl.getStyle().set("margin-top", "var(--lumo-space-xs)"); // Un poco de margen superior

        // Podrías agruparlos si quieres (ej. "Tarjetas de Crédito", "Pagos Diarios")
        // Por ahora, los mostramos todos directamente.
        calculatedPrices.forEach((planName, price) -> {
            pricesDl.add(planName + ":", price);
        });

        contentLayout.add(pricesDl);

        // Aquí podrías agregar más información o botones específicos para los precios si fuera necesario
        // Por ejemplo, un botón "Solicitar financiación" o similar.

        return contentLayout;
    }

    private void updateList() {
        String searchTerm = filterText.getValue();
        String stockFilterValue = stockFilterComboBox.getValue();
        Set<CategoryFilterDTO> selectedCategories = categoryFilterComboBox.getValue();

        Specification<Product> spec = Specification.where(null);

        if (searchTerm != null && !searchTerm.isEmpty()) {
            spec = spec.and(ProductSpecifications.nameOrSkuContains(searchTerm));
        }

        if (STOCK_IN_STOCK.equals(stockFilterValue)) {
            spec = spec.and(ProductSpecifications.hasStock());
        } else if (STOCK_OUT_OF_STOCK.equals(stockFilterValue)) {
            spec = spec.and(ProductSpecifications.isOutOfStock());
        }

        if (selectedCategories != null && !selectedCategories.isEmpty()) {
            Set<Long> categoryIds = selectedCategories.stream()
                    .map(CategoryFilterDTO::getId)
                    .collect(Collectors.toSet());
            spec = spec.and(ProductSpecifications.inCategories(categoryIds));
        }

        List<ProductGridItemDTO> productDTOs = productViewService.findAllForGrid(spec);
        grid.setItems(productDTOs);
    }

    // Clase auxiliar para mostrar pares de término/descripción de forma flexible
    // Puedes moverla a un paquete utils si la reutilizas
    public static class DescriptionListFlex extends VerticalLayout {
        public DescriptionListFlex() {
            setSpacing(false);
            setPadding(false);
            getStyle().set("font-size", "var(--lumo-font-size-s)");
        }

        public void add(String term, String description) {
            if (description == null || description.isBlank()) return; // No añadir si la descripción está vacía

            HorizontalLayout item = new HorizontalLayout();
            item.setSpacing(false);
            Span termSpan = new Span(term + " "); // Añadir espacio después del término
            termSpan.getStyle().set("font-weight", "600"); // Semibold
            Span descSpan = new Span(description);
            item.add(termSpan, descSpan);
            add(item);
        }

        // Sobrecarga para Map.Entry (usado para atributos)
        public void add(Map.Entry<String, String> entry) {
            add(entry.getKey() + ":", entry.getValue());
        }
    }
}