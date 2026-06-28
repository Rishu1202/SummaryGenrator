package com.example.summarygenerator.repository;

import com.example.summarygenerator.model.Meeting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeetingRepository extends JpaRepository<Meeting, Long> {
}
