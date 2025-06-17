package ar.com.dual.CustomersApp.Repository;

import ar.com.dual.CustomersApp.Model.CustomerSyncLogRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerSyncLogRecordRepository extends JpaRepository<CustomerSyncLogRecord, Long> {

}