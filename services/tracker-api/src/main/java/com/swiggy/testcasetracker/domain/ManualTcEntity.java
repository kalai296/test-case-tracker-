package com.swiggy.testcasetracker.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "manual_tc")
public class ManualTcEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workbook_id", nullable = false)
    private Long workbookId;

    @Column(name = "tc_id", nullable = false)
    private String tcId;

  @Column(nullable = false)
  private String module = "";

  private String story = "";
  private String title = "";
  private String preconditions = "";
  private String steps = "";

  @Column(name = "expected_result")
  private String expectedResult = "";

  private String priority = "";
  private String type = "Functional";

  @Column(name = "automation_decision")
  private String automationDecision = "";

  private String owner = "";
  private String notes = "";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getWorkbookId() { return workbookId; }
    public void setWorkbookId(Long workbookId) { this.workbookId = workbookId; }
    public String getTcId() { return tcId; }
    public void setTcId(String tcId) { this.tcId = tcId; }
    public String getModule() { return module; }
    public void setModule(String module) { this.module = module; }
    public String getStory() { return story; }
    public void setStory(String story) { this.story = story; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getPreconditions() { return preconditions; }
    public void setPreconditions(String preconditions) { this.preconditions = preconditions; }
    public String getSteps() { return steps; }
    public void setSteps(String steps) { this.steps = steps; }
    public String getExpectedResult() { return expectedResult; }
    public void setExpectedResult(String expectedResult) { this.expectedResult = expectedResult; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getAutomationDecision() { return automationDecision; }
    public void setAutomationDecision(String automationDecision) { this.automationDecision = automationDecision; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}