package org.lamisplus.fileuploadserver.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.lamisplus.fileuploadserver.domain.entity.SyncFile;
import org.lamisplus.fileuploadserver.service.SyncFileService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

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

    @PostMapping("/receive-data/{datimId}/{history}/{tracker}/{fileName}")
    public String receiveDataFromAPI(@RequestHeader("version")  String version,
                                                     @RequestHeader("genkey")  String genKey,
                                                     @PathVariable String datimId,
                                                     @PathVariable String history,
                                                     @PathVariable String tracker,
                                                     @PathVariable String fileName,
                                                     @RequestBody byte[] data) throws IOException {
        return service.importFile(data, datimId, genKey, fileName, history, tracker);
    }
}
