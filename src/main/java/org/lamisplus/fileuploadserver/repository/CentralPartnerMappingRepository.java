package org.lamisplus.fileuploadserver.repository;


import org.lamisplus.fileuploadserver.domain.dto.CentralPartnerMappingProjection;
import org.lamisplus.fileuploadserver.domain.entity.CentralPartnerMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CentralPartnerMappingRepository extends JpaRepository<CentralPartnerMapping, Long> {
    @Query(value = "SELECT patient_count AS patientCount, datim_id AS datimId FROM central_partner_mapping ", nativeQuery = true)
    List<CentralPartnerMappingProjection> getFacilityPatientCount();
}
