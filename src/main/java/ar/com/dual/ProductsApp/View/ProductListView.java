package ar.com.dual.ProductsApp.View;

import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Repository.ProductSpecifications;
import ar.com.dual.ProductsApp.Services.ProductViewService; // <-- AÑADIR IMPORT
import ar.com.dual.ProductsApp.View.DTO.ProductGridItemDTO;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image; // <-- AÑADIR IMPORT
import com.vaadin.flow.component.html.Span; // <-- AÑADIR IMPORT
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer; // <-- AÑADIR IMPORT
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.data.jpa.domain.Specification;
import ar.com.dual.ProductsApp.View.DTO.CategoryFilterDTO; // <-- AÑADIR IMPORT
import com.vaadin.flow.component.combobox.MultiSelectComboBox; // <-- AÑADIR IMPORT

import java.util.List;
import java.util.Set; // <-- AÑADIR IMPORT
import java.util.stream.Collectors; // <-- AÑADIR IMPORT

@Route(value = "products", layout = MainLayout.class)
@PageTitle("Productos | Dual Equipamientos")
public class ProductListView extends VerticalLayout {

    private final ProductViewService productViewService;
    private final Grid<ProductGridItemDTO> grid = new Grid<>(ProductGridItemDTO.class, false);

    private TextField filterText;
    private ComboBox<String> stockFilterComboBox;
    private MultiSelectComboBox<CategoryFilterDTO> categoryFilterComboBox; // <-- AÑADIR CAMPO

    private final String STOCK_ALL = "Todos los Estados";
    private final String STOCK_IN_STOCK = "Con Stock";
    private final String STOCK_OUT_OF_STOCK = "Sin Stock";

    public ProductListView(ProductViewService productViewService) {
        this.productViewService = productViewService;

        addClassName("product-list-view");
        setSizeFull();
        configureGrid();
        // Cargar categorías para el ComboBox ANTES de crear el toolbar
        List<CategoryFilterDTO> availableCategories = productViewService.getAvailableCategoriesForFilter();
        add(new H2("Listado de Productos"), createToolbar(availableCategories), grid);
        updateList();
    }

    private HorizontalLayout createToolbar(List<CategoryFilterDTO> availableCategories) { // <-- Pasar categorías
        filterText = new TextField();
        filterText.setPlaceholder("Buscar por nombre o SKU...");
        filterText.setClearButtonVisible(true);
        filterText.setValueChangeMode(ValueChangeMode.LAZY);
        filterText.addValueChangeListener(e -> updateList());

        stockFilterComboBox = new ComboBox<>("Filtrar por Stock");
        stockFilterComboBox.setItems(STOCK_ALL, STOCK_IN_STOCK, STOCK_OUT_OF_STOCK);
        stockFilterComboBox.setValue(STOCK_IN_STOCK);
        stockFilterComboBox.addValueChangeListener(e -> updateList());

        categoryFilterComboBox = new MultiSelectComboBox<>("Categorías"); // <-- INICIALIZAR
        categoryFilterComboBox.setItems(availableCategories);
        categoryFilterComboBox.setItemLabelGenerator(CategoryFilterDTO::getName); // Mostrar nombre en el ComboBox
        // categoryFilterComboBox.setWidth("300px"); // Ajustar ancho si es necesario
        categoryFilterComboBox.addValueChangeListener(e -> updateList());

        HorizontalLayout toolbar = new HorizontalLayout(filterText, stockFilterComboBox, categoryFilterComboBox); // <-- AÑADIR AL TOOLBAR
        toolbar.addClassName("toolbar");
        toolbar.setWidthFull();
        toolbar.setAlignItems(Alignment.BASELINE);
        return toolbar;
    }

    private void configureGrid() {
        // ... (código de configureGrid existente) ...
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
        grid.addColumn(ProductGridItemDTO::getStockStatusApi).setHeader("Estado Stock API").setSortable(true).setKey("stockStatusApi");

        grid.getColumns().forEach(col -> {
            if (!"image".equals(col.getKey())) {
                col.setAutoWidth(true);
            }
        });
        grid.setSizeFull();
    }

    private void updateList() {
        String searchTerm = filterText.getValue();
        String stockFilterValue = stockFilterComboBox.getValue();
        Set<CategoryFilterDTO> selectedCategories = categoryFilterComboBox.getValue(); // <-- OBTENER CATEGORÍAS SELECCIONADAS

        Specification<Product> spec = Specification.where(null);

        if (searchTerm != null && !searchTerm.isEmpty()) {
            spec = spec.and(ProductSpecifications.nameOrSkuContains(searchTerm));
        }

        if (STOCK_IN_STOCK.equals(stockFilterValue)) {
            spec = spec.and(ProductSpecifications.hasStock());
        } else if (STOCK_OUT_OF_STOCK.equals(stockFilterValue)) {
            spec = spec.and(ProductSpecifications.isOutOfStock());
        }

        if (selectedCategories != null && !selectedCategories.isEmpty()) { // <-- APLICAR FILTRO DE CATEGORÍA
            Set<Long> categoryIds = selectedCategories.stream()
                    .map(CategoryFilterDTO::getId)
                    .collect(Collectors.toSet());
            spec = spec.and(ProductSpecifications.inCategories(categoryIds));
        }

        List<ProductGridItemDTO> productDTOs = productViewService.findAllForGrid(spec);
        grid.setItems(productDTOs);

        if (productDTOs.isEmpty() && (
                (searchTerm != null && !searchTerm.isEmpty()) ||
                        !STOCK_ALL.equals(stockFilterValue) ||
                        (selectedCategories != null && !selectedCategories.isEmpty())
        )) {
            // Lógica opcional para mensaje de "no hay resultados"
        }
    }
}