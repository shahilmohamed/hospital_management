package com.project.hospitalReport.service;

import com.project.hospitalReport.document.DrugLogHistory;
import com.project.hospitalReport.entity.Doctor;
import com.project.hospitalReport.entity.DrugLog;
import com.project.hospitalReport.repository.DrugLogHistoryRepository;
import com.project.hospitalReport.repository.DrugsLogRepo;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DrugLogMongoService {

    @Autowired
    private DrugLogHistoryRepository drugLogHistoryRepository;

    @Autowired
    private DrugsLogRepo drugsLogRepo;

    public void saveUpdateHistory(DrugLog drugLog, Doctor doctor, Long stockId) {
        DrugLogHistory history = new DrugLogHistory();
        history.setMysqlLogId(drugLog.getId());
        history.setStockId(stockId);
        history.setDrugName(drugLog.getDrugName());
        history.setAddedQuantity(drugLog.getAddedQuantity());
        history.setSoldQuantity(drugLog.getSoldQuantity());
        history.setAvailableQuantity(drugLog.getAvailableQuantity());
        history.setUpdatedDate(drugLog.getUpdatedDate());
        history.setUpdatedTime(drugLog.getUpdatedTime());
        history.setAction(drugLog.getAction());

        if (doctor != null) {
            history.setDoctorId(doctor.getId());
            history.setModifiedBy(doctor.getFirstname() + " " + doctor.getLastname());
        }

        drugLogHistoryRepository.save(history);
    }

    public void saveHistory(DrugLog drugLog, Long mysqlLogId){
        DrugLogHistory history = new DrugLogHistory();
        history.setMysqlLogId(drugLog.getId());
        history.setStockId(drugLog.getStock().getId());
        history.setDrugName(drugLog.getDrugName());
        history.setAddedQuantity(drugLog.getAddedQuantity());
        history.setSoldQuantity(drugLog.getSoldQuantity());
        history.setAvailableQuantity(drugLog.getAvailableQuantity());
        history.setUpdatedDate(drugLog.getUpdatedDate());
        history.setUpdatedTime(drugLog.getUpdatedTime());
        history.setAction(drugLog.getAction());
        history.setDoctorId(mysqlLogId);
        Doctor doctor = drugLog.getDoctor();
        if (doctor != null) {
            history.setDoctorId(doctor.getId());
            history.setModifiedBy(doctor.getFirstname() + " " + doctor.getLastname());
        }
        drugLogHistoryRepository.save(history);
    }

    public Page<DrugLogHistory> getLogByStockId(Long stockId, Pageable pageable) {
        return drugLogHistoryRepository.findByStockId(stockId, pageable);
    }

    // Sync all drug logs from MySQL to MongoDB (batch: 1 MySQL + 1 Mongo read + 1 Mongo write)
    @Transactional
    public int syncAllDrugLogsToMongo() {
        List<DrugLog> allLogs = drugsLogRepo.findAllWithStockAndDoctor();
        if (allLogs.isEmpty()) {
            return 0;
        }

        // Collect all MySQL ids for one Mongo batch lookup
        List<Long> mysqlIds = new ArrayList<>();
        for (DrugLog drugLog : allLogs) {
            mysqlIds.add(drugLog.getId());
        }

        // Load existing Mongo docs once and map by mysqlLogId
        List<DrugLogHistory> existingList = drugLogHistoryRepository.findByMysqlLogIdIn(mysqlIds);
        Map<Long, DrugLogHistory> existingByMysqlId = new HashMap<>();
        for (DrugLogHistory existing : existingList) {
            existingByMysqlId.put(existing.getMysqlLogId(), existing);
        }

        // Build history list in memory (reuse existing doc when present)
        List<DrugLogHistory> historyList = new ArrayList<>();
        for (DrugLog drugLog : allLogs) {
            DrugLogHistory history = existingByMysqlId.get(drugLog.getId());
            if (history == null) {
                history = new DrugLogHistory();
            }
            historyList.add(mapDrugLogToHistory(drugLog, history));
        }

        drugLogHistoryRepository.saveAll(historyList);
        return historyList.size();
    }

    // Map MySQL DrugLog fields onto a Mongo DrugLogHistory document
    private DrugLogHistory mapDrugLogToHistory(DrugLog drugLog, DrugLogHistory history) {
        history.setMysqlLogId(drugLog.getId());
        history.setDrugName(drugLog.getDrugName());
        history.setAddedQuantity(drugLog.getAddedQuantity());
        history.setSoldQuantity(drugLog.getSoldQuantity());
        history.setAvailableQuantity(drugLog.getAvailableQuantity());
        history.setUpdatedDate(drugLog.getUpdatedDate());
        history.setUpdatedTime(drugLog.getUpdatedTime());
        history.setAction(drugLog.getAction());
        if (drugLog.getStock() != null) {
            history.setStockId(drugLog.getStock().getId());
        }
        Doctor doctor = drugLog.getDoctor();
        if (doctor != null) {
            history.setDoctorId(doctor.getId());
            history.setModifiedBy(doctor.getFirstname() + " " + doctor.getLastname());
        }

        return history;
    }

}
