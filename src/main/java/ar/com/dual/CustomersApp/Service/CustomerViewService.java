package ar.com.dual.CustomersApp.Service;

import ar.com.dual.CustomersApp.Model.Customer;
import ar.com.dual.CustomersApp.Repository.CustomerRepository;
import ar.com.dual.CustomersApp.View.DTO.*;
import org.hibernate.Hibernate; // Importar Hibernate para inicializar colecciones lazy
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ar.com.dual.CustomersApp.View.DTO.CustomerRowDTO;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Service
public class CustomerViewService {

    private static final Logger log = LoggerFactory.getLogger(CustomerViewService.class);
    private final CustomerRepository customerRepository;
    private final NumberFormat currencyFormatter;

    public CustomerViewService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
        this.currencyFormatter = NumberFormat.getCurrencyInstance(new Locale("es", "AR"));
        this.currencyFormatter.setMinimumFractionDigits(2);
        this.currencyFormatter.setMaximumFractionDigits(2);
    }

    @Transactional(readOnly = true)
    public List<CustomerRowDTO> findAllForCustomerRowView(Specification<Customer> spec) {
        List<Customer> customers = customerRepository.findAll(spec);
        // Inicializar colecciones lazy si es necesario
        customers.forEach(c -> {
            Hibernate.initialize(c.getBilling());
            Hibernate.initialize(c.getShipping());
            Hibernate.initialize(c.getMetaData());
        });
        return customers.stream()
                .map(this::convertToCustomerRowDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CustomerCardItemDTO> findAllForCardView(Specification<Customer> spec) {
        List<Customer> customers = customerRepository.findAll(spec);
        customers.forEach(c -> {
            Hibernate.initialize(c.getBilling());
            Hibernate.initialize(c.getShipping());
            Hibernate.initialize(c.getMetaData());
        });
        return customers.stream()
                .map(this::convertToCustomerCardItemDTO)
                .collect(Collectors.toList());
    }

    private CustomerRowDTO convertToCustomerRowDTO(Customer customer) {
        CustomerRowDTO dto = new CustomerRowDTO();
        dto.setId(customer.getId());
        dto.setFullName(customer.getFirstName() + " " + customer.getLastName());

        // Lógica para el agente (placeholder, ajustar según tu respuesta)
        dto.setAgentName(customer.getMetaData().getOrDefault("agent", "N/A"));

        // Direcciones
        dto.setPersonalAddress(customer.getBilling() != null ? customer.getBilling().getAddress1() : "N/A");
        dto.setBusinessAddress(customer.getShipping() != null ? customer.getShipping().getAddress1() : "N/A");
        dto.setPhone(customer.getBilling() != null ? customer.getBilling().getPhone() : null);
        dto.setEmail(customer.getEmail());

        // Lógica para ventas y calificación (placeholder, ajustar según tu respuesta)
        int salesCount = (int) (Math.random() * 30); // Simulación
        dto.setSalesCount(salesCount);
        if (salesCount > 20) {
            dto.setRating(CustomerRowDTO.CustomerRating.GOOD);
        } else if (salesCount > 10) {
            dto.setRating(CustomerRowDTO.CustomerRating.REGULAR);
        } else {
            dto.setRating(CustomerRowDTO.CustomerRating.BAD);
        }

        return dto;
    }

    @Transactional(readOnly = true)
    public Customer findCustomerByIdForDetailView(Long customerId) {
        log.debug("Buscando cliente con ID: {} para vista de detalles.", customerId);
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> {
                    log.warn("Cliente no encontrado con ID: {}", customerId);
                    return new NoSuchElementException("Cliente no encontrado con ID: " + customerId);
                });

        log.trace("Inicializando colecciones para cliente ID: {}", customerId);
        // Asegúrate de que estos getters existan en tu entidad Customer
        Hibernate.initialize(customer.getBilling());
        Hibernate.initialize(customer.getShipping());
        Hibernate.initialize(customer.getMetaData());
        log.debug("Cliente ID: {} encontrado y colecciones inicializadas para vista de detalles.", customerId);
        return customer;
    }

    private CustomerCardItemDTO convertToCustomerCardItemDTO(Customer customer) {
        CustomerCardItemDTO dto = new CustomerCardItemDTO();
        dto.setId(customer.getId());
        dto.setFullName(customer.getFirstName() + " " + customer.getLastName());

        String zone = customer.getMetaData() != null ? customer.getMetaData().getOrDefault("zone", "N/A") : "N/A";
        String agent = customer.getMetaData() != null ? customer.getMetaData().getOrDefault("agent", "N/A") : "N/A";
        dto.setZoneAndAgent("Zone " + zone + " - " + agent);

        // Direcciones (asumiendo que son strings simples para mostrar)
        if (customer.getBilling() != null) {
            dto.setPersonalAddress(customer.getBilling().getAddress1() + ", " + customer.getBilling().getCity() + ", " + customer.getBilling().getState() + " " + customer.getBilling().getPostcode());
        } else {
            dto.setPersonalAddress("N/A");
        }
        if (customer.getShipping() != null) { // Asumiendo que la dirección de envío es la de negocio para este ejemplo
            dto.setBusinessAddress(customer.getShipping().getAddress1() + ", " + customer.getShipping().getCity() + ", " + customer.getShipping().getState() + " " + customer.getShipping().getPostcode());
        } else {
            dto.setBusinessAddress("N/A");
        }

        dto.setPhone(customer.getBilling() != null ? customer.getBilling().getPhone() : null);
        dto.setEmail(customer.getEmail());

        // Sales Amount (Placeholder. Deberías obtenerlo de tu entidad Customer o de un servicio de ventas)
        // Por ahora, un valor aleatorio para demostración
        BigDecimal salesAmount = BigDecimal.valueOf(Math.random() * 2000).setScale(2, BigDecimal.ROUND_HALF_UP);
        dto.setSalesAmount(salesAmount);
        dto.setFormattedSalesAmount(currencyFormatter.format(salesAmount));

        // Sales Rating (Placeholder. Implementa tu lógica de calificación)
        dto.setSalesRating(determineCustomerRating(salesAmount));

        // Product Link (Placeholder. Si el cliente tiene un enlace a su perfil en la web)
        dto.setProductLink("#"); // O customer.getPermalink() si existe

        // MetaData (pasar tal cual, o procesar claves específicas)
        dto.setMetaData(customer.getMetaData()); // Asumiendo que customer.getMetaData() devuelve Map<String, String>

        return dto;
    }

    private CustomerCardItemDTO.CustomerRating determineCustomerRating(BigDecimal salesAmount) {
        if (salesAmount.compareTo(BigDecimal.valueOf(1000)) >= 0) {
            return CustomerCardItemDTO.CustomerRating.EXCELLENT;
        } else if (salesAmount.compareTo(BigDecimal.valueOf(500)) >= 0) {
            return CustomerCardItemDTO.CustomerRating.AVERAGE;
        } else {
            return CustomerCardItemDTO.CustomerRating.POOR;
        }
    }
}
