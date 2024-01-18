package org.lamisplus.fileuploadserver.repository;

import org.lamisplus.fileuploadserver.domain.entity.SyncFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SyncFileRepository extends JpaRepository<SyncFile, UUID> {
    SyncFile findSyncFileByFacilityIdAndFileName(String facilityId, String fileName);

    @Query(value = "SELECT * FROM sync_file " +
        "WHERE facility_id=?1 AND processed != ?2", nativeQuery = true)
    List<SyncFile> findAllForFacilityAndDate(String facilityId, Integer status);

    Optional<SyncFile> findByProcessed(int processed);


    @Query(value = "SELECT * FROM sync_file " +
            "WHERE facility_id = (SELECT facility_id FROM sync_file WHERE processed=?1 ORDER BY create_date ASC LIMIT 1) " +
            "AND processed=?1", nativeQuery = true)
    List<SyncFile> findAllSyncFilesByProcessed(int processed);
}
