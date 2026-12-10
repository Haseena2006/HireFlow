package com.hireflow.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "interview_feedback")
public class InterviewFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "interview_id", nullable = false, unique = true)
    private Interview interview;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "interviewer_id", nullable = false)
    private User interviewer;

    @Column(name = "technical_rating", nullable = false)
    private int technicalRating;

    @Column(name = "communication_rating", nullable = false)
    private int communicationRating;

    @Column(name = "problem_solving_rating", nullable = false)
    private int problemSolvingRating;

    @Column(name = "overall_rating", nullable = false)
    private int overallRating;

    @Column(columnDefinition = "text")
    private String strengths;

    @Column(columnDefinition = "text")
    private String improvements;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Recommendation recommendation;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;
}
