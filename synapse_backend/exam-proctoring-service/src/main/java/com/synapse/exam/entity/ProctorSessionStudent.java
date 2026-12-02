package com.synapse.exam.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "proctor_session_students")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProctorSessionStudent extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proctor_session_id")
    private ProctorSession proctorSession;

    @Column(name = "student_id")
    private String studentId;

    @Column(name = "attempt_id")
    private Long attemptId;

    @Column(name = "flagged")
    private boolean flagged;

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;
}
