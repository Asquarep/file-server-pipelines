package org.lamisplus.fileuploadserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.File;
import java.util.Collections;

@SpringBootApplication
public class FileUploadServerApplication {
    public static String userDir = System.getProperty ("user.dir");
    public static void main(String[] args) {
        SpringApplication springApplication = new SpringApplication(new Class[]{FileUploadServerApplication.class});
        springApplication.setDefaultProperties(Collections.singletonMap("spring.config.additional-location", userDir + File.separator + "file-upload-config.yml"));
        springApplication.run(args);
    }
}
