package org.lamisplus.fileuploadserver.repository;

import org.lamisplus.fileuploadserver.domain.entity.SyncFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SyncFileRepository extends JpaRepository<SyncFile, UUID> {
    SyncFile findSyncFileByCboProjectIdAndFileName(String facilityId, String fileName);

    @Query(value = "SELECT * FROM sync_file " +
        "WHERE cbo_project_id=?1 AND processed != ?2", nativeQuery = true)
    List<SyncFile> findAllForCboProjectAndStatus(String cbo_project_id, Integer status);

    Optional<SyncFile> findByProcessed(int processed);


    @Query(value = "SELECT * FROM sync_file " +
            "WHERE cbo_project_id = (SELECT cbo_project_id FROM sync_file WHERE processed=?1 ORDER BY create_date ASC LIMIT 1) " +
            "AND processed=?1", nativeQuery = true)
    List<SyncFile> findAllSyncFilesByProcessed(int processed);
}
