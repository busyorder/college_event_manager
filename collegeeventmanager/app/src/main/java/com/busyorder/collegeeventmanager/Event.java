package com.busyorder.collegeeventmanager;

import java.util.List;


public class Event {

    // 🔑 Firebase ID (String, not long)
    private String id;

    // 👤 User who created the event
    private String userId;

    // 📌 Event details
    private String name;
    private String description;
    private String location;

    // ⏰ Event time
    private long dateTimeMillis;

    // 🖼️ Image stored in Firebase Storage (URL)
    private String imageUrl;

    // ✅ Status
    private boolean finished;

    // 📝 Report
    private String reportNotes;

    // 🖼️ Report image (URL)
    private String reportImageUrl;

    // 🕒 Created time
    private long createdAt;

    // 👨‍🎓 Participants
    private List<Student> students;


    // 🔔 Notification flag
    private boolean notificationSent;

    // 🔹 REQUIRED empty constructor for Firebase
    public Event() {}

    // 🔹 FULL constructor
    public Event(String id,
                 String userId,
                 String name,
                 String description,
                 String location,
                 long dateTimeMillis,
                 String imageUrl,
                 boolean finished,
                 String reportNotes,
                 String reportImageUrl,
                 long createdAt,
                 boolean notificationSent) {

        this.id = id;
        this.userId = userId;
        this.name = name;
        this.description = description;
        this.location = location;
        this.dateTimeMillis = dateTimeMillis;
        this.imageUrl = imageUrl;
        this.finished = finished;
        this.reportNotes = reportNotes;
        this.reportImageUrl = reportImageUrl;
        this.createdAt = createdAt;
        this.notificationSent = notificationSent;
    }

    // =====================
    // GETTERS & SETTERS
    // =====================

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public List<Student> getStudents() {
        return students;
    }

    public void setStudents(List<Student> students) {
        this.students = students;
    }


    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public long getDateTimeMillis() { return dateTimeMillis; }
    public void setDateTimeMillis(long dateTimeMillis) { this.dateTimeMillis = dateTimeMillis; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public boolean isFinished() { return finished; }
    public void setFinished(boolean finished) { this.finished = finished; }

    public String getReportNotes() { return reportNotes; }
    public void setReportNotes(String reportNotes) { this.reportNotes = reportNotes; }

    public String getReportImageUrl() { return reportImageUrl; }
    public void setReportImageUrl(String reportImageUrl) { this.reportImageUrl = reportImageUrl; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public boolean isNotificationSent() { return notificationSent; }
    public void setNotificationSent(boolean notificationSent) {
        this.notificationSent = notificationSent;
    }
}
