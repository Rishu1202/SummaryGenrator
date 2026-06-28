package com.example.summarygenerator.dto;

import java.util.ArrayList;
import java.util.List;

public class SummaryDTO {
    private List<String> agenda = new ArrayList<>();
    private List<String> keyDecisions = new ArrayList<>();
    private List<ActionItem> actionItems = new ArrayList<>();

    public SummaryDTO() {}

    public List<String> getAgenda() { return agenda; }

    public void setAgenda(List<String> agenda) { this.agenda = agenda; }

    public List<String> getKeyDecisions() { return keyDecisions; }

    public void setKeyDecisions(List<String> keyDecisions) { this.keyDecisions = keyDecisions; }

    public List<ActionItem> getActionItems() { return actionItems; }

    public void setActionItems(List<ActionItem> actionItems) { this.actionItems = actionItems; }
}
