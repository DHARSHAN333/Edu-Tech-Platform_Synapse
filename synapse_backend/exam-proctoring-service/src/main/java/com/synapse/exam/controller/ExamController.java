package com.synapse.exam.controller;

import com.synapse.exam.dto.request.*;
import com.synapse.exam.dto.response.ApiResponse;
import com.synapse.exam.dto.response.QuestionResponse;
import com.synapse.exam.dto.response.ResultResponse;
import com.synapse.exam.entity.*;
import com.synapse.exam.service.ExamService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/exams/exams")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ExamController {

    private final ExamService examService;

    @PostMapping
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<Exam>> createExam(@Valid @RequestBody ExamRequest req) {
        Exam exam = examService.createExam(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Exam created", exam));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<List<Exam>>> listExams() {
        return ResponseEntity.ok(ApiResponse.success(examService.listExams()));
    }

    @GetMapping("/{examId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Exam>> getExam(@PathVariable Long examId) {
        return ResponseEntity.ok(ApiResponse.success(examService.getExam(examId)));
    }

    @PutMapping("/{examId}")
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<Exam>> updateExam(@PathVariable Long examId,
                                                        @Valid @RequestBody ExamRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Exam updated", examService.updateExam(examId, req)));
    }

    @PostMapping("/{examId}/publish")
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<Exam>> publishExam(@PathVariable Long examId) {
        return ResponseEntity.ok(ApiResponse.success("Exam published", examService.publishExam(examId)));
    }

    @PostMapping("/{examId}/assign-instructor")
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<Exam>> assignInstructor(@PathVariable Long examId,
                                                              @Valid @RequestBody AssignInstructorRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Instructor assigned",
                examService.assignInstructor(examId, req.getInstructorId())));
    }

    @PostMapping("/{examId}/questions")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ExamQuestion>> addQuestion(@PathVariable Long examId,
                                                                 @Valid @RequestBody QuestionRequest req) {
        ExamQuestion question = examService.addQuestion(examId, req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Question added", question));
    }

    @GetMapping("/{examId}/questions")
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<List<QuestionResponse>>> listQuestions(@PathVariable Long examId,
                                                                             Authentication authentication) {
        boolean includeCorrect = authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> a.equals("ROLE_INSTRUCTOR") || a.equals("ROLE_EXAM_COORDINATOR")
                        || a.equals("ROLE_COORDINATOR") || a.equals("ROLE_ADMIN"));
        return ResponseEntity.ok(ApiResponse.success(examService.listQuestions(examId, includeCorrect)));
    }

    @DeleteMapping("/{examId}/questions/{questionId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteQuestion(@PathVariable Long examId,
                                                            @PathVariable Long questionId) {
        examService.deleteQuestion(examId, questionId);
        return ResponseEntity.ok(ApiResponse.success("Question deleted", null));
    }

    @PostMapping(value = "/{examId}/questions/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('INSTRUCTOR','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<Integer>> importQuestions(@PathVariable Long examId,
                                                                @RequestParam("file") MultipartFile file) {
        int count = examService.importQuestions(examId, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(count + " question(s) imported", count));
    }

    @GetMapping("/questions/template")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<byte[]> downloadTemplate() {
        byte[] body = examService.buildTemplate();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"mcq-import-template.xlsx\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(body);
    }

    @PostMapping("/{examId}/windows")
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ExamWindow>> createWindow(@PathVariable Long examId,
                                                                @Valid @RequestBody WindowRequest req) {
        ExamWindow window = examService.createWindow(examId, req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Window created", window));
    }

    @GetMapping("/{examId}/windows")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<ExamWindow>>> listWindows(@PathVariable Long examId) {
        return ResponseEntity.ok(ApiResponse.success(examService.listWindows(examId)));
    }

    @PostMapping("/{examId}/windows/{windowId}/open")
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ExamWindow>> openWindow(@PathVariable Long examId,
                                                              @PathVariable Long windowId) {
        return ResponseEntity.ok(ApiResponse.success("Window opened", examService.openWindow(examId, windowId)));
    }

    @PostMapping("/{examId}/windows/{windowId}/close")
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ExamWindow>> closeWindow(@PathVariable Long examId,
                                                               @PathVariable Long windowId) {
        return ResponseEntity.ok(ApiResponse.success("Window closed", examService.closeWindow(examId, windowId)));
    }

    @PostMapping("/{examId}/registrations")
    @PreAuthorize("hasAnyRole('STUDENT','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ExamRegistration>> register(@PathVariable Long examId,
                                                                  @RequestBody(required = false) RegistrationRequest req) {
        ExamRegistration reg = examService.register(examId, req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Registered", reg));
    }

    @PostMapping("/{examId}/attempts")
    @PreAuthorize("hasAnyRole('STUDENT','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ExamAttempt>> startAttempt(@PathVariable Long examId) {
        ExamAttempt attempt = examService.startAttempt(examId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Attempt started", attempt));
    }

    @PostMapping("/{examId}/attempts/{attemptId}/submit")
    @PreAuthorize("hasAnyRole('STUDENT','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ExamAttempt>> submitAttempt(@PathVariable Long examId,
                                                                  @PathVariable Long attemptId,
                                                                  @RequestBody(required = false) AttemptSubmitRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Attempt submitted",
                examService.submitAttempt(examId, attemptId, req)));
    }

    @PostMapping("/{examId}/results/publish")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<List<ResultResponse>>> publishResults(@PathVariable Long examId) {
        return ResponseEntity.ok(ApiResponse.success("Results published", examService.publishResults(examId)));
    }

    @GetMapping("/results/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<ResultResponse>>> listMyResults() {
        return ResponseEntity.ok(ApiResponse.success(examService.listMyResults()));
    }

    @GetMapping("/{examId}/results")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<List<ResultResponse>>> listResults(@PathVariable Long examId) {
        return ResponseEntity.ok(ApiResponse.success(examService.listResults(examId)));
    }

    @PostMapping("/{examId}/results/{resultId}/finalize")
    @PreAuthorize("hasAnyRole('EXAM_COORDINATOR','COORDINATOR','ADMIN')")
    public ResponseEntity<ApiResponse<ExamResult>> finalizeResult(@PathVariable Long examId,
                                                                  @PathVariable Long resultId) {
        return ResponseEntity.ok(ApiResponse.success("Result finalized",
                examService.finalizeResult(examId, resultId)));
    }
}
