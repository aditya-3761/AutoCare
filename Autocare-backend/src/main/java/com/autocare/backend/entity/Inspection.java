
package com.autocare.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "inspections")
public class Inspection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long inspectionId;

    @ManyToOne
    @JoinColumn(name = "record_id", nullable = false)
    private ServiceRecord serviceRecord;

    @Column(nullable = false, length = 1000)
    private String vehicleCondition;

    @Column(length = 2000)
    private String problemsFound;

    @Column(length = 2000)
    private String recommendedRepairs;

    private String inspectionStatus = "PENDING";

    private LocalDateTime inspectionDate;

    private LocalDateTime createdAt;

    public Inspection() {
    }

    @PrePersist
    public void onCreate() {
        if (inspectionDate == null) {
            inspectionDate = LocalDateTime.now();
        }

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }

        if (inspectionStatus == null) {
            inspectionStatus = "PENDING";
        }
    }

    public Long getInspectionId() {
        return inspectionId;
    }

    public void setInspectionId(Long inspectionId) {
        this.inspectionId = inspectionId;
    }

    public ServiceRecord getServiceRecord() {
        return serviceRecord;
    }

    public void setServiceRecord(ServiceRecord serviceRecord) {
        this.serviceRecord = serviceRecord;
    }

    public String getVehicleCondition() {
        return vehicleCondition;
    }

    public void setVehicleCondition(String vehicleCondition) {
        this.vehicleCondition = vehicleCondition;
    }

    public String getProblemsFound() {
        return problemsFound;
    }

    public void setProblemsFound(String problemsFound) {
        this.problemsFound = problemsFound;
    }

    public String getRecommendedRepairs() {
        return recommendedRepairs;
    }

    public void setRecommendedRepairs(String recommendedRepairs) {
        this.recommendedRepairs = recommendedRepairs;
    }

    public String getInspectionStatus() {
        return inspectionStatus;
    }

    public void setInspectionStatus(String inspectionStatus) {
        this.inspectionStatus = inspectionStatus;
    }

    public LocalDateTime getInspectionDate() {
        return inspectionDate;
    }

    public void setInspectionDate(LocalDateTime inspectionDate) {
        this.inspectionDate = inspectionDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
