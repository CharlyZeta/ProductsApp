package ar.com.dual.CustomersApp.Service;

import ar.com.dual.CustomersApp.Model.Customer;
import ar.com.dual.CustomersApp.Model.CustomerDTO; // Este DTO podría ser específico para vistas
import ar.com.dual.CustomersApp.Repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;

    // DTO para vistas (podría ser diferente del CustomerDTO de WooCommerce si necesitas otra estructura)
    // Por ahora, asumimos que podemos reutilizar CustomerDTO o una variante.
    private CustomerDTO convertEntityToViewDTO(Customer customer) {
        if (customer == null) return null;

        CustomerDTO dto = new CustomerDTO();
        dto.setId(customer.getId());
        dto.setEmail(customer.getEmail());
        dto.setFirstName(customer.getFirstName());
        dto.setLastName(customer.getLastName());
        dto.setUsername(customer.getUsername());
        dto.setRole(customer.getRole());
        dto.setDateCreated(customer.getDateCreated());
        dto.setIsPayingCustomer(customer.getIsPayingCustomer());
        dto.setAvatarUrl(customer.getAvatarUrl());

        if (customer.getBilling() != null) {
            CustomerDTO.BillingDTO billingDTO = new CustomerDTO.BillingDTO();
            billingDTO.setFirstName(customer.getBilling().getFirstName());
            billingDTO.setLastName(customer.getBilling().getLastName());
            billingDTO.setCompany(customer.getBilling().getCompany());
            billingDTO.setAddress1(customer.getBilling().getAddress1());
            billingDTO.setAddress2(customer.getBilling().getAddress2());
            billingDTO.setCity(customer.getBilling().getCity());
            billingDTO.setState(customer.getBilling().getState());
            billingDTO.setPostcode(customer.getBilling().getPostcode());
            billingDTO.setCountry(customer.getBilling().getCountry());
            billingDTO.setEmail(customer.getBilling().getEmail());
            billingDTO.setPhone(customer.getBilling().getPhone());
            dto.setBilling(billingDTO);
        }

        if (customer.getShipping() != null) {
            CustomerDTO.ShippingDTO shippingDTO = new CustomerDTO.ShippingDTO();
            shippingDTO.setFirstName(customer.getShipping().getFirstName());
            shippingDTO.setLastName(customer.getShipping().getLastName());
            shippingDTO.setCompany(customer.getShipping().getCompany());
            shippingDTO.setAddress1(customer.getShipping().getAddress1());
            shippingDTO.setAddress2(customer.getShipping().getAddress2());
            shippingDTO.setCity(customer.getShipping().getCity());
            shippingDTO.setState(customer.getShipping().getState());
            shippingDTO.setPostcode(customer.getShipping().getPostcode());
            shippingDTO.setCountry(customer.getShipping().getCountry());
            dto.setShipping(shippingDTO);
        }

        if (customer.getMetaData() != null && !customer.getMetaData().isEmpty()) {
            List<CustomerDTO.MetaDataDTO> metaDataDTOList = customer.getMetaData().entrySet().stream()
                    .map(entry -> new CustomerDTO.MetaDataDTO(null, entry.getKey(), entry.getValue())) // ID del meta no es relevante aquí
                    .collect(Collectors.toList());
            dto.setMetaData(metaDataDTOList);
        }
        return dto;
    }

    // Convertir DTO de vista a Entidad (para creación/actualización desde UI)
    private Customer convertViewDTOToEntity(CustomerDTO dto) {
        if (dto == null) return null;
        Customer customer = new Customer();

        // Si es una actualización, el ID vendrá en el DTO
        if (dto.getId() != null) {
            customer.setId(dto.getId());
        }
        customer.setEmail(dto.getEmail());
        customer.setFirstName(dto.getFirstName());
        customer.setLastName(dto.getLastName());
        customer.setUsername(dto.getUsername());
        // Campos como role, isPayingCustomer, avatarUrl, fechas de creación/modificación
        // usualmente no se setean desde la UI directamente, sino que vienen de la sincronización
        // o son manejados por el sistema.

        // Mapeo de direcciones (si se editan desde la UI)
        if (dto.getBilling() != null) {
            Customer.BillingAddressEmbeddable billing = new Customer.BillingAddressEmbeddable();
            // ... mapear campos de dto.getBilling() a billing ...
            customer.setBilling(billing);
        }
        if (dto.getShipping() != null) {
            Customer.ShippingAddressEmbeddable shipping = new Customer.ShippingAddressEmbeddable();
            // ... mapear campos de dto.getShipping() a shipping ...
            customer.setShipping(shipping);
        }
        // MetaData usualmente no se edita directamente de esta forma.

        return customer;
    }

    @Transactional(readOnly = true)
    public List<CustomerDTO> getAllCustomersForView() {
        return customerRepository.findAll().stream()
                .map(this::convertEntityToViewDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<CustomerDTO> findAllForView(Specification<Customer> spec, Pageable pageable) {
        return customerRepository.findAll(spec, pageable)
                .map(this::convertEntityToViewDTO);
    }

    @Transactional(readOnly = true)
    public Optional<CustomerDTO> getCustomerByIdForView(Long id) {
        return customerRepository.findById(id)
                .map(this::convertEntityToViewDTO);
    }

    @Transactional(readOnly = true)
    public Optional<Customer> findCustomerEntityById(Long id) {
        return customerRepository.findById(id);
    }

    @Transactional
    public CustomerDTO createCustomerFromView(CustomerDTO customerViewDTO) {
        Customer customer = convertViewDTOToEntity(customerViewDTO);
        // Aquí podrías añadir validaciones o lógica adicional
        // Por ejemplo, verificar si el email ya existe si no es una sincronización
        Customer savedCustomer = customerRepository.save(customer);
        log.info("Cliente creado desde UI con ID: {}", savedCustomer.getId());
        return convertEntityToViewDTO(savedCustomer);
    }

    @Transactional
    public Optional<CustomerDTO> updateCustomerFromView(Long id, CustomerDTO customerViewDTO) {
        return customerRepository.findById(id)
                .map(existingCustomer -> {
                    // Fusionar datos del DTO en la entidad existente
                    // Cuidado con qué campos permites actualizar desde la UI
                    if (customerViewDTO.getEmail() != null) existingCustomer.setEmail(customerViewDTO.getEmail());
                    if (customerViewDTO.getFirstName() != null) existingCustomer.setFirstName(customerViewDTO.getFirstName());
                    if (customerViewDTO.getLastName() != null) existingCustomer.setLastName(customerViewDTO.getLastName());
                    // ... actualizar otros campos editables ...

                    // Actualizar direcciones si vienen en el DTO y son editables
                    if (customerViewDTO.getBilling() != null) {
                        Customer.BillingAddressEmbeddable billing = existingCustomer.getBilling() != null ? existingCustomer.getBilling() : new Customer.BillingAddressEmbeddable();
                        billing.setFirstName(customerViewDTO.getBilling().getFirstName());
                        // ... mapear el resto de campos de billing ...
                        existingCustomer.setBilling(billing);
                    }
                    if (customerViewDTO.getShipping() != null) {
                        Customer.ShippingAddressEmbeddable shipping = existingCustomer.getShipping() != null ? existingCustomer.getShipping() : new Customer.ShippingAddressEmbeddable();
                        shipping.setFirstName(customerViewDTO.getShipping().getFirstName());
                        // ... mapear el resto de campos de shipping ...
                        existingCustomer.setShipping(shipping);
                    }

                    Customer updatedCustomer = customerRepository.save(existingCustomer);
                    log.info("Cliente ID {} actualizado desde UI.", updatedCustomer.getId());
                    return convertEntityToViewDTO(updatedCustomer);
                });
    }

    @Transactional
    public boolean deleteCustomer(Long id) {
        if (customerRepository.existsById(id)) {
            customerRepository.deleteById(id);
            log.info("Cliente ID {} eliminado.", id);
            return true;
        }
        log.warn("Intento de eliminar cliente ID {} no encontrado.", id);
        return false;
    }
}