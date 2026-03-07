package ar.com.dual.CustomersApp.View;


import ar.com.dual.CustomersApp.Model.Customer;
import ar.com.dual.CustomersApp.Repository.CustomerSpecifications; // Necesitarás crear esta clase
import ar.com.dual.CustomersApp.Service.CustomerViewService;
import ar.com.dual.CustomersApp.View.Component.CustomerCardComponent;
import ar.com.dual.CustomersApp.View.DTO.CustomerCardItemDTO;
import ar.com.dual.ProductsApp.View.HomeView;
import ar.com.dual.ProductsApp.View.MainLayout; // Asumiendo que MainLayout está en ProductsApp.View
import ar.com.dual.ProductsApp.View.PriceCoefficientsView; // Para el SideNav
import ar.com.dual.ProductsApp.View.ProductListPagoDiarioView; // Para el SideNav
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.Div; // Para el footer
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.theme.lumo.LumoUtility;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.stream.Collectors;

@Route(value = "customers", layout = MainLayout.class)
//@RouteAlias(value = "", layout = MainLayout.class) // Hacerla la vista por defecto al iniciar
@PageTitle("Customers | Dual Equipamientos")
public class CustomerListView extends AppLayout { // Extender AppLayout para la estructura de la aplicación

    private final CustomerViewService customerViewService;

    private TextField searchField;
    private ComboBox<String> zoneFilterComboBox;
    private VerticalLayout customerCardsContainer;
    private Span customerCountSpan;

    public CustomerListView(CustomerViewService customerViewService) {
        this.customerViewService = customerViewService;

        // Configurar el header y el drawer del AppLayout
        createHeader();
        createDrawer();

        // Área de contenido principal
        VerticalLayout content = new VerticalLayout();
        // CORRECCIÓN: LumoUtility.Padding.NONE y LumoUtility.Gap.NONE no existen directamente.
        // Deben ser LumoUtility.Padding.All.NONE y LumoUtility.Gap.All.NONE.
        content.addClassNames(LumoUtility.Padding.NONE, LumoUtility.Gap.Row.SMALL); //modificado
        content.setSizeFull();

        content.add(createToolbar()); // CORRECCIÓN: Este método devuelve un componente, por lo que 'add(void)' no debería ser un error aquí si createToolbar() está bien definido.

        customerCardsContainer = new VerticalLayout();
        // CORRECCIÓN: Similar al anterior, usar LumoUtility.Padding.All.NONE y LumoUtility.Gap.All.NONE.
        customerCardsContainer.addClassNames(LumoUtility.Padding.NONE, LumoUtility.Gap.SMALL);  // All.NONE cambiado por SMALL
        customerCardsContainer.setWidthFull();

        Scroller scroller = new Scroller(customerCardsContainer);
        scroller.setSizeFull();
        content.add(scroller);
        content.setFlexGrow(1, scroller); // Hacer que el scroller ocupe el espacio disponible

        setContent(content); // Establecer el contenido principal del AppLayout

        createFooter(); // Añadir el footer al final del AppLayout

        updateCustomerCards(); // Carga inicial de clientes
    }

