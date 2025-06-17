package ar.com.dual.CustomersApp.Model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerDTO {

    private Long id;

    @JsonProperty("date_created")
    private String dateCreated;

    @JsonProperty("date_created_gmt")
    private String dateCreatedGmt;

    @JsonProperty("date_modified")
    private String dateModified;

    @JsonProperty("date_modified_gmt")
    private String dateModifiedGmt;

    private String email;

    @JsonProperty("first_name")
    private String firstName;

    @JsonProperty("last_name")
    private String lastName;

    private String role;
    private String username;

    // password es write-only, no lo incluimos para lectura

    private BillingDTO billing;
    private ShippingDTO shipping;

    @JsonProperty("is_paying_customer")
    private Boolean isPayingCustomer;

    @JsonProperty("avatar_url")
    private String avatarUrl;

    @JsonProperty("meta_data")
    private List<MetaDataDTO> metaData;

    // --- Clases anidadas para Billing, Shipping y MetaData ---

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BillingDTO {
        @JsonProperty("first_name")
        private String firstName;
        @JsonProperty("last_name")
        private String lastName;
        private String company;
        @JsonProperty("address_1")
        private String address1;
        @JsonProperty("address_2")
        private String address2;
        private String city;
        private String state;
        private String postcode;
        private String country;
        private String email;
        private String phone;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ShippingDTO {
        @JsonProperty("first_name")
        private String firstName;
        @JsonProperty("last_name")
        private String lastName;
        private String company;
        @JsonProperty("address_1")
        private String address1;
        @JsonProperty("address_2")
        private String address2;
        private String city;
        private String state;
        private String postcode;
        private String country;
        // private String phone; // Si lo necesitas
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MetaDataDTO {
        private Long id; // El ID del metadato en sí
        private String key;
        private Object value;
    }
}
