// D:/ProyectosDual/ProductsApp/src/main/java/ar/com/dual/ProductsApp/View/ProductCardView.java
package ar.com.dual.ProductsApp.View;

import ar.com.dual.ProductsApp.Model.Product;
import ar.com.dual.ProductsApp.Repository.ProductSpecifications;
import ar.com.dual.ProductsApp.Services.PricingService;
import ar.com.dual.ProductsApp.Services.ProductViewService;
import ar.com.dual.ProductsApp.View.DTO.CategoryFilterDTO;
import ar.com.dual.ProductsApp.View.DTO.ProductCardItemDTO;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Route(value = "product-cards", layout = MainLayout.class)
@PageTitle("Productos (Tarjetas) | Dual Equipamientos")
public class ProductCardView extends VerticalLayout {

    private final ProductViewService productViewService;
    private final PricingService pricingService;

    private TextField filterText;
    private ComboBox<String> stockFilterComboBox;
    private MultiSelectComboBox<CategoryFilterDTO> categoryFilterComboBox;

    private final String STOCK_ALL = "Todos los Estados";
    private final String STOCK_IN_STOCK = "Con Stock";
    private final String STOCK_OUT_OF_STOCK = "Sin Stock";

    private FlexLayout cardContainer;

    public ProductCardView(ProductViewService productViewService, PricingService pricingService) {
        this.productViewService = productViewService;
        this.pricingService = pricingService;

        addClassName("product-card-view");
        setSizeFull();

        List<CategoryFilterDTO> availableCategories = productViewService.getAvailableCategoriesForFilter();
        add(new H2("Catálogo de Productos"), createToolbar(availableCategories));

        cardContainer = new FlexLayout();
        cardContainer.setFlexWrap(FlexLayout.FlexWrap.WRAP); // Para que las tarjetas fluyan
        cardContainer.setJustifyContentMode(FlexComponent.JustifyContentMode.START); // o SPACE_AROUND
        cardContainer.getStyle().set("gap", "var(--lumo-space-l)"); // Espacio entre tarjetas
        cardContainer.setWidthFull();

        Scroller scroller = new Scroller(cardContainer);
        scroller.setSizeFull();
        add(scroller);
        expand(scroller); // Para que el scroller ocupe el espacio restante

        updateProductCards();
    }

    private HorizontalLayout createToolbar(List<CategoryFilterDTO> availableCategories) {
        filterText = new TextField();
        filterText.setPlaceholder("Buscar por nombre o SKU...");
        filterText.setClearButtonVisible(true);
        filterText.setValueChangeMode(ValueChangeMode.LAZY);
        filterText.addValueChangeListener(e -> updateProductCards());

        stockFilterComboBox = new ComboBox<>("Filtrar por Stock");
        stockFilterComboBox.setItems(STOCK_ALL, STOCK_IN_STOCK, STOCK_OUT_OF_STOCK);
        stockFilterComboBox.setValue(STOCK_IN_STOCK);
        stockFilterComboBox.addValueChangeListener(e -> updateProductCards());

        categoryFilterComboBox = new MultiSelectComboBox<>("Categorías");
        categoryFilterComboBox.setItems(availableCategories);
        categoryFilterComboBox.setItemLabelGenerator(CategoryFilterDTO::getName);
        categoryFilterComboBox.addValueChangeListener(e -> updateProductCards());

        HorizontalLayout toolbar = new HorizontalLayout(filterText, stockFilterComboBox, categoryFilterComboBox);
        toolbar.addClassName("toolbar");
        toolbar.setWidthFull();
        toolbar.setAlignItems(Alignment.BASELINE);
        return toolbar;
    }

    private void updateProductCards() {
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

        // Obtener los DTOs para las tarjetas
        List<ProductCardItemDTO> productCardItems = productViewService.findAllForCardView(spec);

        cardContainer.removeAll();
        if (productCardItems.isEmpty()) {
            cardContainer.add(new Div(new Span("No se encontraron productos con los filtros seleccionados.")));
        } else {
            productCardItems.forEach(dto -> {
                // Necesitamos la entidad Product completa para PricingService
                // Esto podría optimizarse si PricingService solo necesita el precio base.
                // Por ahora, lo cargamos. Si es un problema de rendimiento, se puede revisar.
                try {
                    Product fullProduct = productViewService.findProductByIdForDetailView(dto.getId());
                    ProductCardComponent cardComponent = new ProductCardComponent(dto, pricingService, fullProduct);
                    cardContainer.add(cardComponent);
                } catch (Exception e) {
                    // Log error, tal vez mostrar una tarjeta de error simple
                    System.err.println("Error al crear tarjeta para producto ID " + dto.getId() + ": " + e.getMessage());
                }
            });
        }
    }
}