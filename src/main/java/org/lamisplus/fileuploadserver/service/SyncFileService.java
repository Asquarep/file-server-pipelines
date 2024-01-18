package org.lamisplus.fileuploadserver.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.lamisplus.fileuploadserver.domain.dto.CentralPartnerMappingProjection;
import org.lamisplus.fileuploadserver.domain.entity.SyncFile;
import org.lamisplus.fileuploadserver.repository.CentralPartnerMappingRepository;
import org.lamisplus.fileuploadserver.repository.SyncFileRepository;
import org.lamisplus.fileuploadserver.utils.AESUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.sql.DataSource;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.lamisplus.fileuploadserver.utils.ConstantUtil.TEMP_SERVER_DIR;
import static org.lamisplus.fileuploadserver.utils.ConstantUtil.UN_PROCESSED;

@Service
@RequiredArgsConstructor
@Slf4j
public class SyncFileService {
    public static final int PROCESSED = 2;
    private final SyncFileRepository repository;
    private final DataSource dataSource;
    private final CentralPartnerMappingRepository centralPartnerMappingRepository;

    @Autowired
    private Environment env;
    public static final String ALGORITHM = "AES";
    //private static final String SERVER_DIR_RAW = System.getProperty("user.dir") + "/uploads/raw/";
    private static final int SELECT_SQL = 1;
    private static final int INSERT_SQL = 2;

    public SyncFile Save(SyncFile syncFile){
        if(syncFile.getId()==null){
            syncFile.setId(java.util.UUID.randomUUID());
        }
        return repository.save(syncFile);
    }

    public SyncFile findByFacilityIdAndFileName(String facilityId, String fileName){
        return repository.findSyncFileByFacilityIdAndFileName(facilityId, fileName);
    }

    public List<SyncFile> findAllForFacilityAndDate(String facilityId){
        return repository.findAllForFacilityAndDate(facilityId, UN_PROCESSED);
    }

    private String createDirectory(String datimId) {
        Path path = Paths.get(TEMP_SERVER_DIR + datimId + File.separator);
        log.info("path {}", path);
        if(!Files.exists(path)) {
            try {
                Files.createDirectories(path);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return path.toString();
    }

    public String importFile(byte[] data, String datimId, String encryptionKey,
                             String fileName, String historyId, String trackerId) {
        String message = "";
        log.info("Initializing data import");
        String encryptedFileName = createDirectory(datimId) + File.separator + fileName;
        log.info("encryptedFileName {}", encryptedFileName);

        File inputFile = new File(encryptedFileName);
        try (BufferedOutputStream outputStream = new BufferedOutputStream(new FileOutputStream(inputFile))) {
            try {
                outputStream.write(data);
                outputStream.close();

                //Decrypt file
                //String decryptionKey = getDecryptionKey(datimId, encryptionKey);
                //String decryptedFileName = decryptFile(encryptedFileName, decryptionKey);

                //save file content in DB
                //boolean processed = false; //saveFileContent(decryptedFileName);

                //save file information
                SyncFile syncFile = new SyncFile();
                syncFile.setFileName(new File(encryptedFileName).getName());
                syncFile.setDecryptedFileName(new File(encryptedFileName).getName());
                syncFile.setEncryptionKey(encryptionKey);
                syncFile.setProcessed(UN_PROCESSED);
                syncFile.setFacilityId(datimId);
                syncFile.setHistoryId(historyId);
                syncFile.setTrackerId(trackerId);
                syncFile.setCreateDate(LocalDateTime.now());
                syncFile.setId(java.util.UUID.randomUUID());
                repository.save(syncFile);
            }
            catch(Exception e){
                e.printStackTrace();
            }

            message = "File saved successfully.";
        }
        catch (Exception exception) {
            log.error(exception.getMessage());
            message = exception.getMessage();
        }

        return message;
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

    public List<CentralPartnerMappingProjection> getFacilityPatientCount() {
        return centralPartnerMappingRepository.getFacilityPatientCount();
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
                        if (value.toString().trim().length()==0) {
                            ps.setDate(index, null);
                        }
                        else{
                            ps.setDate(index, java.sql.Date.valueOf(value.asText()));
                        }
                        break;
                    case Types.TIMESTAMP:
                        if (value.toString().trim().length()==0) {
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

    private String buildSql(String tableName, JsonNode jsonNode, int sqlType) {
        StringBuilder columns = new StringBuilder();
        StringBuilder values = new StringBuilder();

        Iterator<String> fieldNames = jsonNode.fieldNames();
        while (fieldNames.hasNext()) {
            String columnName = fieldNames.next();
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
