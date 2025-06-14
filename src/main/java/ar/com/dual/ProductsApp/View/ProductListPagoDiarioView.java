// En: D:/ProyectosDual/ProductsApp/src/main/java/ar/com/dual/ProductsApp/View/ProductListPagoDiarioView.java
package ar.com.dual.ProductsApp.View;

import ar.com.dual.ProductsApp.Repository.ProductSpecifications;
import ar.com.dual.ProductsApp.Services.ProductViewService;
import ar.com.dual.ProductsApp.View.DTO.CategoryFilterDTO;
import ar.com.dual.ProductsApp.View.DTO.ProductGridItemDTO;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification; // Import para Notification
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Route(value = "products-daily-payment", layout = MainLayout.class)
@PageTitle("Productos con Pago Diario | Dual Equipamientos")
public class ProductListPagoDiarioView extends VerticalLayout {

    private final ProductViewService productViewService;
    private final Grid<ProductGridItemDTO> grid = new Grid<>(ProductGridItemDTO.class, false);

    private TextField filterText;
    private ComboBox<String> stockFilterComboBox;
    private MultiSelectComboBox<CategoryFilterDTO> categoryFilterComboBox;

    private final String STOCK_ALL = "Todos los Estados";
    private final String STOCK_IN_STOCK = "Con Stock";
    private final String STOCK_OUT_OF_STOCK = "Sin Stock";

