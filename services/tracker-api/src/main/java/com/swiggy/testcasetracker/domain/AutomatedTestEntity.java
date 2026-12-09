package com.swiggy.testcasetracker.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "automated_test")
public class AutomatedTestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workbook_id", nullable = false)
    private Long workbookId;

    @Column(name = "auto_id", nullable = false, columnDefinition = "TEXT")
    private String autoId;

    @Column(columnDefinition = "TEXT")
    private String name = "";

    @Column(columnDefinition = "TEXT")
    private String framework = "";

    @Column(name = "script_path", columnDefinition = "TEXT")
    private String scriptPath = "";

    @Column(name = "suite_tag", columnDefinition = "TEXT")
    private String suiteTag = "";

    @Column(name = "test_level", columnDefinition = "TEXT")
    private String testLevel = "";

    @Column(name = "last_result", columnDefinition = "TEXT")
    private String lastResult = "";

    @Column(name = "last_run_date", columnDefinition = "TEXT")
    private String lastRunDate = "";

    @Column(columnDefinition = "TEXT")
    private String owner = "";

    @Column(columnDefinition = "TEXT")
    private String notes = "";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getWorkbookId() { return workbookId; }
    public void setWorkbookId(Long workbookId) { this.workbookId = workbookId; }
    public String getAutoId() { return autoId; }
    public void setAutoId(String autoId) { this.autoId = autoId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getFramework() { return framework; }
    public void setFramework(String framework) { this.framework = framework; }
    public String getScriptPath() { return scriptPath; }
    public void setScriptPath(String scriptPath) { this.scriptPath = scriptPath; }
    public String getSuiteTag() { return suiteTag; }
    public void setSuiteTag(String suiteTag) { this.suiteTag = suiteTag; }
    public String getTestLevel() { return testLevel; }
    public void setTestLevel(String testLevel) { this.testLevel = testLevel; }
    public String getLastResult() { return lastResult; }
    public void setLastResult(String lastResult) { this.lastResult = lastResult; }
    public String getLastRunDate() { return lastRunDate; }
    public void setLastRunDate(String lastRunDate) { this.lastRunDate = lastRunDate; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}