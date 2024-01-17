package org.lamisplus.fileuploadserver.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.lamisplus.fileuploadserver.domain.dto.CentralPartnerMappingProjection;
import org.lamisplus.fileuploadserver.domain.entity.SyncFile;
import org.lamisplus.fileuploadserver.service.SyncFileService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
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
