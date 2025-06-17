package ar.com.dual.CustomersApp.Model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.HashMap;
import java.util.Map;
// Asegúrate de tener las dependencias de Jakarta Persistence API (JPA) y Lombok.

@Entity
@Table(name = "customers") // Nombre de la tabla en la base de datos
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Customer {

    @Id // ID de WooCommerce será el ID de nuestra entidad
    private Long id;

    @Column(name = "date_created")
    private String dateCreated; // Podrías convertir a LocalDateTime si lo prefieres

    @Column(name = "date_created_gmt")
    private String dateCreatedGmt;

    @Column(name = "date_modified")
    private String dateModified;

    @Column(name = "date_modified_gmt")
    private String dateModifiedGmt;

    @Column(unique = true, nullable = false) // El email suele ser único y obligatorio
    private String email;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    private String role; // Rol asignado por WooCommerce

    @Column(unique = true) // El username también suele ser único
    private String username;

    // No almacenamos la contraseña que viene de WooCommerce (es write-only)

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "firstName", column = @Column(name = "billing_first_name")),
            @AttributeOverride(name = "lastName", column = @Column(name = "billing_last_name")),
            @AttributeOverride(name = "company", column = @Column(name = "billing_company")),
            @AttributeOverride(name = "address1", column = @Column(name = "billing_address_1")),
            @AttributeOverride(name = "address2", column = @Column(name = "billing_address_2")),
            @AttributeOverride(name = "city", column = @Column(name = "billing_city")),
            @AttributeOverride(name = "state", column = @Column(name = "billing_state")),
            @AttributeOverride(name = "postcode", column = @Column(name = "billing_postcode")),
            @AttributeOverride(name = "country", column = @Column(name = "billing_country")),
            @AttributeOverride(name = "email", column = @Column(name = "billing_email")),
            @AttributeOverride(name = "phone", column = @Column(name = "billing_phone"))
    })
    private BillingAddressEmbeddable billing;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "firstName", column = @Column(name = "shipping_first_name")),
            @AttributeOverride(name = "lastName", column = @Column(name = "shipping_last_name")),
            @AttributeOverride(name = "company", column = @Column(name = "shipping_company")),
            @AttributeOverride(name = "address1", column = @Column(name = "shipping_address_1")),
            @AttributeOverride(name = "address2", column = @Column(name = "shipping_address_2")),
            @AttributeOverride(name = "city", column = @Column(name = "shipping_city")),
            @AttributeOverride(name = "state", column = @Column(name = "shipping_state")),
            @AttributeOverride(name = "postcode", column = @Column(name = "shipping_postcode")),
            @AttributeOverride(name = "country", column = @Column(name = "shipping_country"))
            // WooCommerce no lista email y phone para shipping por defecto en su documentación principal
            // Si los tuvieras como campos personalizados y los recibes, añádelos aquí.
    })
    private ShippingAddressEmbeddable shipping;

    @Column(name = "is_paying_customer")
    private Boolean isPayingCustomer;

    @Column(name = "avatar_url", length = 512) // URL puede ser larga
    private String avatarUrl;

    @ElementCollection(fetch = FetchType.LAZY) // Carga perezosa para meta_data
    @CollectionTable(name = "customer_meta_data", joinColumns = @JoinColumn(name = "customer_id"))
    @MapKeyColumn(name = "meta_key")
    @Column(name = "meta_value", length = 1024) // El valor del meta puede ser largo
    private Map<String, String> metaData = new HashMap<>();


    // --- Clases Embebidas para Direcciones ---
    @Embeddable
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BillingAddressEmbeddable {
        private String firstName;
        private String lastName;
        private String company;
        private String address1;
        private String address2;
        private String city;
        private String state;
        private String postcode;
        private String country;
        private String email;
        private String phone;
    }

    @Embeddable
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShippingAddressEmbeddable {
        private String firstName;
        private String lastName;
        private String company;
        private String address1;
        private String address2;
        private String city;
        private String state;
        private String postcode;
        private String country;
        // private String phone; // Si lo necesitas y lo recibes
    }
}