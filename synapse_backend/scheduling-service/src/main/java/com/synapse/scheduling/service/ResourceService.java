package com.synapse.scheduling.service;

import com.synapse.scheduling.dto.request.ResourceRequest;
import com.synapse.scheduling.dto.response.ResourceResponse;
import com.synapse.scheduling.entity.Resource;
import com.synapse.scheduling.exception.CustomException;
import com.synapse.scheduling.repository.ResourceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ResourceService {

    private final ResourceRepository resourceRepository;

    public List<ResourceResponse> listResources() {
        return resourceRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public ResourceResponse createResource(ResourceRequest req) {
        Resource resource = Resource.builder()
                .name(req.getName())
                .type(req.getType())
                .quantity(req.getQuantity())
                .status(req.getStatus() != null ? req.getStatus() : "AVAILABLE")
                .build();
        return toResponse(resourceRepository.save(resource));
    }

    @Transactional
    public ResourceResponse updateResource(Long resourceId, ResourceRequest req) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> CustomException.notFound("Resource not found: " + resourceId));
        if (req.getName() != null) resource.setName(req.getName());
        if (req.getType() != null) resource.setType(req.getType());
        if (req.getQuantity() != null) resource.setQuantity(req.getQuantity());
        if (req.getStatus() != null) resource.setStatus(req.getStatus());
        return toResponse(resourceRepository.save(resource));
    }

    private ResourceResponse toResponse(Resource r) {
        return ResourceResponse.builder()
                .id(r.getId())
                .name(r.getName())
                .type(r.getType())
                .quantity(r.getQuantity())
                .status(r.getStatus())
                .build();
    }
}