    public ProductListPagoDiarioView(ProductViewService productViewService) {
        this.productViewService = productViewService;

        addClassName("product-list-pago-diario-view");
        setSizeFull();
        configureGrid();
        List<CategoryFilterDTO> availableCategories = productViewService.getAvailableCategoriesForFilter();
        add(new H2("Listado de Productos (Planes de Pago Diario)"), createToolbar(availableCategories), grid);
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
        stockFilterComboBox.setValue(STOCK_IN_STOCK); // Por defecto mostrar con stock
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
        // SKU con fuente más pequeña
        grid.addColumn(new ComponentRenderer<>(dto -> {
            Span skuSpan = new Span(dto.getSku());
            skuSpan.getStyle().set("font-size", "var(--lumo-font-size-xs)"); // Fuente aún más pequeña
            return skuSpan;
        })).setHeader("SKU").setSortable(true).setKey("sku").setWidth("100px").setFlexGrow(0);

        // Imagen (un poco más pequeña para filas más delgadas)
        grid.addColumn(new ComponentRenderer<>(dto -> {
            if (dto.getMainImageSrc() != null && !dto.getMainImageSrc().isEmpty() && !"images/placeholder.png".equals(dto.getMainImageSrc())) {
                Image img = new Image(dto.getMainImageSrc(), "Imagen producto " + dto.getName());
                img.setWidth("40px"); // Reducir tamaño
                img.setHeight("40px"); // Reducir tamaño
                img.getStyle().set("object-fit", "cover").set("border-radius", "var(--lumo-border-radius-s)");
                return img;
            }
            Span placeholder = new Span("S/I");
            placeholder.getStyle()
                    .set("display", "flex")
                    .set("align-items", "center")
                    .set("justify-content", "center")
                    .set("width", "40px") // Ajustar al nuevo tamaño
                    .set("height", "40px") // Ajustar al nuevo tamaño
                    .set("font-size", "0.6em") // Más pequeño
                    .set("color", "var(--lumo-contrast-50pct)")
                    .set("border", "1px dashed var(--lumo-contrast-20pct)")
                    .set("border-radius", "var(--lumo-border-radius-s)");
            return placeholder;
        })).setHeader("Imagen").setKey("image").setWidth("70px").setFlexGrow(0);

        // Nombre del Producto
        grid.addColumn(ProductGridItemDTO::getName).setHeader("Producto").setSortable(true).setKey("name").setFlexGrow(2);

        // Stock
        grid.addColumn(ProductGridItemDTO::getStockQuantity).setHeader("Stock").setSortable(true).setKey("stockQuantity").setWidth("70px").setFlexGrow(0).setTextAlign(ColumnTextAlign.END);

        // Nuevas columnas para planes de pago diario
        grid.addColumn(ProductGridItemDTO::getPlan30Dias).setHeader("30 D").setKey("plan30").setTextAlign(ColumnTextAlign.END).setWidth("95px").setFlexGrow(0);
        grid.addColumn(ProductGridItemDTO::getPlan52Dias).setHeader("52 D").setKey("plan52").setTextAlign(ColumnTextAlign.END).setWidth("95px").setFlexGrow(0);
        grid.addColumn(ProductGridItemDTO::getPlan78Dias).setHeader("78 D").setKey("plan78").setTextAlign(ColumnTextAlign.END).setWidth("95px").setFlexGrow(0);
        grid.addColumn(ProductGridItemDTO::getPlan104Dias).setHeader("104 D").setKey("plan104").setTextAlign(ColumnTextAlign.END).setWidth("95px").setFlexGrow(0);
        grid.addColumn(ProductGridItemDTO::getPlan156Dias).setHeader("156 D").setKey("plan156").setTextAlign(ColumnTextAlign.END).setWidth("95px").setFlexGrow(0);
        grid.addColumn(ProductGridItemDTO::getPlan208Dias).setHeader("208 D").setKey("plan208").setTextAlign(ColumnTextAlign.END).setWidth("95px").setFlexGrow(0);

        // Botón WhatsApp
        Grid.Column<ProductGridItemDTO> whatsappColumn = grid.addComponentColumn(dto -> { // Guardar la referencia a la columna
            Button btnWhatsapp = new Button(VaadinIcon.PAPERPLANE.create());
            btnWhatsapp.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY_INLINE);
            btnWhatsapp.getStyle().set("color", "var(--lumo-success-text-color)");
            btnWhatsapp.setTooltipText("Compartir por WhatsApp");
            btnWhatsapp.addClickListener(e -> {
                if (dto.getProductLink() != null && !dto.getProductLink().isEmpty()) {
                    String message = "¡Mira este producto!: " + dto.getName() + " - " + dto.getProductLink();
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
            return btnWhatsapp;
        }).setHeader("").setKey("actionWhatsapp").setWidth("55px").setFlexGrow(0).setTextAlign(ColumnTextAlign.CENTER);

        // Aplicar el borde izquierdo a la columna de WhatsApp para crear el separador
        whatsappColumn.getElement().getStyle().set("border-left", "1px solid var(--lumo-contrast-20pct)");
        // Opcional: Añadir un poco de padding a la izquierda de la celda si el borde está muy pegado al botón
        // Esto se haría con un ClassNameGenerator en la columna o estilando el componente interno.
        // Por ahora, solo el borde.

        // Botón Link a la web
        grid.addComponentColumn(dto -> {
            Button btnLink = new Button(VaadinIcon.LINK.create());
            btnLink.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY_INLINE);
            btnLink.setTooltipText("Ver producto en la web");
            btnLink.addClickListener(e -> {
                if (dto.getProductLink() != null && !dto.getProductLink().isEmpty()) {
                    getUI().ifPresent(ui -> ui.getPage().open(dto.getProductLink(), "_blank"));
                } else {
                    Notification.show("Enlace al producto no disponible.");
                }
            });
            btnLink.setEnabled(dto.getProductLink() != null && !dto.getProductLink().isEmpty());
            return btnLink;
        }).setHeader("").setKey("actionLink").setWidth("55px").setFlexGrow(0).setTextAlign(ColumnTextAlign.CENTER);


        // Estilos modernos y altura
        grid.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_NO_BORDER, GridVariant.LUMO_ROW_STRIPES);
        grid.setAllRowsVisible(false);
        grid.setHeight("calc(100vh - 220px)");

        grid.setMultiSort(true);
        grid.getColumns().forEach(col -> {
            if (!"name".equals(col.getKey())) {
                col.setResizable(true);
            }
        });
    }

    private void updateList() {
        String searchTerm = filterText.getValue();
        String stockFilterValue = stockFilterComboBox.getValue();
        Set<CategoryFilterDTO> selectedCategories = categoryFilterComboBox.getValue();

        Specification<ar.com.dual.ProductsApp.Model.Product> spec = Specification.where(null);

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
}