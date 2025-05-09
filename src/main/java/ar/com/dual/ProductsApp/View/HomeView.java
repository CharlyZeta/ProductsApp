// En: D:/ProyectosDual/ProductsApp/src/main/java/ar/com/dual/ProductsApp/View/HomeView.java
package ar.com.dual.ProductsApp.View;


import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@Route(value = "", layout = MainLayout.class) // Ruta raíz, usa MainLayout
@PageTitle("Inicio | Dual Equipamientos")
public class HomeView extends VerticalLayout {

    public HomeView() {
        setSpacing(true);
        setAlignItems(Alignment.CENTER); // Centra el contenido

        add(
                new H2("¡Bienvenido a ProductsApp!"),
                new Paragraph("Esta es la página de inicio. Navega usando el menú lateral.")
        );
    }
}