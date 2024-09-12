package org.nomis.fileserver.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.nomis.fileserver.domain.entity.SyncFile;
import org.nomis.fileserver.service.SyncFileService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("api/v1/sync-file")
public class SyncFileController {
    private final SyncFileService service;

//    @PostMapping(value = "/import/{cbo_project_id}/{historyId}/{trackerId}/{fileName}/{generationKey}")
    @PostMapping(value = "/import/{cbo_project_id}/{historyId}/{trackerId}/{fileName}")
    public String importFile(@PathVariable("cbo_project_id") String cbo_project_id,
                             @PathVariable("historyId") String historyId,
                             @PathVariable("trackerId") String trackerId,
                             @PathVariable("fileName") String fileName,
                             @RequestParam("generationKey") String generationKey,
                             @RequestBody byte[] data) {
        log.info("file entering the importFile controller...");
        return service.importFile(data, cbo_project_id, generationKey, fileName, historyId, trackerId);
    }

//    @PostMapping(value = "/import-old")
//    public String importFile(MultipartFile file,
//                             @RequestParam("cbo_project_id") String cbo_project_id,
//                             @RequestParam("historyId") String historyId,
//                             @RequestParam("trackerId") String trackerId,
//                             @RequestParam("fileName") String fileName,
//                             @RequestParam("generationKey") String generationKey) throws IOException {
//        byte[] data = file.getBytes();
//        return service.importFile(data, cbo_project_id, generationKey, fileName, historyId, trackerId);
//    }

//    @PostMapping("/receive-data/{cbo_project_id}/{history}/{tracker}/{fileName}")
//    public String receiveDataFromAPI(@RequestHeader("version")  String version,
//                                                     @RequestHeader("genkey")  String genKey,
//                                                     @PathVariable String cbo_project_id,
//                                                     @PathVariable String history,
//                                                     @PathVariable String tracker,
//                                                     @PathVariable String fileName,
//                                                     @RequestBody byte[] data) throws IOException {
//        return service.importFile(data, cbo_project_id, genKey, fileName, history, tracker);
//    }

    @GetMapping(value = "/file-processing-status")
    public List<SyncFile> getFileProcessingStatus(@RequestParam("cbo_project_id") String cbo_project_id) {
        return service.findAllForCboProjectAndStatus(cbo_project_id);
    }
}
