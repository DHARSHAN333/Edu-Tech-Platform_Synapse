package com.synapse.exam.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "exam_questions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamQuestion extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id")
    private Exam exam;

    @Column(name = "question_text", columnDefinition = "TEXT")
    private String questionText;

    @Column(name = "marks")
    private Integer marks;

    @Column(name = "sequence_number")
    private Integer sequenceNumber;

    @Column(name = "question_type")
    private String questionType;
}
