package com.example.summarygenerator.service;

import com.example.summarygenerator.dto.ActionItem;
import com.example.summarygenerator.dto.SummaryDTO;
import com.example.summarygenerator.model.Meeting;
import com.example.summarygenerator.model.Summary;
import com.example.summarygenerator.repository.MeetingRepository;
import com.example.summarygenerator.repository.SummaryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class SummarizationService {

    private final MeetingRepository meetingRepository;
    private final SummaryRepository summaryRepository;
    private final GeminiClient geminiClient;
    private final ObjectMapper mapper = new ObjectMapper();
    private final boolean mockEnabled;

    public SummarizationService(MeetingRepository meetingRepository,
                                SummaryRepository summaryRepository,
                                GeminiClient geminiClient,
                                @org.springframework.beans.factory.annotation.Value("${ai.mock.enabled:false}") boolean mockEnabled) {
        this.meetingRepository = meetingRepository;
        this.summaryRepository = summaryRepository;
        this.geminiClient = geminiClient;
        this.mockEnabled = mockEnabled;
    }

    @Transactional
    public SummaryDTO summarizeMeeting(Meeting meeting, boolean usePast) {
        try {
            String ragContext = usePast ? buildRagContext(meeting.getId()) : null;
            SummaryDTO ai = mockEnabled
                    ? mockSummarize(meeting.getContent(), null)
                    : geminiClient.generateSummary(meeting.getContent(), ragContext, null);

            Summary summary = summaryRepository.findByMeeting(meeting).orElseGet(() -> {
                Summary s = new Summary();
                s.setMeeting(meeting);
                return s;
            });

            summary.setAgendaJson(mapper.writeValueAsString(ai.getAgenda()));
            summary.setKeyDecisionsJson(mapper.writeValueAsString(ai.getKeyDecisions()));
            summary.setActionItemsJson(mapper.writeValueAsString(ai.getActionItems()));
            summaryRepository.save(summary);

            return ai;
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate summary: " + e.getMessage(), e);
        }
    }

    @Transactional
    public SummaryDTO regenerateSection(Long meetingId, String section) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new IllegalArgumentException("Meeting not found: " + meetingId));

        Summary existing = summaryRepository.findByMeeting(meeting)
                .orElseThrow(() -> new IllegalStateException("No existing summary to update"));

        try {
            String ragContext = buildRagContext(meetingId);
            SummaryDTO partial = mockEnabled
                    ? mockSummarize(meeting.getContent(), section)
                    : geminiClient.generateSummary(meeting.getContent(), ragContext, section);

            // Merge logic: update only requested section
            List<String> agenda = mapper.readValue(existing.getAgendaJson(), mapper.getTypeFactory().constructCollectionType(List.class, String.class));
            List<String> decisions = mapper.readValue(existing.getKeyDecisionsJson(), mapper.getTypeFactory().constructCollectionType(List.class, String.class));
            List<ActionItem> items = mapper.readValue(existing.getActionItemsJson(), mapper.getTypeFactory().constructCollectionType(List.class, ActionItem.class));

            if ("agenda".equalsIgnoreCase(section)) {
                agenda = partial.getAgenda();
            } else if ("keyDecisions".equalsIgnoreCase(section) || "key_decisions".equalsIgnoreCase(section)) {
                decisions = partial.getKeyDecisions();
            } else if ("actionItems".equalsIgnoreCase(section) || "action_items".equalsIgnoreCase(section)) {
                items = partial.getActionItems();
            } else {
                // if unknown or absent, replace all
                agenda = partial.getAgenda();
                decisions = partial.getKeyDecisions();
                items = partial.getActionItems();
            }

            existing.setAgendaJson(mapper.writeValueAsString(agenda));
            existing.setKeyDecisionsJson(mapper.writeValueAsString(decisions));
            existing.setActionItemsJson(mapper.writeValueAsString(items));
            summaryRepository.save(existing);

            SummaryDTO result = new SummaryDTO();
            result.setAgenda(agenda);
            result.setKeyDecisions(decisions);
            result.setActionItems(items);
            return result;
        } catch (Exception e) {
            throw new RuntimeException("Failed to regenerate section: " + e.getMessage(), e);
        }
    }

    @Transactional
    public SummaryDTO updateSummaryFromUser(Long meetingId, SummaryDTO payload) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new IllegalArgumentException("Meeting not found: " + meetingId));

        Summary existing = summaryRepository.findByMeeting(meeting)
                .orElseGet(() -> {
                    Summary s = new Summary();
                    s.setMeeting(meeting);
                    return s;
                });

        try {
            // Read existing for partial update
            List<String> agenda = existing.getAgendaJson() != null
                    ? mapper.readValue(existing.getAgendaJson(), mapper.getTypeFactory().constructCollectionType(List.class, String.class))
                    : List.of();
            List<String> decisions = existing.getKeyDecisionsJson() != null
                    ? mapper.readValue(existing.getKeyDecisionsJson(), mapper.getTypeFactory().constructCollectionType(List.class, String.class))
                    : List.of();
            List<ActionItem> items = existing.getActionItemsJson() != null
                    ? mapper.readValue(existing.getActionItemsJson(), mapper.getTypeFactory().constructCollectionType(List.class, ActionItem.class))
                    : List.of();

            if (payload.getAgenda() != null) agenda = payload.getAgenda();
            if (payload.getKeyDecisions() != null) decisions = payload.getKeyDecisions();
            if (payload.getActionItems() != null) items = payload.getActionItems();

            existing.setAgendaJson(mapper.writeValueAsString(agenda));
            existing.setKeyDecisionsJson(mapper.writeValueAsString(decisions));
            existing.setActionItemsJson(mapper.writeValueAsString(items));
            summaryRepository.save(existing);

            SummaryDTO res = new SummaryDTO();
            res.setAgenda(agenda);
            res.setKeyDecisions(decisions);
            res.setActionItems(items);
            return res;
        } catch (Exception e) {
            throw new RuntimeException("Failed to update summary: " + e.getMessage(), e);
        }
    }

    // Very lightweight heuristic summarizer for dev/offline use.
    private SummaryDTO mockSummarize(String transcript, String sectionHint) {
        SummaryDTO dto = new SummaryDTO();
        if (transcript == null) transcript = "";

        // Split into sentences/lines
        List<String> lines = java.util.Arrays.stream(transcript.split("[\\r\\n]+"))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
        List<String> sentences = java.util.Arrays.stream(transcript.split("(?<=[.!?])\\s+"))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();

        // Agenda: first 3 sentences or lines
        List<String> agenda = new java.util.ArrayList<>();
        List<String> basis = !sentences.isEmpty() ? sentences : lines;
        for (int i = 0; i < Math.min(3, basis.size()); i++) agenda.add(basis.get(i));
        dto.setAgenda(agenda);

        // Key decisions: lines containing decide/agree/approve/resolve/will
        List<String> decisions = new java.util.ArrayList<>();
        for (String s : basis) {
            String low = s.toLowerCase();
            if (low.contains("decid") || low.contains("agree") || low.contains("approved")
                    || low.contains("approve") || low.contains("resolve") || low.matches(".*\\bwill\\b.*")) {
                decisions.add(s);
            }
            if (decisions.size() >= 5) break;
        }
        if (decisions.isEmpty() && !basis.isEmpty()) {
            decisions.add("No explicit decisions recorded.");
        }
        dto.setKeyDecisions(decisions);

        // Action items: pattern "<Name> to <task> [by <date>]"
        List<ActionItem> items = new java.util.ArrayList<>();
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("(?i)\\b([A-Z][a-z]+)\\b\\s+(?:to|will)\\s+([^\\.\\n]+?)(?:\\s+by\\s+([A-Za-z0-9\\-/:]+))?(?:[\\.\\n]|$)");
        java.util.regex.Matcher m = p.matcher(transcript);
        while (m.find() && items.size() < 10) {
            String owner = m.group(1);
            String task = m.group(2) != null ? m.group(2).trim() : "";
            String due = m.group(3) != null && !m.group(3).isBlank() ? m.group(3).trim() : "Unknown";
            if (!task.isEmpty()) {
                items.add(new ActionItem(owner, task, due));
            }
        }
        if (items.isEmpty()) {
            items.add(new ActionItem("Unknown", "Compile action items from notes", "Unknown"));
        }
        dto.setActionItems(items);

        // If sectionHint provided, we still return full object; caller merges as needed.
        return dto;
    }

    private String buildRagContext(Long currentMeetingId) {
        List<Meeting> recent = meetingRepository.findAll().stream()
                .filter(m -> !m.getId().equals(currentMeetingId))
                .sorted(Comparator.comparing(Meeting::getCreatedAt).reversed())
                .limit(5)
                .collect(Collectors.toList());

        StringBuilder sb = new StringBuilder();
        for (Meeting m : recent) {
            sb.append("- Title: ").append(m.getTitle()).append("\n")
              .append("  Key notes: ").append(safelyClip(m.getContent(), 500)).append("\n\n");
        }
        return sb.toString();
    }

    private String safelyClip(String s, int max) {
        if (s == null) return "";
        if (s.length() <= max) return s;
        return s.substring(0, max) + "...";
    }
}
