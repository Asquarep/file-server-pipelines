package org.nomis.fileserver.service;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.nomis.fileserver.domain.entity.SyncFile;
import org.nomis.fileserver.repository.CentralPartnerMappingRepository;
import org.nomis.fileserver.repository.SyncFileRepository;
import org.nomis.fileserver.utils.AESUtil;
import org.nomis.fileserver.utils.ConstantUtil;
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
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.sql.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class QueueManager {

    private final SyncFileRepository repository;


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
        List<SyncFile> syncFiles = repository.findAllSyncFilesByProcessed(ConstantUtil.UN_PROCESSED);
        log.info("Starting processing... file size {}", syncFiles.size());
        //put on queue
        syncFiles = syncFiles.stream()
                .map(syncFile -> {
                    syncFile.setProcessed(ConstantUtil.QUEUED_FOR_PROCESSING);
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
            /*FACILITY_ID = */syncFile.getCboProjectId();
            processFile(syncFile);
        });
    }

    /**
     *
     * @param syncFile
     */
    public void processFile(SyncFile syncFile){
        if(syncFile.getFileName().contains("meta_data"))return;
        //get file for processing...
        Path filePath = getFileToProcess(syncFile);
        String decryptionKey;
        String decryptedFileName = null;
        try {
            decryptionKey = getDecryptionKey(syncFile.getCboProjectId(), syncFile.getEncryptionKey());
            log.info("Gotten decryption key for facility {}", syncFile.getCboProjectId());

            decryptedFileName = decryptFile(filePath.toString(), decryptionKey);
            log.info("Decrypted file ... {}", decryptedFileName);

            //save file information
            syncFile.setProcessed(ConstantUtil.PROCESSED);
            repository.save(syncFile);

        } catch (IOException e) {
            catchingError(syncFile, e);
        }catch (InterruptedException e){
            catchingError(syncFile, e);
        } catch(NoSuchPaddingException e) {
            catchingError(syncFile, e);
        }catch (InvalidKeyException e){
            catchingError(syncFile, e);
        }catch (BadPaddingException e){
            catchingError(syncFile, e);
        } catch (InvalidKeySpecException e){
            catchingError(syncFile, e);
        }catch (NoSuchAlgorithmException e){
            catchingError(syncFile, e);
        } catch (IllegalBlockSizeException e){
            catchingError(syncFile, e);
        } catch (Exception e){
            catchingError(syncFile, e);
        }
        log.info("Finished processing file ... {}", syncFile.getFileName());

    }

    /**
     *
     * @param syncFile
     * @param e
     */
    private void catchingError(SyncFile syncFile, Exception e){
        syncFile.setIngestErrorMessage(e.getMessage());
        syncFile.setProcessed(ConstantUtil.ERROR_WHILE_PROCESSING);
        log.error("Error while decrypting is {}", e.getMessage());
        repository.save(syncFile);
    }


    /**
     *
     * @param e
     * @return
     */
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
            return Path.of(ConstantUtil.TEMP_SERVER_DIR + File.separator +  syncFile.getCboProjectId() + File.separator + syncFile.getDecryptedFileName());
        }
        return null;
    }

    /**
     *
     * @param facilityId
     * @param encryptedText
     * @return
     * @throws IOException
     * @throws InterruptedException
     */
    private String getDecryptionKey(String facilityId, String encryptedText) throws IOException, InterruptedException {
        String queryParams = String.format("?facilityId=%s&encryptedMsg=%s",
                URLEncoder.encode(facilityId, java.nio.charset.StandardCharsets.UTF_8),
                URLEncoder.encode(encryptedText, java.nio.charset.StandardCharsets.UTF_8));
        log.info("Encrypted Text: {}", encryptedText);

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

    /**
     *
     * @param encryptedFileName
     * @param decryptionKey
     * @return
     * @throws NoSuchPaddingException
     * @throws IllegalBlockSizeException
     * @throws NoSuchAlgorithmException
     * @throws InvalidKeySpecException
     * @throws BadPaddingException
     * @throws IOException
     * @throws InvalidKeyException
     */
    private String decryptFile(String encryptedFileName, String decryptionKey)
            throws NoSuchPaddingException, IllegalBlockSizeException, NoSuchAlgorithmException,
            InvalidKeySpecException, BadPaddingException, IOException, InvalidKeyException {
        String decryptedFileName = encryptedFileName.replace(".json", "_decrypted.json");
        log.info("Key: {}", decryptionKey);
        SecretKey secretKey = AESUtil.getPrivateAESKeyFromDB(decryptionKey);
        log.info("started decrypting "+ new File(decryptedFileName).getName());
        log.info("File name: {}", encryptedFileName);
        AESUtil.decryptFile(ALGORITHM, secretKey, AESUtil.generateIv(),
                new File(encryptedFileName), new File(decryptedFileName));
        log.info("done decrypting...");
        return decryptedFileName;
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

    /**
     *
     * @param jsonFilePath
     * @return
     */
    private static String getTableName(String jsonFilePath) {
        String fileName = new File(jsonFilePath).getName();
        //remove the date and .json extension to get tableName
        return fileName.substring(0, fileName.length()-30);
    }


    /**
     *
     * @param tableName
     * @param jsonNodes
     */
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

    /**
     *
     * @param ps
     * @param metaData
     * @param valueNode
     * @throws SQLException
     */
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

    /**
     *
     * @param value
     * @return
     */
    private Boolean validateJsonNode(JsonNode value){
        if(value != null || value.asText().contains("null") || value.toString().trim().length()==0)
            return true;
        return false;
    }

    /**
     *
     * @param tableName
     * @param jsonNode
     * @param sqlType
     * @return
     */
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
