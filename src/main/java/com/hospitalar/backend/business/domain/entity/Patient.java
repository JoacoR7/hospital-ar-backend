package com.hospitalar.backend.business.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "patient")
public class Patient extends BaseEntity {
    @Column(nullable = false, unique = true, length = 40)
    private String fictionalDocument;
    @Column(nullable = false, length = 100)
    private String givenName;
    @Column(nullable = false, length = 100)
    private String familyName;
    @Column(nullable = false)
    private LocalDate birthDate;
    @Column(nullable = false, length = 30)
    private String sex;
    @Column(nullable = false)
    private boolean active = true;
    @Column(nullable = false, length = 2000)
    private String admissionReason;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> baseConditions = List.of();
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, String> vitalSigns = new LinkedHashMap<>();
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> dailyEvolution = List.of();
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> currentTreatment = List.of();
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> indications = List.of();
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> positiveStudies = List.of();
}
