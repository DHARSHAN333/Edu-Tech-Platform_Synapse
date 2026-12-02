package com.synapse.exam.controller;

import com.synapse.exam.dto.request.AppealRequest;
import com.synapse.exam.dto.request.AppealResolveRequest;
import com.synapse.exam.dto.response.ApiResponse;
import com.synapse.exam.entity.ExamAppeal;
import com.synapse.exam.service.AppealService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/exams/appeals")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AppealController {

    private final AppealService appealService;

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ExamAppeal>> createAppeal(@Valid @RequestBody AppealRequest req) {
        ExamAppeal appeal = appealService.createAppeal(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Appeal created", appeal));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<List<ExamAppeal>>> listAppeals() {
        return ResponseEntity.ok(ApiResponse.success(appealService.listAppeals()));
    }

    @PostMapping("/{appealId}/resolve")
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ExamAppeal>> resolveAppeal(@PathVariable Long appealId,
                                                                 @RequestBody(required = false) AppealResolveRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Appeal resolved",
                appealService.resolveAppeal(appealId, req)));
    }
}
