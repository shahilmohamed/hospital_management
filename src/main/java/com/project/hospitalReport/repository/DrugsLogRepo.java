package com.project.hospitalReport.repository;

import com.project.hospitalReport.entity.DrugLog;
import com.project.hospitalReport.entity.DrugsStock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DrugsLogRepo extends JpaRepository<DrugLog, Long> {
    Page<DrugLog> findByStock(DrugsStock stock, Pageable pageable);

    List<DrugLog> findByStock(DrugsStock stock);

    Page<DrugLog> findByStockAndUpdatedDateBetween(DrugsStock stock, LocalDate fromDate, LocalDate toDate, Pageable pageable);

    // Load stock and doctor in one query to avoid N+1 during sync
    @Query("SELECT d FROM DrugLog d LEFT JOIN FETCH d.stock LEFT JOIN FETCH d.doctor")
    List<DrugLog> findAllWithStockAndDoctor();
}
