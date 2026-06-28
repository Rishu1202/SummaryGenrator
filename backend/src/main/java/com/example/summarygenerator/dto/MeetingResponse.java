package com.example.summarygenerator.dto;

import java.time.LocalDateTime;

public class MeetingResponse {
    private Long id;
    private String title;
    private String content;
    private LocalDateTime meetingDate;
    private LocalDateTime createdAt;
    private SummaryDTO summary;

    public MeetingResponse() {}

    public MeetingResponse(Long id, String title, String content, LocalDateTime meetingDate, LocalDateTime createdAt, SummaryDTO summary) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.meetingDate = meetingDate;
        this.createdAt = createdAt;
        this.summary = summary;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }

    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }

    public void setContent(String content) { this.content = content; }

    public LocalDateTime getMeetingDate() { return meetingDate; }

    public void setMeetingDate(LocalDateTime meetingDate) { this.meetingDate = meetingDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public SummaryDTO getSummary() { return summary; }

    public void setSummary(SummaryDTO summary) { this.summary = summary; }
}
