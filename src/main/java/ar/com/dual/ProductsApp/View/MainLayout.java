package ar.com.dual.ProductsApp.View;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.theme.lumo.LumoUtility;
import ar.com.dual.ProductsApp.View.HomeView;
// Importa aquí las futuras vistas a medida que las crees
import ar.com.dual.ProductsApp.View.ProductListView;
// import ar.com.dual.ProductsApp.ui.views.SyncLogView;
// import ar.com.dual.ProductsApp.ui.views.SettingsView;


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
        SideNav nav = new SideNav();

        // Enlace a la vista de Inicio
        nav.addItem(new SideNavItem("Inicio", HomeView.class, VaadinIcon.HOME.create()));

        // Aquí añadiremos más enlaces a medida que creemos las vistas
         nav.addItem(new SideNavItem("Productos", ProductListView.class, VaadinIcon.PACKAGE.create()));
        // nav.addItem(new SideNavItem("Logs de Sincronización", SyncLogView.class, VaadinIcon.LIST.create()));
        // nav.addItem(new SideNavItem("Configuración", SettingsView.class, VaadinIcon.COG.create()));
        nav.addItem(new SideNavItem("Configurar Precios", PriceCoefficientsView.class, VaadinIcon.COGS.create())); // <-- AÑADIR ENLACE
        nav.addItem(new SideNavItem("Productos (Tarjetas)", ProductCardView.class, VaadinIcon.GRID_BIG.create()));

        Scroller scroller = new Scroller(nav);
        scroller.setClassName(LumoUtility.Padding.SMALL);

        addToDrawer(scroller);
    }

    @Override
    protected void afterNavigation() {
        super.afterNavigation();
        // Actualiza el título de la página basado en la anotación @PageTitle de la vista actual
        PageTitle title = getContent().getClass().getAnnotation(PageTitle.class);
        if (title != null) {
            getUI().ifPresent(ui -> ui.getPage().setTitle(title.value()));
        } else {
            getUI().ifPresent(ui -> ui.getPage().setTitle("ProductsApp")); // Título por defecto
        }

    }
}