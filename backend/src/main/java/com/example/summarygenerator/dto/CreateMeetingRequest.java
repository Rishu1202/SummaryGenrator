package com.example.summarygenerator.dto;

import jakarta.validation.constraints.NotBlank;

public class CreateMeetingRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String content;

    private String meetingDate; // ISO string like 2026-06-27T09:00:00
    private Boolean usePast = Boolean.FALSE;

    public String getTitle() { return title; }

    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }

    public void setContent(String content) { this.content = content; }

    public String getMeetingDate() { return meetingDate; }

    public void setMeetingDate(String meetingDate) { this.meetingDate = meetingDate; }

    public Boolean getUsePast() { return usePast; }

    public void setUsePast(Boolean usePast) { this.usePast = usePast; }
}
