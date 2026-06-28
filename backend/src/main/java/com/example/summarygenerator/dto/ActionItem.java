package com.example.summarygenerator.dto;

public class ActionItem {
    private String owner;
    private String task;
    private String dueDate;

    public ActionItem() {}

    public ActionItem(String owner, String task, String dueDate) {
        this.owner = owner;
        this.task = task;
        this.dueDate = dueDate;
    }

    public String getOwner() { return owner; }

    public void setOwner(String owner) { this.owner = owner; }

    public String getTask() { return task; }

    public void setTask(String task) { this.task = task; }

    public String getDueDate() { return dueDate; }

    public void setDueDate(String dueDate) { this.dueDate = dueDate; }
}
