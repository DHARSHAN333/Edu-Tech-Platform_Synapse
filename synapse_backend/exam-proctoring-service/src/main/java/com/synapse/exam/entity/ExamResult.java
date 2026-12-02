package com.synapse.exam.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "exam_results")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamResult extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id")
    private Exam exam;

    @Column(name = "student_id")
    private String studentId;

    @Column(name = "attempt_id")
    private Long attemptId;

    @Column(name = "score")
    private Double score;

    @Column(name = "grade")
    private String grade;

    @Column(name = "published")
    private boolean published;

    @Column(name = "finalized")
    private boolean finalized;
}
