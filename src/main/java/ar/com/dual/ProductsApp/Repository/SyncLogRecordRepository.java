package ar.com.dual.ProductsApp.Repository;

import ar.com.dual.ProductsApp.Model.SyncLogRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SyncLogRecordRepository extends JpaRepository<SyncLogRecord, Long> {

}