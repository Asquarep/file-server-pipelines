package org.lamisplus.fileuploadserver.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.lamisplus.fileuploadserver.domain.entity.SyncFile;
import org.lamisplus.fileuploadserver.service.SyncFileService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("api/v1/sync-file")
public class SyncFileController {
    private final SyncFileService service;

    @PostMapping(value = "")
    public SyncFile save(@RequestBody SyncFile syncFile) {
        return service.Save(syncFile);
    }

    @PostMapping(value = "/import")
    public String importFile(MultipartFile file,
                               @RequestParam("facilityId") String facilityId,
                               @RequestParam("encryptionKey") String encryptionKey) {
        return service.importFile(file, facilityId, encryptionKey);
    }
}
