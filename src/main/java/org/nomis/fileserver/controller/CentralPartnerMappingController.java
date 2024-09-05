package org.nomis.fileserver.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.nomis.fileserver.domain.dto.CentralPartnerMappingProjection;
import org.nomis.fileserver.service.SyncFileService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("api/v1/partner-mapping")
public class CentralPartnerMappingController {
    private final SyncFileService service;

    @GetMapping(value = "/facility-patient-count")
    public List<CentralPartnerMappingProjection> getFileProcessingStatus() {
        return service.getFacilityPatientCount();
    }
}
