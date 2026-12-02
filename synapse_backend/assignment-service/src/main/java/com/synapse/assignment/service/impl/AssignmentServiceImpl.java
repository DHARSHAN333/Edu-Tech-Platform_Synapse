package com.synapse.assignment.service.impl;

import com.synapse.assignment.client.AuditServiceClient;
import com.synapse.assignment.client.CourseServiceClient;
import com.synapse.assignment.client.EnrollmentServiceClient;
import com.synapse.assignment.client.IamServiceClient;
import com.synapse.assignment.client.dto.AuditLogRequest;
import com.synapse.assignment.client.dto.ClientApiResponse;
import com.synapse.assignment.client.dto.CourseDto;
import com.synapse.assignment.client.dto.EnrollmentCheckDto;
import com.synapse.assignment.client.dto.UserDto;
import com.synapse.assignment.dto.request.CreateAssignmentRequest;
import com.synapse.assignment.dto.request.QuestionRequest;
import com.synapse.assignment.dto.request.UpdateAssignmentRequest;
import com.synapse.assignment.dto.response.AssignmentDetailResponse;
import com.synapse.assignment.dto.response.AssignmentResponse;
import com.synapse.assignment.dto.response.QuestionResponse;
import com.synapse.assignment.entity.Assignment;
import com.synapse.assignment.entity.Question;
import com.synapse.assignment.enums.AnswerOption;
import com.synapse.assignment.exception.CustomException;
import com.synapse.assignment.repository.AssignmentRepository;
import com.synapse.assignment.repository.QuestionRepository;
import com.synapse.assignment.service.AssignmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssignmentServiceImpl implements AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final QuestionRepository questionRepository;
    private final CourseServiceClient courseServiceClient;
    private final EnrollmentServiceClient enrollmentServiceClient;
    private final IamServiceClient iamServiceClient;
    private final AuditServiceClient auditServiceClient;

    @Override
    @Transactional
    public AssignmentResponse createAssignment(CreateAssignmentRequest request, UUID instructorId) {
        // 1. Verify instructor exists and is active in IAM — mandatory, no bypass
        verifyUserExists(instructorId);

        // 2. Validate course exists and is active
        ClientApiResponse<CourseDto> courseResponse = courseServiceClient.getCourse(request.getCourseId());
        if (courseResponse == null || !courseResponse.isSuccess() || courseResponse.getData() == null) {
            throw new CustomException("Course not found", HttpStatus.NOT_FOUND);
        }
        CourseDto course = courseResponse.getData();
        if (course.isDeleted() || !course.isActive()) {
            throw new CustomException("Course is not available for assignment creation", HttpStatus.BAD_REQUEST);
        }

        // 3. Validate instructor is enrolled in the course — mandatory, no bypass
        try {
            ClientApiResponse<EnrollmentCheckDto> enrollCheck =
                    enrollmentServiceClient.isEnrolled(instructorId, request.getCourseId());
            if (enrollCheck == null || enrollCheck.getData() == null || !enrollCheck.getData().isEnrolled()) {
                throw new CustomException(
                        "Instructor is not enrolled in this course. Enroll first to create assignments.",
                        HttpStatus.FORBIDDEN);
            }
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to verify instructor enrollment for course {}: {}", request.getCourseId(), e.getMessage());
            throw new CustomException("Unable to verify enrollment — enrollment service unavailable. Please try again.", HttpStatus.SERVICE_UNAVAILABLE);
        }

        Assignment assignment = Assignment.builder()
                .courseId(request.getCourseId())
                .title(request.getTitle())
                .instructions(request.getInstructions())
                .timeLimitMinutes(request.getTimeLimitMinutes())
                .submissionDeadline(request.getSubmissionDeadline())
                .createdBy(instructorId)
                .isActive(true)
                .build();

        Assignment savedAssignment = assignmentRepository.save(assignment);

        if (request.getQuestions() != null) {
            for (QuestionRequest qr : request.getQuestions()) {
                Question question = Question.builder()
                        .assignmentId(savedAssignment.getAssignmentId())
                        .questionText(qr.getQuestionText())
                        .optionA(qr.getOptionA())
                        .optionB(qr.getOptionB())
                        .optionC(qr.getOptionC())
                        .optionD(qr.getOptionD())
                        .correctOption(qr.getCorrectOption())
                        .sequenceNumber(qr.getSequenceNumber())
                        .createdAt(LocalDateTime.now())
                        .build();
                questionRepository.save(question);
            }
        }

        int questionCount = request.getQuestions() != null ? request.getQuestions().size() : 0;

        try {
            auditServiceClient.createLog(AuditLogRequest.builder()
                    .actorId(instructorId)
                    .actorRole("INSTRUCTOR")
                    .action("ASSIGNMENT_CREATED")
                    .resourceType("ASSIGNMENT")
                    .resourceId(savedAssignment.getAssignmentId().toString())
                    .serviceName("assignment-service")
                    .additionalData("courseId=" + request.getCourseId() + ", questions=" + questionCount)
                    .build());
        } catch (Exception e) {
            log.warn("Failed to create audit log for ASSIGNMENT_CREATED: {}", e.getMessage());
        }

        return mapToAssignmentResponse(savedAssignment, questionCount);
    }

    @Override
    @Transactional
    public AssignmentResponse createAssignmentWithExcel(UUID courseId, String title, String instructions,
                                                         int timeLimitMinutes, LocalDateTime submissionDeadline,
                                                         UUID instructorId, MultipartFile excelFile) {
        // 1. Verify instructor exists and is active in IAM — mandatory, no bypass
        verifyUserExists(instructorId);

        // 2. Validate course
        ClientApiResponse<CourseDto> courseResponse = courseServiceClient.getCourse(courseId);
        if (courseResponse == null || !courseResponse.isSuccess() || courseResponse.getData() == null) {
            throw new CustomException("Course not found", HttpStatus.NOT_FOUND);
        }
        CourseDto course = courseResponse.getData();
        if (course.isDeleted() || !course.isActive()) {
            throw new CustomException("Course is not available for assignment creation", HttpStatus.BAD_REQUEST);
        }

        // 3. Validate instructor enrollment — mandatory, no bypass
        try {
            ClientApiResponse<EnrollmentCheckDto> enrollCheck =
                    enrollmentServiceClient.isEnrolled(instructorId, courseId);
            if (enrollCheck == null || enrollCheck.getData() == null || !enrollCheck.getData().isEnrolled()) {
                throw new CustomException(
                        "Instructor is not enrolled in this course. Enroll first to create assignments.",
                        HttpStatus.FORBIDDEN);
            }
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to verify instructor enrollment for course {}: {}", courseId, e.getMessage());
            throw new CustomException("Unable to verify enrollment — enrollment service unavailable. Please try again.", HttpStatus.SERVICE_UNAVAILABLE);
        }

        // 4. Parse Excel
        List<QuestionRequest> questions = parseExcelQuestions(excelFile);
        if (questions.isEmpty()) {
            throw new CustomException("Excel file has no valid question rows", HttpStatus.BAD_REQUEST);
        }

        // 5. Create assignment
        Assignment assignment = Assignment.builder()
                .courseId(courseId)
                .title(title)
                .instructions(instructions)
                .timeLimitMinutes(timeLimitMinutes)
                .submissionDeadline(submissionDeadline)
                .createdBy(instructorId)
                .isActive(true)
                .build();
        Assignment savedAssignment = assignmentRepository.save(assignment);

        // 6. Save questions
        for (QuestionRequest qr : questions) {
            Question question = Question.builder()
                    .assignmentId(savedAssignment.getAssignmentId())
                    .questionText(qr.getQuestionText())
                    .optionA(qr.getOptionA())
                    .optionB(qr.getOptionB())
                    .optionC(qr.getOptionC())
                    .optionD(qr.getOptionD())
                    .correctOption(qr.getCorrectOption())
                    .sequenceNumber(qr.getSequenceNumber())
                    .createdAt(LocalDateTime.now())
                    .build();
            questionRepository.save(question);
        }

        try {
            auditServiceClient.createLog(AuditLogRequest.builder()
                    .actorId(instructorId)
                    .actorRole("INSTRUCTOR")
                    .action("ASSIGNMENT_CREATED")
                    .resourceType("ASSIGNMENT")
                    .resourceId(savedAssignment.getAssignmentId().toString())
                    .serviceName("assignment-service")
                    .additionalData("courseId=" + courseId + ", questions=" + questions.size() + ", source=excel")
                    .build());
        } catch (Exception e) {
            log.warn("Failed to create audit log for ASSIGNMENT_CREATED (excel): {}", e.getMessage());
        }

        return mapToAssignmentResponse(savedAssignment, questions.size());
    }

    @Override
    public List<AssignmentResponse> getAssignmentsByCourse(UUID courseId, UUID requestingUserId) {
        // Verify the requesting user is enrolled in this course — mandatory, no bypass
        try {
            ClientApiResponse<EnrollmentCheckDto> enrollCheck =
                    enrollmentServiceClient.isEnrolled(requestingUserId, courseId);
            if (enrollCheck == null || enrollCheck.getData() == null || !enrollCheck.getData().isEnrolled()) {
                throw new CustomException(
                        "You must be enrolled in this course to view its assignments.",
                        HttpStatus.FORBIDDEN);
            }
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to verify enrollment for getAssignmentsByCourse, courseId={}: {}", courseId, e.getMessage());
            throw new CustomException("Unable to verify enrollment — enrollment service unavailable. Please try again.", HttpStatus.SERVICE_UNAVAILABLE);
        }

        List<Assignment> assignments = assignmentRepository.findByCourseIdAndDeletedFalse(courseId);
        return assignments.stream()
                .map(a -> {
                    int count = questionRepository.findByAssignmentIdOrderBySequenceNumber(a.getAssignmentId()).size();
                    return mapToAssignmentResponse(a, count);
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<AssignmentResponse> getAssignmentsByCourseForSupervisor(UUID courseId) {
        List<Assignment> assignments = assignmentRepository.findByCourseIdAndDeletedFalse(courseId);
        return assignments.stream()
                .map(a -> {
                    int count = questionRepository.findByAssignmentIdOrderBySequenceNumber(a.getAssignmentId()).size();
                    return mapToAssignmentResponse(a, count);
                })
                .collect(Collectors.toList());
    }

    @Override
    public AssignmentDetailResponse getAssignmentForStudent(UUID assignmentId, UUID requestingUserId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new CustomException("Assignment not found", HttpStatus.NOT_FOUND));

        if (assignment.isDeleted()) {
            throw new CustomException("Assignment not found", HttpStatus.NOT_FOUND);
        }

        // Verify the requesting user is enrolled in this course — mandatory, no bypass
        try {
            ClientApiResponse<EnrollmentCheckDto> enrollCheck =
                    enrollmentServiceClient.isEnrolled(requestingUserId, assignment.getCourseId());
            if (enrollCheck == null || enrollCheck.getData() == null || !enrollCheck.getData().isEnrolled()) {
                throw new CustomException(
                        "You must be enrolled in this course to access this assignment.",
                        HttpStatus.FORBIDDEN);
            }
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to verify enrollment for assignmentId={}: {}", assignmentId, e.getMessage());
            throw new CustomException("Unable to verify enrollment — enrollment service unavailable. Please try again.", HttpStatus.SERVICE_UNAVAILABLE);
        }

        List<Question> questions = questionRepository.findByAssignmentIdOrderBySequenceNumber(assignmentId);

        List<QuestionResponse> questionResponses = questions.stream()
                .map(this::mapToQuestionResponseForStudent)
                .collect(Collectors.toList());

        return AssignmentDetailResponse.builder()
                .assignmentId(assignment.getAssignmentId())
                .courseId(assignment.getCourseId())
                .title(assignment.getTitle())
                .instructions(assignment.getInstructions())
                .timeLimitMinutes(assignment.getTimeLimitMinutes())
                .submissionDeadline(assignment.getSubmissionDeadline())
                .createdBy(assignment.getCreatedBy())
                .isActive(assignment.isActive())
                .questionCount(questions.size())
                .questions(questionResponses)
                .build();
    }

    @Override
    @Transactional
    public AssignmentResponse updateAssignment(UUID assignmentId, UpdateAssignmentRequest request, UUID instructorId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new CustomException("Assignment not found", HttpStatus.NOT_FOUND));

        if (assignment.isDeleted()) {
            throw new CustomException("Assignment not found", HttpStatus.NOT_FOUND);
        }

        if (!assignment.getCreatedBy().equals(instructorId)) {
            throw new CustomException("You can only update assignments you created", HttpStatus.FORBIDDEN);
        }

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            assignment.setTitle(request.getTitle());
        }
        if (request.getInstructions() != null) {
            assignment.setInstructions(request.getInstructions());
        }
        if (request.getTimeLimitMinutes() != null) {
            assignment.setTimeLimitMinutes(request.getTimeLimitMinutes());
        }
        if (request.getSubmissionDeadline() != null) {
            assignment.setSubmissionDeadline(request.getSubmissionDeadline());
        }

        assignment = assignmentRepository.save(assignment);
        int questionCount = questionRepository.findByAssignmentIdOrderBySequenceNumber(assignmentId).size();
        return mapToAssignmentResponse(assignment, questionCount);
    }

    @Override
    @Transactional
    public void deleteAssignment(UUID assignmentId, UUID instructorId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new CustomException("Assignment not found", HttpStatus.NOT_FOUND));

        if (assignment.isDeleted()) {
            throw new CustomException("Assignment not found", HttpStatus.NOT_FOUND);
        }

        if (!assignment.getCreatedBy().equals(instructorId)) {
            throw new CustomException("You can only delete assignments you created", HttpStatus.FORBIDDEN);
        }

        assignment.setDeleted(true);
        assignment.setActive(false);
        assignmentRepository.save(assignment);

        try {
            auditServiceClient.createLog(AuditLogRequest.builder()
                    .actorId(instructorId)
                    .actorRole("INSTRUCTOR")
                    .action("ASSIGNMENT_DELETED")
                    .resourceType("ASSIGNMENT")
                    .resourceId(assignmentId.toString())
                    .serviceName("assignment-service")
                    .build());
        } catch (Exception e) {
            log.warn("Failed to create audit log for ASSIGNMENT_DELETED: {}", e.getMessage());
        }
    }

    @Override
    @Transactional
    public void deactivateAssignment(UUID assignmentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new CustomException("Assignment not found", HttpStatus.NOT_FOUND));
        assignment.setActive(false);
        assignmentRepository.save(assignment);
    }

    @Override
    public long getTotalAssignmentCount() {
        return assignmentRepository.countByDeletedFalse();
    }

    private void verifyUserExists(UUID userId) {
        try {
            ClientApiResponse<UserDto> userResp = iamServiceClient.getUser(userId);
            if (userResp == null || !userResp.isSuccess() || userResp.getData() == null) {
                throw new CustomException("User not found in the system", HttpStatus.NOT_FOUND);
            }
            if (!userResp.getData().isActive()) {
                throw new CustomException("User account is deactivated", HttpStatus.FORBIDDEN);
            }
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to verify user existence in IAM service for userId {}: {}", userId, e.getMessage());
            throw new CustomException("Unable to verify user — IAM service unavailable. Please try again.", HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    // Routes to the correct parser based on the uploaded file type. The UI accepts both
    // Excel (.xlsx) and CSV — POI's XSSFWorkbook only reads OOXML, so CSV is parsed separately.
    private List<QuestionRequest> parseExcelQuestions(MultipartFile file) {
        String filename = file.getOriginalFilename();
        String contentType = file.getContentType();
        boolean isCsv = (filename != null && filename.toLowerCase().endsWith(".csv"))
                || (contentType != null && contentType.toLowerCase().contains("csv"));
        return isCsv ? parseCsvQuestions(file) : parseXlsxQuestions(file);
    }

    private List<QuestionRequest> parseXlsxQuestions(MultipartFile file) {
        List<QuestionRequest> questions = new ArrayList<>();
        try (InputStream is = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {

            Sheet sheet = workbook.getSheetAt(0);
            // Expected columns: questionText | optionA | optionB | optionC | optionD | correctOption (A/B/C/D)
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                QuestionRequest qr = buildQuestion(
                        getCellString(row, 0), getCellString(row, 1), getCellString(row, 2),
                        getCellString(row, 3), getCellString(row, 4), getCellString(row, 5),
                        i + 1, questions.size());
                if (qr != null) questions.add(qr);
            }
        } catch (Exception e) {
            throw new CustomException("Failed to parse Excel file: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        }
        return questions;
    }

    private List<QuestionRequest> parseCsvQuestions(MultipartFile file) {
        List<QuestionRequest> questions = new ArrayList<>();
        // Expected columns: questionText | optionA | optionB | optionC | optionD | correctOption (A/B/C/D)
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int rowNum = 0;
            while ((line = reader.readLine()) != null) {
                rowNum++;
                if (rowNum == 1) continue;        // header row
                if (line.isBlank()) continue;

                String[] cells = parseCsvLine(line);
                QuestionRequest qr = buildQuestion(
                        csvCell(cells, 0), csvCell(cells, 1), csvCell(cells, 2),
                        csvCell(cells, 3), csvCell(cells, 4), csvCell(cells, 5),
                        rowNum, questions.size());
                if (qr != null) questions.add(qr);
            }
        } catch (Exception e) {
            throw new CustomException("Failed to parse CSV file: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        }
        return questions;
    }

    // Shared row-to-question mapping. Returns null for blank/invalid rows (which are skipped).
    private QuestionRequest buildQuestion(String questionText, String optionA, String optionB,
                                          String optionC, String optionD, String correctStr,
                                          int rowNum, int existingCount) {
        if (questionText == null || questionText.isBlank()) return null;

        if (correctStr == null || correctStr.isBlank()) {
            log.warn("Row {}: missing correctOption, skipping", rowNum);
            return null;
        }
        AnswerOption correctOption;
        try {
            correctOption = AnswerOption.valueOf(correctStr.trim().toUpperCase());
        } catch (Exception e) {
            log.warn("Row {}: invalid correctOption '{}', skipping", rowNum, correctStr);
            return null;
        }

        QuestionRequest qr = new QuestionRequest();
        qr.setQuestionText(questionText);
        qr.setOptionA(optionA);
        qr.setOptionB(optionB);
        qr.setOptionC(optionC);
        qr.setOptionD(optionD);
        qr.setCorrectOption(correctOption);
        qr.setSequenceNumber(existingCount + 1);
        return qr;
    }

    // Minimal RFC-4180-style CSV line parser: handles quoted fields, escaped quotes ("") and commas inside quotes.
    private String[] parseCsvLine(String line) {
        // Strip a UTF-8 BOM if present on the first field.
        if (!line.isEmpty() && line.charAt(0) == '﻿') {
            line = line.substring(1);
        }
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { sb.append('"'); i++; }
                    else inQuotes = false;
                } else {
                    sb.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                out.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        out.add(sb.toString());
        return out.toArray(new String[0]);
    }

    private String csvCell(String[] cells, int col) {
        if (col >= cells.length) return null;
        String v = cells[col].trim();
        return v.isEmpty() ? null : v;
    }

    private String getCellString(Row row, int col) {
        Cell cell = row.getCell(col);
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            default -> null;
        };
    }

    private AssignmentResponse mapToAssignmentResponse(Assignment assignment, int questionCount) {
        return AssignmentResponse.builder()
                .assignmentId(assignment.getAssignmentId())
                .courseId(assignment.getCourseId())
                .title(assignment.getTitle())
                .instructions(assignment.getInstructions())
                .timeLimitMinutes(assignment.getTimeLimitMinutes())
                .submissionDeadline(assignment.getSubmissionDeadline())
                .createdBy(assignment.getCreatedBy())
                .isActive(assignment.isActive())
                .questionCount(questionCount)
                .build();
    }

    // Student view — correctOption is NOT included
    private QuestionResponse mapToQuestionResponseForStudent(Question question) {
        return QuestionResponse.builder()
                .questionId(question.getQuestionId())
                .questionText(question.getQuestionText())
                .optionA(question.getOptionA())
                .optionB(question.getOptionB())
                .optionC(question.getOptionC())
                .optionD(question.getOptionD())
                .sequenceNumber(question.getSequenceNumber())
                .build();
    }
}
