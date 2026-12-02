package com.synapse.exam.controller;

import com.synapse.exam.dto.request.ProctorSessionRequest;
import com.synapse.exam.dto.request.ProctorStudentRequest;
import com.synapse.exam.dto.response.ApiResponse;
import com.synapse.exam.entity.ProctorSession;
import com.synapse.exam.entity.ProctorSessionStudent;
import com.synapse.exam.service.ProctorService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/exams/proctor-sessions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ProctorSessionController {

    private final ProctorService proctorService;

    @PostMapping
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ProctorSession>> openSession(@Valid @RequestBody ProctorSessionRequest req) {
        ProctorSession session = proctorService.openSession(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Proctor session opened", session));
    }

    @GetMapping("/{sessionId}")
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ProctorSession>> getSession(@PathVariable Long sessionId) {
        return ResponseEntity.ok(ApiResponse.success(proctorService.getSession(sessionId)));
    }

    @PostMapping("/{sessionId}/students")
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ProctorSessionStudent>> addStudent(@PathVariable Long sessionId,
                                                                         @RequestBody ProctorStudentRequest req) {
        ProctorSessionStudent student = proctorService.addStudent(sessionId, req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Student added to session", student));
    }

    @PostMapping("/{sessionId}/close")
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ProctorSession>> closeSession(@PathVariable Long sessionId) {
        return ResponseEntity.ok(ApiResponse.success("Proctor session closed",
                proctorService.closeSession(sessionId)));
    }
}
