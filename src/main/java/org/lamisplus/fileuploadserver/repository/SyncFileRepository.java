package org.lamisplus.fileuploadserver.repository;

import org.lamisplus.fileuploadserver.domain.entity.SyncFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SyncFileRepository extends JpaRepository<SyncFile, UUID> {
    SyncFile findSyncFileByFacilityIdAndFileName(String facilityId, String fileName);
}
