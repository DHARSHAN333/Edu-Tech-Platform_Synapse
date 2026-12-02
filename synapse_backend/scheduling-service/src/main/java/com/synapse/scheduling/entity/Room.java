package com.synapse.scheduling.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "rooms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Room extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "code", unique = true)
    private String code;

    @Column(name = "capacity")
    private Integer capacity;

    @Column(name = "building")
    private String building;

    @Column(name = "resources_available")
    private String resourcesAvailable;

    @Column(name = "status")
    private String status;
}
