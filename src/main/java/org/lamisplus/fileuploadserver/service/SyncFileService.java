package org.lamisplus.fileuploadserver.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.lamisplus.fileuploadserver.domain.entity.SyncFile;
import org.lamisplus.fileuploadserver.repository.SyncFileRepository;
import org.lamisplus.fileuploadserver.utils.AESUtil;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.SecretKey;
import java.io.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.GeneralSecurityException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static sun.security.x509.CertificateAlgorithmId.ALGORITHM;

@Service
@RequiredArgsConstructor
@Slf4j
public class SyncFileService {
    private final SyncFileRepository repository;
    private static final String SERVER_DIR_RAW = System.getProperty("user.dir") + "/uploads/raw/";
    private static final String SERVER_DIR_DECRYPTED = System.getProperty("user.dir") + "/uploads/decrypted/";
    private static final String SYNC_KEY_SERVER_URL = "http://localhost:8080/api/v1/facility-key/decrypt-key";

    public SyncFile Save(SyncFile syncFile){
        if(syncFile.getId()==null){
            syncFile.setId(java.util.UUID.randomUUID());
        }
        return repository.save(syncFile);
    }

    public String importFile(MultipartFile multipartFile, String facilityId, String encryptionKey) {
        String message = "";
        boolean isProcessed = false;
        log.info("Initializing data import");
        String encryptedFileName = SERVER_DIR_RAW + multipartFile.getOriginalFilename();

        File inputFile = new File(encryptedFileName);
        try (BufferedOutputStream outputStream = new BufferedOutputStream(new FileOutputStream(inputFile))) {
            try{
                byte[] data = multipartFile.getBytes();
                outputStream.write(data);
                outputStream.close();

                //TODO: add a step to decrypt the files

                String decryptedFileName = SERVER_DIR_DECRYPTED + multipartFile.getOriginalFilename()
                        .replace(".json", "_decrypted.json");

                try {
                    String decryptionKey = GetDecryptionKey(facilityId, encryptionKey);
                    SecretKey secretKey = AESUtil.getPrivateAESKeyFromDB(decryptionKey);
                    log.info("started decrypting...");
                    AESUtil.decryptFile(ALGORITHM, secretKey, AESUtil.generateIv(),
                            new File(encryptedFileName), new File(decryptedFileName));
                    log.info("done decrypting...");
                }
                catch (GeneralSecurityException | IOException e) {
                    e.printStackTrace();
                }
            }
            catch(Exception e){
                e.printStackTrace();
            }

            isProcessed = true;
            message = "File import completed successfully.";
        }
        catch (Exception exception) {
            log.error(exception.getMessage());
            message = exception.getMessage();
        }

        SyncFile syncFile = new SyncFile();
        syncFile.setFileName(encryptedFileName);
        syncFile.setEncryptionKey(encryptionKey);
        syncFile.setProcessed(isProcessed);
        syncFile.setFacilityId(facilityId);
        syncFile.setCreateDate(LocalDateTime.now());
        Save(syncFile);

        return message;
    }

    private String GetDecryptionKey(String facilityId, String encryptedText) throws IOException, InterruptedException {
        // Build the request parameters
        String queryParams = String.format("?facilityId=%s&encryptedMsg=%s",
                URLEncoder.encode(facilityId, java.nio.charset.StandardCharsets.UTF_8),
                URLEncoder.encode(encryptedText, java.nio.charset.StandardCharsets.UTF_8));

        // Replace with your endpoint URL
        String endpoint = SYNC_KEY_SERVER_URL + queryParams;

        // Create HttpClient
        HttpClient httpClient = HttpClient.newHttpClient();

        // Create HttpRequest with GET method
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .header("Content-Type", "application/json")
                .GET()
                .build();

        // Send the request and retrieve the response
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        // return the response
        return response.body();
    }
}
