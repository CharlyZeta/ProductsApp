package ar.com.dual.CustomersApp.View.Component;

import ar.com.dual.CustomersApp.View.DTO.CustomerRowDTO;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.theme.lumo.LumoUtility;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class CustomerRow extends VerticalLayout {

    private final Div detailsSection;
    private final Icon expandIcon; // El icono que cambia

    public CustomerRow(CustomerRowDTO customer) {
        // El icono se crea aquí, con su estado inicial.
        this.expandIcon = VaadinIcon.PLUS.create();

        // Contenedor principal de la fila
        addClassNames(LumoUtility.Background.BASE, LumoUtility.BorderRadius.LARGE, LumoUtility.BoxShadow.SMALL);
        setPadding(false);
        setSpacing(false);
        setWidthFull();

        // --- Cabecera de la Fila (siempre visible) ---
        HorizontalLayout header = createHeader(customer);
        detailsSection = createDetailsSection(customer);

        // El evento de clic en toda la cabecera llama a toggleDetails
        header.addClickListener(e -> toggleDetails());

        add(header, detailsSection);
    }

    private void toggleDetails() {
        detailsSection.setVisible(!detailsSection.isVisible());
        // ******** CORRECCIÓN AQUÍ ********
        // Usamos el método setIcon() de la instancia expandIcon
        if (detailsSection.isVisible()) {
            // El icono para "contraer" o "menos"
            expandIcon.setIcon(VaadinIcon.MINUS); // ¡Así de simple!
        } else {
            // El icono para "expandir" o "más"
            expandIcon.setIcon(VaadinIcon.PLUS); // ¡Así de simple!
        }
    }

    private HorizontalLayout createHeader(CustomerRowDTO customer) {
        HorizontalLayout headerLayout = new HorizontalLayout();
        headerLayout.setWidthFull();
        headerLayout.setPadding(true);
        headerLayout.setAlignItems(FlexComponent.Alignment.CENTER);
        headerLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        headerLayout.getStyle().set("cursor", "pointer");

        // --- Lado Izquierdo: ID, Nombre, Agente ---
        HorizontalLayout infoLayout = new HorizontalLayout();
        infoLayout.setAlignItems(FlexComponent.Alignment.CENTER);
        infoLayout.setSpacing(true);

        Span idSpan = new Span(String.valueOf(customer.getId()));
        idSpan.addClassNames(LumoUtility.FontWeight.MEDIUM, LumoUtility.TextColor.BODY);
        idSpan.getStyle().set("width", "4rem"); // w-16

        Span nameSpan = new Span(customer.getFullName());
        nameSpan.addClassNames(LumoUtility.TextColor.SECONDARY);
        nameSpan.getStyle().set("min-width", "0"); // min-w-0

        Span agentSpan = new Span(customer.getAgentName());
        agentSpan.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.TextColor.TERTIARY);
        agentSpan.getStyle().set("width", "80px"); // table-cell-narrow

        infoLayout.add(idSpan, nameSpan, agentSpan);
        infoLayout.setFlexGrow(1, nameSpan);

        // --- Lado Derecho: Botón de expandir ---
        // Usamos el campo 'expandIcon' que ya fue inicializado
        Button expandButton = new Button(this.expandIcon);
        expandButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON);
        expandButton.addClassName(LumoUtility.TextColor.PRIMARY);

        headerLayout.add(infoLayout, expandButton);
        return headerLayout;
    }

    private Div createDetailsSection(CustomerRowDTO customer) {
        Div detailsContainer = new Div();
        detailsContainer.setVisible(false); // Oculto por defecto
        detailsContainer.addClassNames(LumoUtility.Padding.LARGE, LumoUtility.Border.TOP, LumoUtility.BorderColor.CONTRAST_10);

        // Grid para los detalles
        Div grid = new Div();
        grid.addClassNames(LumoUtility.Display.GRID, LumoUtility.Grid.Column.COLUMNS_1, LumoUtility.Gap.MEDIUM);

        // Emulación de Breakpoint.Small.GRID_COLUMNS_2
        grid.addClassNames("sm:grid-cols-2");

        grid.add(createDetailItem("Domicilio Personal:", customer.getPersonalAddress()));
        grid.add(createDetailItem("Domicilio Comercial:", customer.getBusinessAddress()));
        grid.add(createDetailItem("Teléfono:", customer.getPhone()));
        grid.add(createDetailItem("Email:", customer.getEmail()));
        grid.add(createDetailItem("Cantidad de Ventas:", String.valueOf(customer.getSalesCount())));
        grid.add(createRatingItem(customer.getRating()));

        // Botones de acción
        HorizontalLayout actions = new HorizontalLayout();
        actions.addClassNames(LumoUtility.Margin.Top.MEDIUM, LumoUtility.Gap.MEDIUM);

        Button whatsappButton = createWhatsappButton(customer.getPhone());
        Button salesNoteButton = createSalesNoteButton();

        actions.add(whatsappButton, salesNoteButton);

        detailsContainer.add(grid, actions);
        return detailsContainer;
    }

    private Div createDetailItem(String label, String value) {
        Span labelSpan = new Span(label);
        labelSpan.addClassName(LumoUtility.FontWeight.BOLD);
        return new Div(labelSpan, new Span(" " + (value != null ? value : "N/A")));
    }

    private Div createRatingItem(CustomerRowDTO.CustomerRating rating) {
        Span labelSpan = new Span("Calificación:");
        labelSpan.addClassName(LumoUtility.FontWeight.BOLD);

        Span ratingBadge = new Span();
        ratingBadge.getStyle()
                .set("padding", "2px 6px")
                .set("border-radius", "4px")
                .set("font-size", "0.8rem");

        if (rating != null) {
            switch (rating) {
                case GOOD:
                    ratingBadge.setText("Bueno");
                    ratingBadge.addClassName("rating-green");
                    break;
                case REGULAR:
                    ratingBadge.setText("Regular");
                    ratingBadge.addClassName("rating-yellow");
                    break;
                case BAD:
                    ratingBadge.setText("Malo");
                    ratingBadge.addClassName("rating-red");
                    break;
            }
        } else {
            ratingBadge.setText("N/A");
            ratingBadge.addClassName("rating-gray"); // Podrías añadir un estilo para 'no disponible'
        }

        return new Div(labelSpan, new Span(" "), ratingBadge);
    }

    private Button createWhatsappButton(String phone) {
        Image whatsappIcon = new Image("https://lh3.googleusercontent.com/aida-public/AB6AXuDb8T0CAerQCF5BNzC53tlBCWaUjLu7d2SZWw5GLklrX3vzgDo7f1UDX1lCG5nFUqnhxzKocWTToT9YeAOKC1J05qW7ZgQ6fHA0KD7z4WIjnU46TPcHLr1U0a1X2gqJ1CzpGTtOo9joKnwePpxkcmkQ4VFT1LFIAJb-2SxM_Oq3Qv4d-uJx1oyu47l66G26MuxjF0okgmd2cVooh3S7JInW_JMa66zrNbQ9VexniwHA74CgJUTMeUBI8Seg8z-3GJvZkvwoUJLXEQ", "WhatsApp");
        whatsappIcon.setWidth("20px");
        whatsappIcon.setHeight("20px");

        Button button = new Button(whatsappIcon);
        button.addClassNames("bg-green-500", "text-white", "rounded-full");
        button.addThemeVariants(ButtonVariant.LUMO_ICON);
        button.setTooltipText("Compartir por WhatsApp");
        button.setEnabled(phone != null && !phone.isBlank());

        button.addClickListener(e -> {
            if (phone == null || phone.isBlank()) {
                Notification.show("Número de teléfono no válido.");
                return;
            }
            String message = "Hola, te contacto por...";
            String encodedMessage = URLEncoder.encode(message, StandardCharsets.UTF_8);
            String cleanPhone = phone.replaceAll("[^0-9]", "");
            getUI().ifPresent(ui -> ui.getPage().open("https://wa.me/" + cleanPhone + "?text=" + encodedMessage, "_blank"));
        });
        return button;
    }

    private Button createSalesNoteButton() {
        // CORRECCIÓN: Cambiado RECEIPT por CLIPBOARD_TEXT
        Button button = new Button(VaadinIcon.CLIPBOARD_TEXT.create());
        button.addClassNames("bg-blue-500", "text-white", "rounded-full");
        button.addThemeVariants(ButtonVariant.LUMO_ICON);
        button.setTooltipText("Crear Nota de Venta");
        button.addClickListener(e -> Notification.show("Funcionalidad 'Nota de Venta' no implementada."));
        return button;
    }
}
