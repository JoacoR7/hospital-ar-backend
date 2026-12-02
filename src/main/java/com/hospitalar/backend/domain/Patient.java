package com.hospitalar.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Entity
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

    protected Patient() {}

    public Patient(String fictionalDocument, String givenName, String familyName, LocalDate birthDate,
                   String sex, String admissionReason, List<String> baseConditions, Map<String, String> vitalSigns,
                   List<String> dailyEvolution, List<String> currentTreatment, List<String> indications,
                   List<String> positiveStudies) {
        update(fictionalDocument, givenName, familyName, birthDate, sex, admissionReason, baseConditions,
                vitalSigns, dailyEvolution, currentTreatment, indications, positiveStudies);
    }

    public void update(String fictionalDocument, String givenName, String familyName, LocalDate birthDate,
                       String sex, String admissionReason, List<String> baseConditions, Map<String, String> vitalSigns,
                       List<String> dailyEvolution, List<String> currentTreatment, List<String> indications,
                       List<String> positiveStudies) {
        this.fictionalDocument = fictionalDocument;
        this.givenName = givenName;
        this.familyName = familyName;
        this.birthDate = birthDate;
        this.sex = sex;
        this.admissionReason = admissionReason;
        this.baseConditions = List.copyOf(baseConditions);
        this.vitalSigns = Map.copyOf(vitalSigns);
        this.dailyEvolution = List.copyOf(dailyEvolution);
        this.currentTreatment = List.copyOf(currentTreatment);
        this.indications = List.copyOf(indications);
        this.positiveStudies = List.copyOf(positiveStudies);
    }

    public void updateVitalSigns(Map<String, String> vitalSigns) { this.vitalSigns = Map.copyOf(vitalSigns); }

    public String getFictionalDocument() { return fictionalDocument; }
    public String getGivenName() { return givenName; }
    public String getFamilyName() { return familyName; }
    public LocalDate getBirthDate() { return birthDate; }
    public String getSex() { return sex; }
    public boolean isActive() { return active; }
    public String getAdmissionReason() { return admissionReason; }
    public List<String> getBaseConditions() { return baseConditions; }
    public Map<String, String> getVitalSigns() { return vitalSigns; }
    public List<String> getDailyEvolution() { return dailyEvolution; }
    public List<String> getCurrentTreatment() { return currentTreatment; }
    public List<String> getIndications() { return indications; }
    public List<String> getPositiveStudies() { return positiveStudies; }
}
