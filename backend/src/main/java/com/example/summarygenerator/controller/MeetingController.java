package com.example.summarygenerator.controller;

import com.example.summarygenerator.dto.CreateMeetingRequest;
import com.example.summarygenerator.dto.MeetingResponse;
import com.example.summarygenerator.dto.SummaryDTO;
import com.example.summarygenerator.dto.SummaryUpdateRequest;
import com.example.summarygenerator.model.Meeting;
import com.example.summarygenerator.model.Summary;
import com.example.summarygenerator.repository.MeetingRepository;
import com.example.summarygenerator.repository.SummaryRepository;
import com.example.summarygenerator.service.SummarizationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/meetings")
public class MeetingController {

    private final MeetingRepository meetingRepository;
    private final SummaryRepository summaryRepository;
    private final SummarizationService summarizationService;
    private final ObjectMapper mapper = new ObjectMapper();

    public MeetingController(MeetingRepository meetingRepository, SummaryRepository summaryRepository, SummarizationService summarizationService) {
        this.meetingRepository = meetingRepository;
        this.summaryRepository = summaryRepository;
        this.summarizationService = summarizationService;
    }

    @PostMapping
    public ResponseEntity<MeetingResponse> createMeeting(@Valid @RequestBody CreateMeetingRequest req) {
        Meeting m = new Meeting();
        m.setTitle(req.getTitle());
        m.setContent(req.getContent());
        if (req.getMeetingDate() != null && !req.getMeetingDate().isBlank()) {
            m.setMeetingDate(LocalDateTime.parse(req.getMeetingDate()));
        }
        Meeting saved = meetingRepository.save(m);

        SummaryDTO summary = summarizationService.summarizeMeeting(saved, Boolean.TRUE.equals(req.getUsePast()));

        MeetingResponse resp = toResponse(saved, summary);
        return ResponseEntity.ok(resp);
    }

    @GetMapping
    public ResponseEntity<List<MeetingResponse>> listMeetings() {
        List<MeetingResponse> list = meetingRepository.findAll().stream()
                .map(m -> toResponse(m, getSummaryForMeeting(m).orElse(null)))
                .toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    public ResponseEntity<MeetingResponse> getMeeting(@PathVariable Long id) {
        Meeting m = meetingRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Meeting not found"));
        MeetingResponse resp = toResponse(m, getSummaryForMeeting(m).orElse(null));
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/{id}/summarize")
    public ResponseEntity<SummaryDTO> regenerate(@PathVariable Long id,
                                                 @RequestParam(value = "section", required = false) String section) {
        SummaryDTO res = summarizationService.regenerateSection(id, section);
        return ResponseEntity.ok(res);
    }

    @PutMapping("/{id}/summary")
    public ResponseEntity<SummaryDTO> updateSummary(@PathVariable Long id,
                                                    @RequestBody SummaryUpdateRequest req) {
        SummaryDTO payload = new SummaryDTO();
        payload.setAgenda(req.getAgenda());
        payload.setKeyDecisions(req.getKeyDecisions());
        payload.setActionItems(req.getActionItems());
        SummaryDTO res = summarizationService.updateSummaryFromUser(id, payload);
        return ResponseEntity.ok(res);
    }

    private Optional<SummaryDTO> getSummaryForMeeting(Meeting m) {
        try {
            Optional<Summary> sOpt = summaryRepository.findByMeeting(m);
            if (sOpt.isEmpty()) return Optional.empty();
            Summary s = sOpt.get();
            SummaryDTO dto = new SummaryDTO();
            dto.setAgenda(mapper.readValue(s.getAgendaJson(), mapper.getTypeFactory().constructCollectionType(List.class, String.class)));
            dto.setKeyDecisions(mapper.readValue(s.getKeyDecisionsJson(), mapper.getTypeFactory().constructCollectionType(List.class, String.class)));
            dto.setActionItems(mapper.readValue(s.getActionItemsJson(), mapper.getTypeFactory().constructCollectionType(List.class, com.example.summarygenerator.dto.ActionItem.class)));
            return Optional.of(dto);
        } catch (Exception e) {
            throw new RuntimeException("Failed to read summary JSON", e);
        }
    }

    private MeetingResponse toResponse(Meeting m, SummaryDTO summary) {
        MeetingResponse resp = new MeetingResponse();
        resp.setId(m.getId());
        resp.setTitle(m.getTitle());
        resp.setContent(m.getContent());
        resp.setMeetingDate(m.getMeetingDate());
        resp.setCreatedAt(m.getCreatedAt());
        resp.setSummary(summary);
        return resp;
    }

}
