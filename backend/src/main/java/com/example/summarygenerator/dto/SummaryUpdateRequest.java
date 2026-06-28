package com.example.summarygenerator.dto;

import java.util.List;

public class SummaryUpdateRequest {
    private List<String> agenda;
    private List<String> keyDecisions;
    private List<ActionItem> actionItems;

    public List<String> getAgenda() { return agenda; }

    public void setAgenda(List<String> agenda) { this.agenda = agenda; }

    public List<String> getKeyDecisions() { return keyDecisions; }

    public void setKeyDecisions(List<String> keyDecisions) { this.keyDecisions = keyDecisions; }

    public List<ActionItem> getActionItems() { return actionItems; }

    public void setActionItems(List<ActionItem> actionItems) { this.actionItems = actionItems; }
}
