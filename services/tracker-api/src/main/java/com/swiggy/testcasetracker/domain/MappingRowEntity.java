package com.swiggy.testcasetracker.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "mapping_row")
public class MappingRowEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workbook_id", nullable = false)
    private Long workbookId;

    @Column(name = "auto_id", nullable = false, columnDefinition = "TEXT")
    private String autoId;

    @Column(name = "tc_id", nullable = false, columnDefinition = "TEXT")
    private String tcId;

    @Column(columnDefinition = "TEXT")
    private String checks = "";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getWorkbookId() { return workbookId; }
    public void setWorkbookId(Long workbookId) { this.workbookId = workbookId; }
    public String getAutoId() { return autoId; }
    public void setAutoId(String autoId) { this.autoId = autoId; }
    public String getTcId() { return tcId; }
    public void setTcId(String tcId) { this.tcId = tcId; }
    public String getChecks() { return checks; }
    public void setChecks(String checks) { this.checks = checks; }
}