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

    @PostMapping(value = "/import/{datimId}/{historyId}/{trackerId}/{fileName}/{generationKey}")
    public String importFile(@PathVariable("datimId") String datimId,
                             @PathVariable("historyId") String historyId,
                             @PathVariable("trackerId") String trackerId,
                             @PathVariable("fileName") String fileName,
                             @PathVariable("generationKey") String generationKey,
                             @RequestBody byte[] data) {
        return service.importFile(data, datimId, generationKey, fileName, historyId, trackerId);
    }
}
