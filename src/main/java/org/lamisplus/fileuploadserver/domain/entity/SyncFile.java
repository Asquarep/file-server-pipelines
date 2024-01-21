package org.lamisplus.fileuploadserver.domain.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "sync_file")
@NoArgsConstructor
@Setter
@Getter
@AllArgsConstructor
public class SyncFile {
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "decrypted_file_name", nullable = false)
    private String decryptedFileName;

    @Column(name = "encryption_key", nullable = false)
    private String encryptionKey;

    @Column(name = "processed", nullable = false)
    private Integer processed;

    @Column(name = "facility_id", nullable = false)
    private String facilityId;

    @Column(name = "history_id", nullable = false)
    private String historyId;

    @Column(name = "tracker_id", nullable = false)
    private String trackerId;

    @Column(name = "create_date", nullable = false, updatable = false)
    private LocalDateTime createDate = LocalDateTime.now();

    @Column(name = "modified_date", nullable = false)
    private LocalDateTime modifiedDate = LocalDateTime.now();

    @Column(name = "ingest_start_time")
    private LocalDateTime ingestStartTime;

    @Column(name = "ingest_end_time")
    private LocalDateTime ingestEndTime;

    @Column(name = "ingest_file_name")
    private String ingestFileName;

    @Column(name = "ingest_table_name")
    private String ingestTableName;

    @Column(name = "ingest_status_check")
    private String ingestStatusCheck;

    @Column(name = "json_rec_count")
    private Integer jsonRecordCount;

    @Column(name = "ingest_error_message")
    private String ingestErrorMessage;

    /*@Column(name = "decryption_error")
    @JsonIgnore
    private String decryptionError;*/

}
