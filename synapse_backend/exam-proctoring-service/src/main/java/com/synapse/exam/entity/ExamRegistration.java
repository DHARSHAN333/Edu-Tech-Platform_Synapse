package com.synapse.exam.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "exam_registrations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamRegistration extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id")
    private Exam exam;

    @Column(name = "student_id")
    private String studentId;

    @Column(name = "status")
    private String status;
}
