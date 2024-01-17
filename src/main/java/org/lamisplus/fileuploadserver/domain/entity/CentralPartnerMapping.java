package org.lamisplus.fileuploadserver.domain.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.annotation.CreatedDate;
import java.io.Serializable;

@Data
@Entity
@EqualsAndHashCode
@Table(name = "central_partner_mapping")
public class CentralPartnerMapping implements Serializable {
    @Id
    @Column(name = "id", updatable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Basic
    @Column(name = "facility_id")
    @JsonIgnore
    private Long facilityId;

    @Basic
    @Column(name = "datim_id")
    private String datimId;

    @Basic
    @Column(name = "facility_name")
    private String facilityName;

    @CreatedDate
    @Column(name = "facility_state")
    private String state;

    @Basic
    @Column(name = "facility_lga")
    private String lga;

    @Basic
    @Column(name = "ip_code")
    private Long ipCode;

    @Basic
    @Column(name = "ip_name")
    private String ipName;

    @Basic
    @Column(name = "patient_count")
    private Integer patientCount;
}
