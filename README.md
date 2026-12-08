# ProductsApp

Back-office en Vaadin para trabajar con el catálogo de una tienda WooCommerce: sincroniza productos, categorías y clientes desde la API REST de WooCommerce a una base local y los muestra en vistas de consulta y de precios.

> Proyecto anterior a [WC-External-Control-Stock](https://github.com/CharlyZeta/WC-External-Control-Stock), que es su evolución en producción. Se mantiene como referencia.

## Qué hace

- **Sincronización con WooCommerce** (`WooCommerceService`, `ProductSyncService`): descarga paginada (50 por página, con pausa entre páginas) mediante `WebClient`, con registro de cada corrida (`SyncLogRecord`). Se programa con `@Scheduled`, o arranca al iniciar la app.
- **Vistas Vaadin**:
  - `/products`: listado de productos con filtros (JPA Specifications).
  - `/product-cards`: tarjetas de producto.
  - `/products-daily-payment`: precios en planes de pago diario.
  - `/customers`: clientes sincronizados.
  - `/admin/price-coefficients`: coeficientes de precio.
- **API REST** (`ProductController`) sobre el catálogo local.

## Stack

Java 17 · Spring Boot 3.4.4 (Web, WebFlux `WebClient`, Data JPA) · Vaadin 24 · H2 · Lombok · spring-dotenv

## Cómo correrlo

1. Crear un archivo `.env` en la raíz con las credenciales de la API REST de WooCommerce:

   ```env
   WOOCOMMERCE_BASE_URL=https://tu-tienda.com/wp-json/wc/v3
   WOOCOMMERCE_CONSUMER_KEY=ck_...
   WOOCOMMERCE_CONSUMER_SECRET=cs_...
   ```

2. Levantar la app:

   ```bash
   ./mvnw spring-boot:run
   ```

3. Abrir <http://localhost:8080>.

## Licencia

[MIT](LICENSE)
