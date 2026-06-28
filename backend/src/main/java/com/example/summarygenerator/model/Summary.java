package com.example.summarygenerator.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "summaries")
public class Summary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "meeting_id", unique = true)
    private Meeting meeting;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String agendaJson;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String keyDecisionsJson;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String actionItemsJson;

    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Getters and setters
    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public Meeting getMeeting() { return meeting; }

    public void setMeeting(Meeting meeting) { this.meeting = meeting; }

    public String getAgendaJson() { return agendaJson; }

    public void setAgendaJson(String agendaJson) { this.agendaJson = agendaJson; }

    public String getKeyDecisionsJson() { return keyDecisionsJson; }

    public void setKeyDecisionsJson(String keyDecisionsJson) { this.keyDecisionsJson = keyDecisionsJson; }

    public String getActionItemsJson() { return actionItemsJson; }

    public void setActionItemsJson(String actionItemsJson) { this.actionItemsJson = actionItemsJson; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
