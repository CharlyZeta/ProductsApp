package ar.com.dual.ProductsApp.View;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.util.Map;

public class PricingDialog extends Dialog {

    public PricingDialog(String title, Map<String, String> prices) {
        setHeaderTitle(title);
        setCloseOnEsc(true);
        setCloseOnOutsideClick(true);
        setWidth("400px");

        VerticalLayout content = new VerticalLayout();
        content.setPadding(true);
        content.setSpacing(true);

        if (prices == null || prices.isEmpty()) {
            content.add(new Span("No hay información de precios disponible."));
        } else {
            ProductListView.DescriptionListFlex pricesDl = new ProductListView.DescriptionListFlex(); // Reutilizamos la clase interna
            prices.forEach((planName, price) -> pricesDl.add(planName + ":", price));
            content.add(pricesDl);
        }

        add(content);

        Button closeButton = new Button("Cerrar", e -> close());
        closeButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        getFooter().add(closeButton);
    }
}