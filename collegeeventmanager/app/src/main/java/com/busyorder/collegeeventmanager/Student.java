package com.busyorder.collegeeventmanager;

import java.io.Serializable;

public class Student implements Serializable {

    public String name;
    public String rollNo;
    public String department;
    public String year;

    public Student() {}

    public Student(String name, String rollNo, String department, String year) {
        this.name = name;
        this.rollNo = rollNo;
        this.department = department;
        this.year = year;
    }
}