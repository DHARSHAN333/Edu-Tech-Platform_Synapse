package com.synapse.scheduling.repository;

import com.synapse.scheduling.entity.Resource;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResourceRepository extends JpaRepository<Resource, Long> {
}
