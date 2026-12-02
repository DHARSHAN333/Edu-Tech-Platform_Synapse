package com.synapse.exam.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "exams")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Exam extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "course_id")
    private String courseId;

    @Column(name = "instructor_id")
    private String instructorId;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "total_marks")
    private Integer totalMarks;

    @Column(name = "passing_marks")
    private Integer passingMarks;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "allowed_attempts")
    private Integer allowedAttempts = 1;

    @Column(name = "randomize_questions")
    private boolean randomizeQuestions;
}