    private void createHeader() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.addClassNames(LumoUtility.TextColor.PRIMARY); // text-[var(--text-primary)]
        toggle.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE); // Imitar botón transparente

        H1 title = new H1("Customers");
        title.addClassNames(LumoUtility.FontSize.XLARGE, LumoUtility.FontWeight.BOLD, LumoUtility.TextColor.PRIMARY); // text-[var(--text-primary)] text-xl font-bold

        Button addButton = new Button(VaadinIcon.PLUS.create());
        addButton.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY_INLINE); // Imitar botón transparente
        addButton.addClassNames(LumoUtility.TextColor.PRIMARY); // text-[var(--primary-color)]
        addButton.addClickListener(e -> Notification.show("Add new customer clicked!"));

        Header header = new Header(toggle, title, addButton);
        header.addClassNames(
                LumoUtility.Display.FLEX, LumoUtility.AlignItems.CENTER, LumoUtility.JustifyContent.BETWEEN, // flex items-center justify-between
                LumoUtility.Padding.MEDIUM, //.All.MEDIUM, // p-4 // CORRECCIÓN: LumoUtility.Padding.All.MEDIUM es correcto. Si da error, verifica tu versión de Vaadin o imports.
                LumoUtility.Background.BASE, // bg-[var(--background-white)]
                LumoUtility.BoxShadow.SMALL // shadow-sm
        );
        header.getStyle().set("position", "sticky").set("top", "0").set("z-index", "20"); // sticky top-0 z-20

        addToNavbar(header);
    }

    private HorizontalLayout createToolbar() { // CORRECCIÓN: Asegúrate de que el método realmente devuelve HorizontalLayout
        HorizontalLayout toolbarLayout = new HorizontalLayout();
        toolbarLayout.addClassNames(
                LumoUtility.Padding.Horizontal.MEDIUM, LumoUtility.Padding.Bottom.MEDIUM, LumoUtility.Padding.Top.SMALL, // px-4 pb-3 pt-1
                LumoUtility.Display.FLEX, LumoUtility.AlignItems.CENTER, LumoUtility.Gap.SMALL // flex items-center gap-2
        );
        toolbarLayout.setWidthFull();
        toolbarLayout.getStyle().set("background-color", "var(--lumo-base-color)"); // bg-[var(--background-white)]

        // Campo de búsqueda
        searchField = new TextField();
        searchField.setPlaceholder("Search customers");
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.addValueChangeListener(e -> updateCustomerCards());
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        // CORRECCIÓN: LumoUtility.BorderRadius.L es correcto. Si da error, verifica tu versión de Vaadin o imports.
        searchField.addClassNames(LumoUtility.Background.CONTRAST_10, LumoUtility.BorderRadius.LARGE);
        searchField.getStyle().set("flex-grow", "1"); // flex-grow
        searchField.setHeight("44px"); // h-11

        // ComboBox para filtrar por zona
        zoneFilterComboBox = new ComboBox<>("Zone");
        zoneFilterComboBox.setPlaceholder("Zone");
        zoneFilterComboBox.setItems("Zone 1", "Zone 2", "Zone 3", "All Zones");
        zoneFilterComboBox.setValue("All Zones"); // Valor por defecto
        zoneFilterComboBox.addValueChangeListener(e -> updateCustomerCards());
        // CORRECCIÓN: ComboBox no tiene setSuffixComponent. El icono de flecha ya viene por defecto.
        // Si quieres un icono personalizado, es más complejo y no se hace con setSuffixComponent.
        // zoneFilterComboBox.setSuffixComponent(VaadinIcon.ANGLE_DOWN.create());
        // CORRECCIÓN: LumoUtility.BorderRadius.L es correcto. Si da error, verifica tu versión de Vaadin o imports.
        zoneFilterComboBox.addClassNames(LumoUtility.Background.CONTRAST_10, LumoUtility.BorderRadius.LARGE); // .L
        zoneFilterComboBox.getStyle().set("flex-shrink", "0"); // shrink-0
        zoneFilterComboBox.setHeight("44px"); // h-11
        zoneFilterComboBox.setWidth("150px"); // min-w-40 (aprox)

        toolbarLayout.add(searchField, zoneFilterComboBox);
        return toolbarLayout; // CORRECCIÓN: Si el método es 'private HorizontalLayout createToolbar()', este return es válido.
    }

    private void createDrawer() {
        SideNav sideNav = new SideNav();
        sideNav.addItem(new SideNavItem("Home", HomeView.class, VaadinIcon.HOME.create()));
        sideNav.addItem(new SideNavItem("Customers", CustomerListView.class, VaadinIcon.GROUP.create()));
        // CORRECCIÓN: VaadinIcon.RECEIPT es correcto. Si da error, verifica tu versión de Vaadin o imports.
        sideNav.addItem(new SideNavItem("Sales", ProductListPagoDiarioView.class, VaadinIcon.TWITTER.create())); // .RECEIPT.create())); // Placeholder para vista de Ventas
        sideNav.addItem(new SideNavItem("Settings", PriceCoefficientsView.class, VaadinIcon.COG.create())); // Placeholder para vista de Configuración

        Scroller scroller = new Scroller(sideNav);
        scroller.setClassName(LumoUtility.Padding.SMALL);
        scroller.getStyle().set("flex-grow", "1");

        VerticalLayout drawerContent = new VerticalLayout(scroller);
        drawerContent.setPadding(true); // p-6
        drawerContent.setSpacing(true); // space-y-3
        drawerContent.setSizeFull();
        drawerContent.getStyle().set("background-color", "var(--lumo-base-color)"); // bg-[var(--background-white)]

        // Título del menú
        HorizontalLayout menuHeader = new HorizontalLayout();
        menuHeader.setAlignItems(FlexComponent.Alignment.CENTER);
        menuHeader.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        menuHeader.setWidthFull();
        menuHeader.addClassNames(LumoUtility.Margin.Bottom.MEDIUM); // mb-6
        H1 nuevoH1 = new H1("Menu");
        nuevoH1.addClassNames(LumoUtility.FontSize.MEDIUM, LumoUtility.FontSize.LARGE, LumoUtility.FontWeight.SEMIBOLD, LumoUtility.TextColor.PRIMARY);
        menuHeader.add(nuevoH1);
        Button closeButton = new Button(VaadinIcon.CLOSE.create());
        closeButton.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY_INLINE);
        closeButton.addClassNames(LumoUtility.TextColor.SECONDARY);
        closeButton.addClickListener(e -> setDrawerOpened(false));
        menuHeader.add(closeButton);
        // CORRECCIÓN: addComponentAsFirst espera un Component. menuHeader es un HorizontalLayout, que es un Component.
        // Este error podría ser una cascada de otros errores o una definición incorrecta de menuHeader.
        drawerContent.addComponentAsFirst(menuHeader); // Añadir el encabezado del menú al principio

        // Botón de Logout
        Button logoutButton = new Button("Logout", VaadinIcon.SIGN_OUT.create());
        logoutButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        logoutButton.addClassNames(LumoUtility.Width.FULL); // w-full
        logoutButton.setHeight("44px"); // h-11
        logoutButton.addClickListener(e -> Notification.show("Logout clicked!"));
        drawerContent.add(logoutButton);
        drawerContent.setAlignSelf(FlexComponent.Alignment.END, logoutButton); // Empujar al final

        addToDrawer(drawerContent);
    }

    private void createFooter() {
        Div footerDiv = new Div();
        footerDiv.addClassNames(
                LumoUtility.Background.CONTRAST_10, // bg-[var(--background-light)]
                LumoUtility.Border.TOP, LumoUtility.BorderColor.CONTRAST_20, // border-t border-gray-200
                LumoUtility.BoxShadow.SMALL // shadow-[0_-1px_3px_rgba(0,0,0,0.03)]
        );
        footerDiv.getStyle().set("position", "fixed").set("bottom", "0").set("left", "0").set("right", "0"); // fixed bottom-0 left-0 right-0

        HorizontalLayout footerContent = new HorizontalLayout();
        footerContent.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        footerContent.setAlignItems(FlexComponent.Alignment.CENTER);
        footerContent.setHeight("48px"); // h-12
        footerContent.setPadding(true); // px-4
        footerContent.setWidthFull();

        customerCountSpan = new Span("0 customers displayed");
        customerCountSpan.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.TextColor.SECONDARY, LumoUtility.FontWeight.MEDIUM);
        footerContent.add(customerCountSpan);

        footerDiv.add(footerContent);
        addToNavbar(false, footerDiv); // Añadir al fondo del AppLayout
    }

    private void updateCustomerCards() {
        String searchTerm = searchField.getValue();
        String zoneFilter = zoneFilterComboBox.getValue();

        Specification<Customer> spec = Specification.where(null);

        // Añadir filtro de búsqueda (por nombre, email, etc.)
        if (searchTerm != null && !searchTerm.isEmpty()) {
            // Esto debe implementarse en CustomerSpecifications
            spec = spec.and(CustomerSpecifications.nameOrEmailContains(searchTerm));
        }

        // Añadir filtro de zona (asumiendo que 'zone' es un campo directo o un metadato)
        if (zoneFilter != null && !zoneFilter.equals("All Zones")) {
            // Si 'zone' es un campo directo en Customer:
            // spec = spec.and(CustomerSpecifications.hasZone(zoneFilter));
            // Si 'zone' está en metaData, la Specification sería más compleja.
            // Por ahora, solo una notificación si no está implementado en DB.
            Notification.show("Zone filter not fully implemented for DB query yet.", 3000, Notification.Position.BOTTOM_START);
        }

        List<CustomerCardItemDTO> customerCardItems = customerViewService.findAllForCardView(spec);

        customerCardsContainer.removeAll();
        if (customerCardItems.isEmpty()) {
            Span emptyState = new Span("No customers found with the selected filters.");
            // CORRECCIÓN: LumoUtility.TextAlign.CENTER es correcto. Si da error, verifica tu versión de Vaadin o imports.
            emptyState.addClassNames(LumoUtility.Padding.LARGE, LumoUtility.TextColor.SECONDARY, LumoUtility.TextAlignment.CENTER); //.TextAlign.CENTER);
            customerCardsContainer.add(emptyState);
        } else {
            customerCardItems.forEach(dto -> customerCardsContainer.add(new CustomerCardComponent(dto)));
        }
        customerCountSpan.setText(customerCardItems.size() + " customers displayed");
    }
}