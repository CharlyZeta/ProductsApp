package ar.com.dual.CustomersApp.View.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerRowDTO {
    private Long id;
    private String fullName;
    private String agentName; // Asumimos que lo obtendremos de algún lado
    private String personalAddress;
    private String businessAddress;
    private String phone;
    private String email;
    private int salesCount; // Asumimos un contador de ventas
    private CustomerRating rating; // Usaremos un Enum para la calificación

    public enum CustomerRating {
        GOOD, REGULAR, BAD
    }
}
