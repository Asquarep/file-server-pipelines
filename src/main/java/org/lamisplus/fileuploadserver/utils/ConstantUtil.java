package org.lamisplus.fileuploadserver.utils;

import java.text.SimpleDateFormat;

public class ConstantUtil {
    public static final String TEMP_BASE_DIR = System.getProperty("user.dir");
    public static final String TEMP_BATCH_DIR = TEMP_BASE_DIR + "/batch/temp/";
    public static final String TEMP_SERVER_DIR = TEMP_BASE_DIR + "/server/temp/";
    public static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyyMMddHHmmss");
    public static final int UN_PROCESSED = 0;
    public static final int PROCESSED = 1;
    public static final int QUEUED_FOR_PROCESSING = -1;

    public static final int ERROR_WHILE_PROCESSING = -2;
    public static final String ERROR_MSG = "Error while processing";


    public static final String DECRYPTION_ERROR_MSG = "Error while processing - Check facility key used for Encryption";
}
