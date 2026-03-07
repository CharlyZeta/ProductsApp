package ar.com.dual.CustomersApp.View.Component;

import ar.com.dual.CustomersApp.View.DTO.CustomerCardItemDTO;
import ar.com.dual.CustomersApp.View.DTO.CustomerCardItemDTO.CustomerRating;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H6;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.theme.lumo.LumoUtility;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class CustomerCardComponent extends Div {

    private final CustomerCardItemDTO customerDTO;
    private VerticalLayout detailsSection;
    private Button expandButton;
    private Icon expandIcon;

    public CustomerCardComponent(CustomerCardItemDTO customerDTO) {
        this.customerDTO = customerDTO;
        addClassName("customer-card");
        getStyle()
                .set("border-bottom", "1px solid var(--lumo-contrast-10pct)") // Mimic border-b
                .set("background-color", "var(--lumo-base-color)"); // Mimic background-white

        add(createSummarySection());
        add(createDetailsSection()); // Esta sección estará oculta por defecto
    }

    private HorizontalLayout createSummarySection() {
        HorizontalLayout summaryLayout = new HorizontalLayout();
        summaryLayout.setAlignItems(FlexComponent.Alignment.CENTER);
        summaryLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        summaryLayout.setWidthFull();
        summaryLayout.setPadding(true); // p-4 py-3
        summaryLayout.setHeight("72px"); // min-h-[72px]

        VerticalLayout infoLayout = new VerticalLayout();
        infoLayout.setPadding(false);
        infoLayout.setSpacing(false);
        infoLayout.getStyle().set("overflow", "hidden").set("flex-grow", "1"); // flex-grow overflow-hidden

        Span nameId = new Span(customerDTO.getId() + " - " + customerDTO.getFullName());
        // CORRECCIÓN DE ESTILO: El nombre del cliente es más importante, usemos BASE en lugar de SMALL
        nameId.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.FontWeight.MEDIUM, LumoUtility.TextColor.PRIMARY);
        nameId.getStyle().set("white-space", "nowrap").set("overflow", "hidden").set("text-overflow", "ellipsis"); // truncate

        Span zoneAgent = new Span(customerDTO.getZoneAndAgent());
        zoneAgent.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.TextColor.SECONDARY);
        zoneAgent.getStyle().set("white-space", "nowrap").set("overflow", "hidden").set("text-overflow", "ellipsis"); // truncate

        infoLayout.add(nameId, zoneAgent);

        expandIcon = VaadinIcon.ANGLE_DOWN.create(); // Icono inicial
        expandButton = new Button(expandIcon);
        expandButton.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY_INLINE);
        expandButton.addClassNames(LumoUtility.TextColor.PRIMARY); // text-[var(--primary-color)]
        expandButton.getStyle().set("flex-shrink", "0"); // shrink-0
        expandButton.addClickListener(e -> toggleDetails());

        summaryLayout.add(infoLayout, expandButton);
        return summaryLayout;
    }

    private VerticalLayout createDetailsSection() {
        detailsSection = new VerticalLayout();
        detailsSection.setPadding(true); // px-4 pb-4 pt-2
        detailsSection.setSpacing(true); // space-y-3
        detailsSection.addClassNames(LumoUtility.Background.CONTRAST_5); // Un poco más sutil que CONTRAST_50
        detailsSection.setVisible(false); // Oculto por defecto

        // Dirección Personal
        detailsSection.add(createDetailEntry("Personal Address", customerDTO.getPersonalAddress()));

        // Dirección de Negocio
        detailsSection.add(createDetailEntry("Business Address", customerDTO.getBusinessAddress()));

        // Teléfono y Email (grid-cols-2)
        HorizontalLayout contactLayout = new HorizontalLayout();
        contactLayout.setWidthFull();
        contactLayout.setSpacing(true); // gap-3
        contactLayout.add(createDetailEntryWithAction("Phone", customerDTO.getPhone(), VaadinIcon.PHONE.create(), "tel:" + customerDTO.getPhone()));
        contactLayout.add(createDetailEntryWithAction("Email", customerDTO.getEmail(), VaadinIcon.ENVELOPE.create(), "mailto:" + customerDTO.getEmail()));
        detailsSection.add(contactLayout);

        // Monto de Ventas y Calificación
        HorizontalLayout salesInfoLayout = new HorizontalLayout();
        salesInfoLayout.setWidthFull();
        salesInfoLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        salesInfoLayout.setAlignItems(FlexComponent.Alignment.CENTER); // items-center

        VerticalLayout salesAmountLayout = new VerticalLayout();
        salesAmountLayout.setPadding(false);
        salesAmountLayout.setSpacing(false);
        salesAmountLayout.add(createDetailHeader("Sales Amount"));
        Span salesAmountSpan = new Span(customerDTO.getFormattedSalesAmount());
        salesAmountSpan.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.FontWeight.SEMIBOLD, LumoUtility.TextColor.PRIMARY);
        salesAmountLayout.add(salesAmountSpan);
        salesInfoLayout.add(salesAmountLayout);

        salesInfoLayout.add(createSalesRatingBadge(customerDTO.getSalesRating()));
        detailsSection.add(salesInfoLayout);

        // Botones de Acción (Share, Sales Note)
        Div buttonSeparator = new Div();
        buttonSeparator.addClassNames(LumoUtility.Border.TOP, LumoUtility.BorderColor.CONTRAST_10); // border-t border-[var(--background-light)]
        buttonSeparator.getStyle().set("padding-top", "var(--lumo-space-s)"); // pt-2
        buttonSeparator.setWidthFull();

        HorizontalLayout actionButtonsLayout = new HorizontalLayout();
        actionButtonsLayout.setWidthFull();
        actionButtonsLayout.setSpacing(true); // gap-2
        actionButtonsLayout.add(createShareButton());
        actionButtonsLayout.add(createSalesNoteButton());
        buttonSeparator.add(actionButtonsLayout);
        detailsSection.add(buttonSeparator);

        return detailsSection;
    }

    private void toggleDetails() {
        boolean isVisible = detailsSection.isVisible();
        detailsSection.setVisible(!isVisible);
        // ******** CORRECCIÓN AQUÍ ********
        // Se elimina String.valueOf() para pasar el objeto Icon directamente.
        expandIcon.setIcon(String.valueOf(isVisible ? VaadinIcon.ANGLE_DOWN.create() : VaadinIcon.ANGLE_UP.create()));
    }

    private VerticalLayout createDetailEntry(String headerText, String valueText) {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        layout.setSpacing(false);
        layout.setWidthFull(); // Importante para el comportamiento tipo grid en HorizontalLayout
        layout.add(createDetailHeader(headerText));
        Paragraph value = new Paragraph(valueText != null && !valueText.isEmpty() ? valueText : "N/A");
        value.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.TextColor.PRIMARY);
        layout.add(value);
        return layout;
    }

    private VerticalLayout createDetailEntryWithAction(String headerText, String valueText, Icon actionIcon, String actionUrl) {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        layout.setSpacing(false);
        layout.setWidthFull();
        layout.add(createDetailHeader(headerText));

        HorizontalLayout valueAndButton = new HorizontalLayout();
        valueAndButton.setAlignItems(FlexComponent.Alignment.CENTER);
        valueAndButton.setSpacing(false); // Sin espaciado extra entre texto y botón

        Paragraph value = new Paragraph(valueText != null && !valueText.isEmpty() ? valueText : "N/A");
        value.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.TextColor.PRIMARY);
        value.getStyle().set("flex-grow", "1").set("overflow", "hidden").set("text-overflow", "ellipsis").set("white-space", "nowrap"); // truncate

        Button actionBtn = new Button(actionIcon);
        actionBtn.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY_INLINE);
        actionBtn.addClassNames(LumoUtility.TextColor.PRIMARY); // text-[var(--primary-color)]
        actionBtn.setEnabled(valueText != null && !valueText.isEmpty() && !actionUrl.contains("N/A")); // Deshabilitar si no hay valor
        actionBtn.addClickListener(e -> {
            if (actionUrl.startsWith("tel:") || actionUrl.startsWith("mailto:")) {
                getUI().ifPresent(ui -> ui.getPage().open(actionUrl, "_self")); // Abrir en la misma pestaña para tel/mailto
            } else {
                getUI().ifPresent(ui -> ui.getPage().open(actionUrl, "_blank")); // Abrir en nueva pestaña para otros enlaces
            }
        });

        valueAndButton.add(value, actionBtn);
        layout.add(valueAndButton);
        return layout;
    }

    private H6 createDetailHeader(String text) {
        H6 header = new H6(text);
        header.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.FontWeight.SEMIBOLD, LumoUtility.TextColor.SECONDARY, LumoUtility.TextTransform.UPPERCASE, LumoUtility.Margin.Bottom.XSMALL, LumoUtility.Margin.Top.NONE);
        header.getStyle().set("letter-spacing", "0.05em"); // tracking-wider
        return header;
    }

    private Div createSalesRatingBadge(CustomerRating rating) {
        Div badge = new Div();
        badge.addClassNames(LumoUtility.Display.FLEX, LumoUtility.AlignItems.CENTER, LumoUtility.Gap.SMALL, LumoUtility.Padding.Horizontal.SMALL, LumoUtility.Padding.Vertical.XSMALL, LumoUtility.BorderRadius.LARGE); // flex items-center gap-1 px-2 py-1 rounded-full

        Icon starIcon;
        Span ratingText = new Span();
        ratingText.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.FontWeight.MEDIUM);

        // Usar un bloque switch-case para manejar el caso nulo de forma segura
        if (rating == null) {
            rating = CustomerRating.POOR; // O un valor por defecto
        }

        switch (rating) {
            case EXCELLENT:
                badge.addClassNames(LumoUtility.Background.SUCCESS_10, LumoUtility.TextColor.SUCCESS); // bg-green-100 text-green-700
                starIcon = VaadinIcon.STAR.create();
                ratingText.setText("Excellent");
                break;
            case AVERAGE:
                badge.addClassNames(LumoUtility.Background.WARNING_10, LumoUtility.TextColor.WARNING); // bg-yellow-100 text-yellow-700
                starIcon = VaadinIcon.STAR_HALF_LEFT.create(); // El más cercano a star_half
                ratingText.setText("Average");
                break;
            case POOR:
            default: // default manejará POOR y cualquier otro caso inesperado
                badge.addClassNames(LumoUtility.Background.ERROR_10, LumoUtility.TextColor.ERROR); // bg-red-100 text-red-700
                starIcon = VaadinIcon.STAR_O.create(); // El más cercano a star_outline
                ratingText.setText("Poor");
                break;
        }
        badge.add(starIcon, ratingText);
        return badge;
    }

    private Button createShareButton() {
        Button shareButton = new Button("Share", VaadinIcon.SHARE.create()); // Usando VaadinIcon.SHARE
        shareButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS); // bg-green-500 text-white hover:bg-green-600
        shareButton.addClassNames(LumoUtility.Flex.GROW); // flex-1
        shareButton.setHeight("40px"); // h-10
        shareButton.addClickListener(e -> {
            // Implementar lógica de compartir, ej. copiar al portapapeles o abrir diálogo nativo
            Notification.show("Share customer: " + customerDTO.getFullName());
            // Ejemplo: Compartir vía WhatsApp (similar a la tarjeta de producto)
            if (customerDTO.getPhone() != null && !customerDTO.getPhone().isEmpty()) {
                String message = "¡Hola! Te comparto los datos de este cliente: " + customerDTO.getFullName() + " - " + customerDTO.getPhone();
                try {
                    String encodedMessage = URLEncoder.encode(message, StandardCharsets.UTF_8.name());
                    getUI().ifPresent(ui -> ui.getPage().open("https://wa.me/" + customerDTO.getPhone().replaceAll("[^0-9]", "") + "?text=" + encodedMessage, "_blank"));
                } catch (UnsupportedEncodingException ex) {
                    Notification.show("Error al codificar mensaje para WhatsApp.");
                }
            } else {
                Notification.show("No hay número de teléfono para compartir por WhatsApp.");
            }
        });
        return shareButton;
    }

    private Button createSalesNoteButton() {
        Button salesNoteButton = new Button("Sales Note", VaadinIcon.EDIT.create()); // Usando VaadinIcon.EDIT
        salesNoteButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY); // bg-[var(--primary-color)] text-white hover:bg-[var(--primary-color)]/80
        salesNoteButton.addClassNames(LumoUtility.Flex.GROW); // flex-1
        salesNoteButton.setHeight("40px"); // h-10
        salesNoteButton.addClickListener(e -> {
            // Implementar lógica de nota de venta, ej. abrir un diálogo para notas
            Notification.show("Add sales note for: " + customerDTO.getFullName());
        });
        return salesNoteButton;
    }
}