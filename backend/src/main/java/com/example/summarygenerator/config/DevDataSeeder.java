package com.example.summarygenerator.config;

import com.example.summarygenerator.dto.ActionItem;
import com.example.summarygenerator.model.Meeting;
import com.example.summarygenerator.model.Summary;
import com.example.summarygenerator.repository.MeetingRepository;
import com.example.summarygenerator.repository.SummaryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {

    private final MeetingRepository meetingRepository;
    private final SummaryRepository summaryRepository;
    private final ObjectMapper mapper = new ObjectMapper();

    public DevDataSeeder(MeetingRepository meetingRepository, SummaryRepository summaryRepository) {
        this.meetingRepository = meetingRepository;
        this.summaryRepository = summaryRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        if (meetingRepository.count() > 0) {
            return;
        }

        // Create a sample meeting
        Meeting m = new Meeting();
        m.setTitle("Sprint Planning - Sample");
        m.setContent("""
                Attendees discussed priorities for the next sprint. 
                We will focus on bug fixes, performance, and a minimal AI summary feature.
                """.trim());
        m.setMeetingDate(LocalDateTime.now().plusDays(1));
        Meeting saved = meetingRepository.save(m);

        // Create a sample summary (pre-populated JSON strings)
        Summary s = new Summary();
        s.setMeeting(saved);

        List<String> agenda = List.of(
                "Review previous sprint outcomes",
                "Prioritize backlog items",
                "Define sprint goals and owners"
        );
        List<String> decisions = List.of(
                "Ship performance fixes by end of week",
                "Defer analytics dashboard to next sprint"
        );
        List<ActionItem> items = List.of(
                new ActionItem("Alice", "Prepare release notes", "2026-07-01"),
                new ActionItem("Bob", "Optimize DB queries in reports", "Unknown"),
                new ActionItem("Priya", "Draft sprint goal doc", "2026-06-30")
        );

        s.setAgendaJson(mapper.writeValueAsString(agenda));
        s.setKeyDecisionsJson(mapper.writeValueAsString(decisions));
        s.setActionItemsJson(mapper.writeValueAsString(items));

        summaryRepository.save(s);
    }
}
