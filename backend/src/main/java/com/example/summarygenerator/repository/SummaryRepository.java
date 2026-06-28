package com.example.summarygenerator.repository;

import com.example.summarygenerator.model.Meeting;
import com.example.summarygenerator.model.Summary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SummaryRepository extends JpaRepository<Summary, Long> {
    Optional<Summary> findByMeeting(Meeting meeting);
    Optional<Summary> findByMeetingId(Long meetingId);
}
