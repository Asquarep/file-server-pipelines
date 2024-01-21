package org.lamisplus.fileuploadserver.service;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.lamisplus.fileuploadserver.domain.entity.SyncFile;
import org.lamisplus.fileuploadserver.repository.CentralPartnerMappingRepository;
import org.lamisplus.fileuploadserver.repository.SyncFileRepository;
import org.lamisplus.fileuploadserver.utils.AESUtil;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.sql.DataSource;
import java.io.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

import static org.lamisplus.fileuploadserver.utils.ConstantUtil.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class QueueManager {

    private final SyncFileRepository repository;

    private final CentralPartnerMappingRepository  centralPartnerMappingRepository;
    private final DataSource dataSource;
    private final Environment env;
    public static final String ALGORITHM = "AES";
    private static final int SELECT_SQL = 1;
    private static final int INSERT_SQL = 2;
    private List<String> facilities;

    private static String FACILITY_ID;

    @Scheduled(fixedRate = 10000) //1,0000 milliseconds = 1 minutes
    public void process() {
        log.info("Starting processing...");
        facilities = new ArrayList<>();
        List<SyncFile> syncFiles = repository.findAllSyncFilesByProcessed(UN_PROCESSED);
        log.info("Starting processing... file size {}", syncFiles.size());
        if(syncFiles != null && !syncFiles.isEmpty()) {
            facilities = centralPartnerMappingRepository
                    .getDatimIds(syncFiles.stream().findFirst().get().getFacilityId());
        }
        //put on queue
        syncFiles = syncFiles.stream()
                .map(syncFile -> {
                    syncFile.setProcessed(QUEUED_FOR_PROCESSING);
                    return syncFile;
                }).collect(Collectors.toList());
        if(syncFiles.isEmpty()) {
            log.info("No file for processing....");
            return;
        }else{
            //add to queue
            repository.saveAll(syncFiles);
        }
        syncFiles.parallelStream().forEach(syncFile-> {
            FACILITY_ID = syncFile.getFacilityId();
            processFile(syncFile);
        });
    }

    public void processFile(SyncFile syncFile){

        //get file for processing...
        Path filePath = getFileToProcess(syncFile);
        String decryptionKey;
        String decryptedFileName = null;
        try {
            decryptionKey = getDecryptionKey(syncFile.getFacilityId(), syncFile.getEncryptionKey());
            log.info("Gotten decryption key for facility {}", syncFile.getFacilityId());

            decryptedFileName = decryptFile(filePath.toString(), decryptionKey);
            log.info("Decrypted file ... {}", decryptedFileName);

            //save file content in DB
            //saveFileContent(decryptedFileName);
            //log.info("Saved file to database ... {}", decryptedFileName);

            //save file information
            syncFile.setProcessed(PROCESSED);
            repository.save(syncFile);

        } catch (IOException | InterruptedException e){
            syncFile.setIngestErrorMessage(e.getMessage().substring(0, 900));
            syncFile.setProcessed(ERROR_WHILE_PROCESSING);
            syncFile.setDecryptedFileName(getPrintStack(e));
            log.error("Error while decrypting is {}", e.getMessage());
            repository.save(syncFile);
        } catch(NoSuchPaddingException | IllegalBlockSizeException | NoSuchAlgorithmException |
                 InvalidKeySpecException | BadPaddingException | InvalidKeyException e) {
            if(facilities != null && !facilities.isEmpty()){
                syncFile.setFacilityId(facilities.get(0));
                facilities.remove(0);
                processFile(syncFile);
            }
            syncFile.setIngestErrorMessage(e.getMessage().substring(0, 900));
            syncFile.setProcessed(ERROR_WHILE_PROCESSING);
            //syncFile.setDecryptedFileName(getPrintStack(e));
            log.error("Error while decrypting is {}", e.getMessage());
            repository.save(syncFile);
            //throw new RuntimeException(e);
        }
        log.info("Finished processing file ... {}", syncFile.getFileName());

    }

    private String getPrintStack(Exception e){
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        e.printStackTrace(pw);
        String stackTrace = sw.toString(); // stack trace as a string
        pw.close();
        return stackTrace;
    }
    public Path getFileToProcess(SyncFile syncFile){
        if(syncFile != null){
            return Path.of(TEMP_SERVER_DIR + File.separator + (FACILITY_ID != null || !FACILITY_ID.isEmpty() ? FACILITY_ID : syncFile.getFacilityId()) + File.separator + syncFile.getDecryptedFileName());
        }
        return null;
    }

    private String getDecryptionKey(String facilityId, String encryptedText) throws IOException, InterruptedException {
        String queryParams = String.format("?facilityId=%s&encryptedMsg=%s",
                URLEncoder.encode(facilityId, java.nio.charset.StandardCharsets.UTF_8),
                URLEncoder.encode(encryptedText, java.nio.charset.StandardCharsets.UTF_8));

        String endpoint = env.getProperty("lamisplus.key-server-url") + queryParams;

        HttpClient httpClient = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .header("Content-Type", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return response.body();
    }

    private String decryptFile(String encryptedFileName, String decryptionKey)
            throws NoSuchPaddingException, IllegalBlockSizeException, NoSuchAlgorithmException, InvalidKeySpecException, BadPaddingException, IOException, InvalidKeyException {
        String decryptedFileName = encryptedFileName.replace(".json", "_decrypted.json");
        try {
            SecretKey secretKey = AESUtil.getPrivateAESKeyFromDB(decryptionKey);
            log.info("started decrypting "+ new File(decryptedFileName).getName());
            AESUtil.decryptFile(ALGORITHM, secretKey, AESUtil.generateIv(),
                    new File(encryptedFileName), new File(decryptedFileName));
            log.info("done decrypting...");
            return decryptedFileName;
        } catch (GeneralSecurityException | IOException e) {
            e.printStackTrace();
            throw e;
        }
        //return encryptedFileName;
    }

    private boolean saveFileContent(String filePath){
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode rootNode = objectMapper.readTree(new File(filePath));

            String tableName = getTableName(filePath);

            List<JsonNode> jsonNodes = new ArrayList<>();
            for (JsonNode jsonNode : rootNode) {
                jsonNodes.add(jsonNode);
            }

            // Process in batch
            saveToDatabase(tableName, jsonNodes);

            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static String getTableName(String jsonFilePath) {
        String fileName = new File(jsonFilePath).getName();
        //remove the date and .json extension to get tableName
        return fileName.substring(0, fileName.length()-30);
    }

    private void saveToDatabase(String tableName, List<JsonNode> jsonNodes) {
        String selectSQL = buildSql(tableName, jsonNodes.get(0), SELECT_SQL);
        String insertSQL = buildSql(tableName, jsonNodes.get(0), INSERT_SQL);

        try (Connection connection = dataSource.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(insertSQL);
             PreparedStatement preparedStatement2 = connection.prepareStatement(selectSQL)) {

            ResultSetMetaData metaData = preparedStatement2.getMetaData();

            for (JsonNode jsonNode : jsonNodes) {
                try {
                    setParameterValue(preparedStatement, metaData, jsonNode);
                    preparedStatement.addBatch(); // Add each statement to the batch
                }
                catch (Exception e){
                    e.printStackTrace();
                }
            }

            // Execute the batch
            preparedStatement.executeBatch();
            log.info(jsonNodes.size() +" records inserted in " + tableName);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void setParameterValue(PreparedStatement ps, ResultSetMetaData metaData, JsonNode valueNode) throws SQLException {
        int index = 1;

        for (JsonNode value : valueNode) {
            int columnType = metaData.getColumnType(index);
            if(metaData.getColumnName(index).equals("id")) {
                index++;
                continue;
            }
            try {
                switch (columnType) {
                    case Types.VARCHAR:
                    case Types.CHAR:
                        ps.setString(index, value.asText());
                        break;
                    case Types.INTEGER:
                        ps.setInt(index, value.asInt());
                        break;
                    case Types.BIGINT:
                        ps.setLong(index, value.asLong());
                        break;
                    case Types.DOUBLE:
                        ps.setDouble(index, value.asDouble());
                        break;
                    case Types.BIT, Types.BOOLEAN:
                        ps.setBoolean(index, value.asBoolean());
                        break;
                    case Types.DATE:
                        if (validateJsonNode(value)) {
                            ps.setDate(index, null);
                        } else{
                            ps.setDate(index, java.sql.Date.valueOf(value.asText()));
                        }
                        break;
                    case Types.TIMESTAMP:
                        if (validateJsonNode(value)) {
                            ps.setDate(index, null);
                        }
                        else {
                            ps.setTimestamp(index, java.sql.Timestamp.valueOf(value.asText()));
                        }
                        break;
                    case Types.OTHER:
                        ps.setObject(index, value, Types.OTHER);
                        break;
                    default:
                        ps.setObject(index, value.asText(), columnType);
                }
            }
            catch (Exception e){
                e.printStackTrace();
            }

            index++;
        }
    }
    private Boolean validateJsonNode(JsonNode value){
        if(value != null || value.asText().contains("null") || value.toString().trim().length()==0)
            return true;
        return false;
    }

    private String buildSql(String tableName, JsonNode jsonNode, int sqlType) {
        StringBuilder columns = new StringBuilder();
        StringBuilder values = new StringBuilder();

        Iterator<String> fieldNames = jsonNode.fieldNames();
        while (fieldNames.hasNext()) {
            String columnName = fieldNames.next();

            if(columnName.equals("id")) continue;

            columns.append(columnName).append(",");
            values.append("?,");
        }

        columns.deleteCharAt(columns.length() - 1);
        values.deleteCharAt(values.length() - 1);

        if(sqlType == INSERT_SQL) {
            return String.format("INSERT INTO %s (%s) VALUES (%s)", tableName, columns, values);
        }
        else {
            return String.format("SELECT %s FROM %s", columns, tableName);
        }
    }
}
