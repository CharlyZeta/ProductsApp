package ar.com.dual; // O el paquete donde esté tu clase principal

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableAsync;   // Si usas @Async
import org.springframework.scheduling.annotation.EnableScheduling; // Si usas @Scheduled

@SpringBootApplication
@EnableScheduling // Si usas tareas programadas
@EnableAsync    // Si usas métodos asíncronos
@ComponentScan(basePackages = {
		"ar.com.dual.ProductsApp", // Escanea tu paquete de productos de la aplicación
		"ar.com.dual.CustomersApp", // Escanea tu paquete de clientes
		"ar.com.dual.common"       // Y también el paquete común
		// Puedes añadir más paquetes raíz aquí si fuera necesario
})
public class ProductsAppApplication {

	public static void main(String[] args) {
		SpringApplication.run(ProductsAppApplication.class, args);
	}
}