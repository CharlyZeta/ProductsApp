package ar.com.dual.ProductsApp.View;

import ar.com.dual.CustomersApp.View.CustomerListView;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.Div; // Importar Div
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Hr; // Importar Hr para un separador opcional
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent; // Importar FlexComponent
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout; // Importar VerticalLayout
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.theme.lumo.LumoUtility;

public class MainLayout extends AppLayout {

    public MainLayout() {
        createHeader();
        createDrawer();
        setDrawerOpened(false);
    }

    private void createHeader() {
        H1 logo = new H1("ProductsApp");
        logo.addClassNames(
                LumoUtility.FontSize.LARGE,
                LumoUtility.Margin.MEDIUM);

        Header header = new Header(new DrawerToggle(), logo);
        header.addClassNames(
                LumoUtility.Padding.Vertical.NONE,
                LumoUtility.Padding.Horizontal.MEDIUM);

        addToNavbar(header);
    }

    private void createDrawer() {
        // --- Navegación Principal ---
        SideNav mainNav = new SideNav();
        mainNav.addItem(new SideNavItem("Inicio", HomeView.class, VaadinIcon.HOME.create()));
        mainNav.addItem(new SideNavItem("Productos", ProductListView.class, VaadinIcon.PACKAGE.create()));
        mainNav.addItem(new SideNavItem("Productos (Tarjetas)", ProductCardView.class, VaadinIcon.GRID_BIG.create()));
        mainNav.addItem(new SideNavItem("Productos (Pago Diario)", ProductListPagoDiarioView.class, VaadinIcon.GRID_SMALL.create()));
        mainNav.addItem(new SideNavItem("Customers", CustomerListView.class, VaadinIcon.GROUP.create())); // ¡Añadir esta línea!


        Scroller mainScroller = new Scroller(mainNav);
        mainScroller.setClassName(LumoUtility.Padding.SMALL);
        mainScroller.getStyle().set("flex-grow", "1"); // Para que el scroller principal ocupe el espacio disponible

        // --- Footer de Configuración ---
        VerticalLayout settingsFooterLayout = new VerticalLayout();
        settingsFooterLayout.setPadding(false);
        settingsFooterLayout.setSpacing(false);
        settingsFooterLayout.setWidthFull();
        settingsFooterLayout.getStyle()
                .set("padding", LumoUtility.Padding.SMALL) // Padding interno para el footer
                .set("border-top", "1px solid var(--lumo-contrast-20pct)"); // Borde superior para separar

        // Puedes añadir un título pequeño si quieres, o directamente los items
        // Div settingsTitle = new Div(new Span("Configuración"));
        // settingsTitle.addClassNames(LumoUtility.TextColor.SECONDARY, LumoUtility.FontSize.SMALL, LumoUtility.Padding.Bottom.SMALL);
        // settingsFooterLayout.add(settingsTitle);

        SideNav settingsNav = new SideNav(); // Un SideNav separado para los items de configuración
        settingsNav.addItem(new SideNavItem("Configurar Precios", PriceCoefficientsView.class, VaadinIcon.COGS.create()));
        // Si tienes más vistas de configuración, añádelas aquí:
        // settingsNav.addItem(new SideNavItem("Logs de Sincronización", SyncLogView.class, VaadinIcon.LIST.create()));
        // settingsNav.addItem(new SideNavItem("Otra Configuración", SettingsView.class, VaadinIcon.SLIDERS.create()));

        settingsFooterLayout.add(settingsNav);

        // Añadir al Drawer: primero el scroller principal, luego el footer de configuración
        // El drawer del AppLayout es un flex container en columna por defecto.
        addToDrawer(mainScroller, settingsFooterLayout);
    }

    @Override
    protected void afterNavigation() {
        super.afterNavigation();
        PageTitle title = getContent().getClass().getAnnotation(PageTitle.class);
        if (title != null) {
            getUI().ifPresent(ui -> ui.getPage().setTitle(title.value()));
        } else {
            getUI().ifPresent(ui -> ui.getPage().setTitle("ProductsApp"));
        }
    }
}