package ar.com.dual.CustomersApp.Service;

import ar.com.dual.CustomersApp.Model.Customer;
import ar.com.dual.CustomersApp.Model.CustomerDTO;

import ar.com.dual.CustomersApp.Model.CustomerSyncLogRecord;
import ar.com.dual.CustomersApp.Repository.CustomerSyncLogRecordRepository;

import ar.com.dual.CustomersApp.Repository.CustomerRepository;


import ar.com.dual.common.Sync.SyncStatus;
import ar.com.dual.common.Services.WooCommerceService;
import ar.com.dual.common.Sync.SyncFailedException;
import ar.com.dual.common.Sync.SyncResult;

import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerSyncService {

    private final WooCommerceService wooCommerceService;
    private final CustomerRepository customerRepository;
    // MODIFICADO: Usar el nuevo repositorio
    private final CustomerSyncLogRecordRepository customerSyncLogRecordRepository;

    @Scheduled(
            fixedRateString = "${app.sync.customers.scheduled.fixed-rate:86400000}",
            initialDelayString = "${app.sync.customers.scheduled.initial-delay:360000}"
    )
    public void scheduledFullCustomerSynchronization() {
        log.info("INICIANDO Sincronización COMPLETA PROGRAMADA de clientes...");
        fullCustomerSynchronization()
                .thenAccept(result -> {
                    if (result.isSuccess()) {
                        log.info("✅ Sincronización COMPLETA PROGRAMADA de clientes finalizada exitosamente. Resultado: {}", result);
                    } else {
                        log.error("❌ Falló la sincronización COMPLETA PROGRAMADA de clientes. Error: {}", result.getErrorMessage());
                    }
                })
                .exceptionally(ex -> {
                    log.error("❌ Excepción no controlada durante la sincronización COMPLETA PROGRAMADA de clientes.", ex);
                    return null;
                });
    }

    @Async("taskExecutor")
    public CompletableFuture<SyncResult> fullCustomerSynchronization() {
        log.info("Iniciando sincronización completa de clientes...");
        SyncResult result = new SyncResult();
        long startTimeMillis = System.currentTimeMillis();

        // MODIFICADO: Usar la nueva entidad de log
        CustomerSyncLogRecord currentSyncRecord = new CustomerSyncLogRecord(LocalDateTime.now(), SyncStatus.STARTED);
        // YA NO ES NECESARIO: currentSyncRecord.setSyncType("CUSTOMERS");
        try {
            // MODIFICADO: Usar el nuevo repositorio
            currentSyncRecord = customerSyncLogRecordRepository.save(currentSyncRecord);
            log.info("Registro de sincronización de CLIENTES iniciado con ID: {}", currentSyncRecord.getId());
        } catch (Exception logEx) {
            log.error("¡Error CRÍTICO! No se pudo guardar el registro inicial de sincronización de CLIENTES.", logEx);
            result.setSuccess(false);
            result.setErrorMessage("Error al iniciar el log de sincronización de clientes: " + logEx.getMessage());
            return CompletableFuture.failedFuture(new SyncFailedException("Error al iniciar log de clientes", logEx));
        }

        try {
            List<CustomerDTO> customerDTOs = wooCommerceService.getAllCustomers()
                    .collectList()
                    .blockOptional()
                    .orElseThrow(() -> new SyncFailedException("No se pudieron obtener clientes de WooCommerce o la lista está vacía"));

            result.setTotalItems(customerDTOs.size());
            currentSyncRecord.setTotalItemsFetched(customerDTOs.size());


            List<Customer> customersToSave = new ArrayList<>();
            for (CustomerDTO dto : customerDTOs) {
                try {
                    Customer customer = convertCustomerDTOToEntity(dto);
                    if (customer != null) {
                        customersToSave.add(customer);
                        result.incrementProcessedItems();
                    } else {
                        log.warn("Cliente DTO ID {} no pudo ser convertido a entidad.", dto.getId());
                        result.incrementFailedItems();
                    }
                } catch (Exception e) {
                    log.error("Error procesando cliente DTO ID {}: {}", dto.getId(), e.getMessage(), e);
                    result.incrementFailedItems();
                }
            }
            currentSyncRecord.setProcessedItems(result.getProcessedItems());

            saveCustomers(customersToSave, result);
            currentSyncRecord.setSavedItems(result.getSavedItems());

            // MODIFICADO: Pasar la instancia de CustomerSyncLogRecord
            return prepareSuccessfulResult(result, currentSyncRecord, startTimeMillis);
        } catch (Exception e) {
            // MODIFICADO: Pasar la instancia de CustomerSyncLogRecord
            return handleSyncError(result, currentSyncRecord, e);
        }
    }

    private Customer convertCustomerDTOToEntity(CustomerDTO dto) {
        // ... (sin cambios en este método) ...
        if (dto == null) return null;

        Customer customer = new Customer();
        customer.setId(dto.getId());
        customer.setDateCreated(dto.getDateCreated());
        customer.setDateCreatedGmt(dto.getDateCreatedGmt());
        customer.setDateModified(dto.getDateModified());
        customer.setDateModifiedGmt(dto.getDateModifiedGmt());
        customer.setEmail(dto.getEmail());
        customer.setFirstName(dto.getFirstName());
        customer.setLastName(dto.getLastName());
        customer.setRole(dto.getRole());
        customer.setUsername(dto.getUsername());
        customer.setIsPayingCustomer(dto.getIsPayingCustomer());
        customer.setAvatarUrl(dto.getAvatarUrl());

        if (dto.getBilling() != null) {
            Customer.BillingAddressEmbeddable billing = new Customer.BillingAddressEmbeddable();
            billing.setFirstName(dto.getBilling().getFirstName());
            billing.setLastName(dto.getBilling().getLastName());
            billing.setCompany(dto.getBilling().getCompany());
            billing.setAddress1(dto.getBilling().getAddress1());
            billing.setAddress2(dto.getBilling().getAddress2());
            billing.setCity(dto.getBilling().getCity());
            billing.setState(dto.getBilling().getState());
            billing.setPostcode(dto.getBilling().getPostcode());
            billing.setCountry(dto.getBilling().getCountry());
            billing.setEmail(dto.getBilling().getEmail());
            billing.setPhone(dto.getBilling().getPhone());
            customer.setBilling(billing);
        }

        if (dto.getShipping() != null) {
            Customer.ShippingAddressEmbeddable shipping = new Customer.ShippingAddressEmbeddable();
            shipping.setFirstName(dto.getShipping().getFirstName());
            shipping.setLastName(dto.getShipping().getLastName());
            shipping.setCompany(dto.getShipping().getCompany());
            shipping.setAddress1(dto.getShipping().getAddress1());
            shipping.setAddress2(dto.getShipping().getAddress2());
            shipping.setCity(dto.getShipping().getCity());
            shipping.setState(dto.getShipping().getState());
            shipping.setPostcode(dto.getShipping().getPostcode());
            shipping.setCountry(dto.getShipping().getCountry());
            customer.setShipping(shipping);
        }

        if (dto.getMetaData() != null && !dto.getMetaData().isEmpty()) {
            Map<String, String> metaDataMap = new HashMap<>(); // O el tipo que necesites para la entidad
            for (CustomerDTO.MetaDataDTO meta : dto.getMetaData()) {
                if (meta.getKey() != null && !meta.getKey().isBlank() && meta.getValue() != null) {
                    String finalValue;
                    if (meta.getValue() instanceof List) {
                        // Si es una lista, decide cómo representarla como String.
                        // Podrías tomar el primer elemento, concatenarlos, o serializar la lista a JSON.
                        // Ejemplo: concatenar con comas
                        finalValue = ((List<?>) meta.getValue()).stream()
                                .map(Object::toString)
                                .collect(Collectors.joining(", "));
                        log.trace("MetaData key '{}' tiene un valor de lista, convertido a: {}", meta.getKey(), finalValue);
                    } else if (meta.getValue() instanceof Map) {
                        // Si es un mapa, serialízalo a JSON string o toma un valor específico.
                        // Ejemplo: serializar a JSON (necesitarías ObjectMapper)
                        // ObjectMapper objectMapper = new ObjectMapper();
                        // finalValue = objectMapper.writeValueAsString(meta.getValue());
                        finalValue = meta.getValue().toString(); // O una representación más simple
                        log.trace("MetaData key '{}' tiene un valor de mapa, convertido a: {}", meta.getKey(), finalValue);
                    }
                    else {
                        finalValue = meta.getValue().toString();
                    }
                    metaDataMap.put(meta.getKey(), finalValue);
                }
            }
            customer.setMetaData(metaDataMap);
        }
        return customer;
    }

    @Transactional
    protected void saveCustomers(List<Customer> customers, SyncResult result) {
        if (customers.isEmpty()) {
            log.info("No hay clientes para guardar.");
            result.setSavedItems(0);
            return;
        }
        try {
            List<Customer> savedCustomers = customerRepository.saveAll(customers);
            result.setSavedItems(savedCustomers.size());
            log.info("Guardados/Actualizados {} clientes.", savedCustomers.size());

        } catch (Exception e) {
            log.error("Error al guardar clientes: {}", e.getMessage(), e);
            result.setErrorMessage("Error al guardar clientes: " + e.getMessage());
            throw new SyncFailedException("Error al guardar clientes", e);
        }
    }

    // MODIFICADO: El tipo del parámetro syncRecord ahora es CustomerSyncLogRecord
    private CompletableFuture<SyncResult> prepareSuccessfulResult(SyncResult result, CustomerSyncLogRecord syncRecord, long startTimeMillis) {
        long duration = System.currentTimeMillis() - startTimeMillis;
        result.setSuccess(true);
        result.setDurationMillis(duration);

        syncRecord.setEndTime(LocalDateTime.now());
        syncRecord.setStatus(SyncStatus.COMPLETED);
        try {
            // MODIFICADO: Usar el nuevo repositorio
            customerSyncLogRecordRepository.save(syncRecord);
            log.info("Registro de sincronización de CLIENTES ID {} actualizado a COMPLETED.", syncRecord.getId());
        } catch (Exception logEx) {
            log.error("Error al actualizar el registro de sincronización de CLIENTES ID {} a COMPLETED.", syncRecord.getId(), logEx);
        }

        log.info("Sincronización de CLIENTES completada en {} ms. Resultado: {}", duration, result);
        return CompletableFuture.completedFuture(result);
    }

    // MODIFICADO: El tipo del parámetro syncRecord ahora es CustomerSyncLogRecord
    private CompletableFuture<SyncResult> handleSyncError(SyncResult result, CustomerSyncLogRecord syncRecord, Exception e) {
        log.error("Error en sincronización completa de CLIENTES", e);
        result.setSuccess(false);
        result.setErrorMessage(e.getMessage());
        if (syncRecord.getStartTime() != null) { // Asegurarse que startTime no es null
            result.setDurationMillis(System.currentTimeMillis() - (syncRecord.getStartTime().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()));
        }


        syncRecord.setEndTime(LocalDateTime.now());
        syncRecord.setStatus(SyncStatus.FAILED);
        syncRecord.setErrorMessage(e.getMessage() != null ? e.getMessage().substring(0, Math.min(e.getMessage().length(), 1000)) : "Error desconocido");
        try {
            // MODIFICADO: Usar el nuevo repositorio
            customerSyncLogRecordRepository.save(syncRecord);
            log.info("Registro de sincronización de CLIENTES ID {} actualizado a FAILED.", syncRecord.getId());
        } catch (Exception logEx) {
            log.error("Error al actualizar el registro de sincronización de CLIENTES ID {} a FAILED.", syncRecord.getId(), logEx);
        }
        return CompletableFuture.failedFuture(e instanceof SyncFailedException ? e : new SyncFailedException(e.getMessage(), e));
    }

    // Las clases SyncResult y SyncFailedException pueden permanecer aquí o moverse a un paquete común
    // si decides reutilizarlas tal cual para otros servicios de sincronización.
    // Si las mueves, asegúrate de actualizar los imports.

}