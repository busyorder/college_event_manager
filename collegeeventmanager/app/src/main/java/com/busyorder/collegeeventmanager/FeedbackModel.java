package com.busyorder.collegeeventmanager;

public class FeedbackModel {

    private String studentName;
    private String department;
    private String year;
    private String feedback;

    private String id;

    public void setId(String id) { this.id = id; }
    public String getId() { return id; }


    public FeedbackModel() {}

    public String getStudentName() { return studentName; }
    public String getDepartment() { return department; }
    public String getYear() { return year; }
    public String getFeedback() { return feedback; }
}
