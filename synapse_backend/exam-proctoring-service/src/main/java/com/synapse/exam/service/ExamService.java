package com.synapse.exam.service;

import com.synapse.exam.dto.request.*;
import com.synapse.exam.dto.response.QuestionResponse;
import com.synapse.exam.dto.response.ResultResponse;
import com.synapse.exam.entity.*;
import com.synapse.exam.exception.CustomException;
import com.synapse.exam.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class ExamService {

    private final ExamRepository examRepository;
    private final ExamQuestionRepository questionRepository;
    private final ExamQuestionOptionRepository optionRepository;
    private final ExamWindowRepository windowRepository;
    private final ExamRegistrationRepository registrationRepository;
    private final ExamAttemptRepository attemptRepository;
    private final ExamAttemptAnswerRepository attemptAnswerRepository;
    private final ExamResultRepository resultRepository;

    private String currentActor() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "system";
    }

    /**
     * Question/result authoring guard. Coordinators and admins always pass;
     * an instructor only passes for the exam they are assigned to.
     */
    private void assertCanAuthor(Exam exam) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            throw CustomException.forbidden("Not authorized");
        }
        List<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());
        boolean privileged = roles.contains("ROLE_ADMIN")
                || roles.contains("ROLE_COORDINATOR")
                || roles.contains("ROLE_EXAM_COORDINATOR");
        if (privileged) {
            return;
        }
        if (roles.contains("ROLE_INSTRUCTOR")
                && auth.getName() != null
                && auth.getName().equals(exam.getInstructorId())) {
            return;
        }
        throw CustomException.forbidden("You are not assigned to this exam");
    }

    // ---------- Exam lifecycle ----------

    @Transactional
    public Exam createExam(ExamRequest req) {
        Exam exam = Exam.builder()
                .title(req.getTitle())
                .description(req.getDescription())
                .courseId(req.getCourseId())
                .status("DRAFT")
                .totalMarks(req.getTotalMarks())
                .passingMarks(req.getPassingMarks())
                .durationMinutes(req.getDurationMinutes())
                .allowedAttempts(req.getAllowedAttempts() != null ? req.getAllowedAttempts() : 1)
                .randomizeQuestions(req.isRandomizeQuestions())
                .build();
        return examRepository.save(exam);
    }

    public List<Exam> listExams() {
        return examRepository.findAll();
    }

    public Exam getExam(Long examId) {
        return examRepository.findById(examId)
                .orElseThrow(() -> CustomException.notFound("Exam not found: " + examId));
    }

    @Transactional
    public Exam updateExam(Long examId, ExamRequest req) {
        Exam exam = getExam(examId);
        exam.setTitle(req.getTitle());
        exam.setDescription(req.getDescription());
        exam.setCourseId(req.getCourseId());
        exam.setTotalMarks(req.getTotalMarks());
        exam.setPassingMarks(req.getPassingMarks());
        exam.setDurationMinutes(req.getDurationMinutes());
        if (req.getAllowedAttempts() != null) {
            exam.setAllowedAttempts(req.getAllowedAttempts());
        }
        exam.setRandomizeQuestions(req.isRandomizeQuestions());
        return examRepository.save(exam);
    }

    @Transactional
    public Exam publishExam(Long examId) {
        Exam exam = getExam(examId);
        exam.setStatus("PUBLISHED");
        Exam saved = examRepository.save(exam);
        log.info("[EXAM_EVENT] action=PUBLISH examId={} actor={}", examId, currentActor());
        return saved;
    }

    @Transactional
    public Exam assignInstructor(Long examId, String instructorId) {
        Exam exam = getExam(examId);
        exam.setInstructorId(instructorId);
        Exam saved = examRepository.save(exam);
        log.info("[EXAM_EVENT] action=ASSIGN_INSTRUCTOR examId={} instructorId={} actor={}",
                examId, instructorId, currentActor());
        return saved;
    }

    // ---------- Questions ----------

    @Transactional
    public ExamQuestion addQuestion(Long examId, QuestionRequest req) {
        Exam exam = getExam(examId);
        assertCanAuthor(exam);
        validateMcq(req);
        int seq = req.getSequenceNumber() != null ? req.getSequenceNumber() : nextSequence(examId);
        return persistQuestion(exam, req, seq);
    }

    public List<QuestionResponse> listQuestions(Long examId, boolean includeCorrect) {
        getExam(examId);
        List<QuestionResponse> out = questionRepository.findByExamId(examId).stream()
                .map(q -> QuestionResponse.builder()
                        .id(q.getId())
                        .questionText(q.getQuestionText())
                        .marks(q.getMarks())
                        .sequenceNumber(q.getSequenceNumber())
                        .questionType(q.getQuestionType())
                        .options(optionRepository.findByQuestionId(q.getId()).stream()
                                .map(o -> QuestionResponse.OptionResponse.builder()
                                        .id(o.getId())
                                        .optionLabel(o.getOptionLabel())
                                        .optionText(o.getOptionText())
                                        .correct(includeCorrect ? o.isCorrect() : null)
                                        .build())
                                .collect(Collectors.toList()))
                        .build())
                .collect(Collectors.toList());
        out.sort(Comparator.comparing(q -> q.getSequenceNumber() == null ? Integer.MAX_VALUE : q.getSequenceNumber()));
        return out;
    }

    @Transactional
    public void deleteQuestion(Long examId, Long questionId) {
        Exam exam = getExam(examId);
        assertCanAuthor(exam);
        ExamQuestion q = questionRepository.findById(questionId)
                .orElseThrow(() -> CustomException.notFound("Question not found: " + questionId));
        if (q.getExam() == null || !q.getExam().getId().equals(examId)) {
            throw CustomException.notFound("Question not found for exam: " + examId);
        }
        optionRepository.findByQuestionId(questionId).forEach(optionRepository::delete);
        questionRepository.delete(q);
    }

    // ---------- Excel import ----------

    @Transactional
    public int importQuestions(Long examId, MultipartFile file) {
        Exam exam = getExam(examId);
        assertCanAuthor(exam);
        if (file == null || file.isEmpty()) {
            throw CustomException.badRequest("No file uploaded");
        }
        // Accept either an .xlsx workbook or a plain .csv file.
        List<List<String>> rows = isCsv(file) ? readCsv(file) : readXlsx(file);

        int seq = nextSequence(examId);
        int imported = 0;
        for (int r = 1; r < rows.size(); r++) { // row 0 is the header
            List<String> row = rows.get(r);
            String questionText = cellAt(row, 0);
            if (questionText == null || questionText.isBlank()) {
                continue; // skip empty rows
            }
            String correctLabel = cellAt(row, 6);
            correctLabel = correctLabel == null ? "" : correctLabel.trim().toUpperCase();

            List<QuestionOptionRequest> options = new ArrayList<>();
            addOption(options, "A", cellAt(row, 2), correctLabel);
            addOption(options, "B", cellAt(row, 3), correctLabel);
            addOption(options, "C", cellAt(row, 4), correctLabel);
            addOption(options, "D", cellAt(row, 5), correctLabel);

            QuestionRequest req = new QuestionRequest();
            req.setQuestionText(questionText.trim());
            req.setMarks(parseIntOr(cellAt(row, 1), 1));
            req.setQuestionType("MCQ");
            req.setOptions(options);

            try {
                validateMcq(req);
                persistQuestion(exam, req, seq++);
                imported++;
            } catch (CustomException ce) {
                throw CustomException.badRequest("Row " + (r + 1) + ": " + ce.getMessage());
            }
        }
        log.info("[EXAM_EVENT] action=QUESTIONS_IMPORT examId={} count={} actor={}", examId, imported, currentActor());
        return imported;
    }

    private boolean isCsv(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name != null && name.toLowerCase().endsWith(".csv")) {
            return true;
        }
        String ct = file.getContentType();
        return ct != null && ct.toLowerCase().contains("csv");
    }

    /** Reads every sheet row into a list of trimmed cell strings (7 columns). */
    private List<List<String>> readXlsx(MultipartFile file) {
        List<List<String>> rows = new ArrayList<>();
        try (Workbook wb = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0);
            for (int r = 0; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                List<String> cells = new ArrayList<>();
                if (row != null) {
                    for (int c = 0; c < 7; c++) {
                        cells.add(cellString(row.getCell(c)));
                    }
                }
                rows.add(cells);
            }
        } catch (IOException e) {
            throw CustomException.badRequest("Failed to read Excel file: " + e.getMessage());
        }
        return rows;
    }

    /** Reads a CSV file (RFC-4180 style quoting, one record per line). */
    private List<List<String>> readCsv(MultipartFile file) {
        List<List<String>> rows = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                rows.add(parseCsvLine(line));
            }
        } catch (IOException e) {
            throw CustomException.badRequest("Failed to read CSV file: " + e.getMessage());
        }
        return rows;
    }

    private List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        sb.append('"');
                        i++; // escaped quote ""
                    } else {
                        inQuotes = false;
                    }
                } else {
                    sb.append(ch);
                }
            } else if (ch == '"') {
                inQuotes = true;
            } else if (ch == ',') {
                out.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(ch);
            }
        }
        out.add(sb.toString());
        return out;
    }

    private String cellAt(List<String> row, int idx) {
        return row != null && row.size() > idx ? row.get(idx) : null;
    }

    private int parseIntOr(String value, int dflt) {
        if (value == null || value.isBlank()) {
            return dflt;
        }
        try {
            return (int) Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return dflt;
        }
    }

    public byte[] buildTemplate() {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Questions");
            String[] cols = {"QuestionText", "Marks", "OptionA", "OptionB", "OptionC", "OptionD", "CorrectOption"};
            Row header = sheet.createRow(0);
            for (int i = 0; i < cols.length; i++) {
                header.createCell(i).setCellValue(cols[i]);
            }
            Row sample = sheet.createRow(1);
            sample.createCell(0).setCellValue("What is 2 + 2?");
            sample.createCell(1).setCellValue(1);
            sample.createCell(2).setCellValue("3");
            sample.createCell(3).setCellValue("4");
            sample.createCell(4).setCellValue("5");
            sample.createCell(5).setCellValue("6");
            sample.createCell(6).setCellValue("B");
            for (int i = 0; i < cols.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw CustomException.badRequest("Failed to build template: " + e.getMessage());
        }
    }

    // ---------- Question helpers ----------

    private int nextSequence(Long examId) {
        return questionRepository.findByExamId(examId).size() + 1;
    }

    private void validateMcq(QuestionRequest req) {
        List<QuestionOptionRequest> opts = req.getOptions();
        if (opts == null || opts.size() < 2) {
            throw CustomException.badRequest("An MCQ must have at least 2 options");
        }
        long correct = opts.stream().filter(QuestionOptionRequest::isCorrect).count();
        if (correct != 1) {
            throw CustomException.badRequest("An MCQ must have exactly one correct option");
        }
    }

    private ExamQuestion persistQuestion(Exam exam, QuestionRequest req, int seq) {
        ExamQuestion question = ExamQuestion.builder()
                .exam(exam)
                .questionText(req.getQuestionText())
                .marks(req.getMarks())
                .sequenceNumber(seq)
                .questionType("MCQ")
                .build();
        ExamQuestion saved = questionRepository.save(question);
        if (req.getOptions() != null) {
            for (QuestionOptionRequest opt : req.getOptions()) {
                optionRepository.save(ExamQuestionOption.builder()
                        .question(saved)
                        .optionLabel(opt.getOptionLabel())
                        .optionText(opt.getOptionText())
                        .correct(opt.isCorrect())
                        .build());
            }
        }
        return saved;
    }

    private void addOption(List<QuestionOptionRequest> options, String label, String text, String correctLabel) {
        if (text == null || text.isBlank()) {
            return;
        }
        QuestionOptionRequest opt = new QuestionOptionRequest();
        opt.setOptionLabel(label);
        opt.setOptionText(text.trim());
        opt.setCorrect(label.equalsIgnoreCase(correctLabel));
        options.add(opt);
    }

    private String cellString(Cell cell) {
        if (cell == null) {
            return null;
        }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }


    // ---------- Windows ----------

    @Transactional
    public ExamWindow createWindow(Long examId, WindowRequest req) {
        Exam exam = getExam(examId);
        if (req.getEndTime() == null || req.getStartTime() == null
                || !req.getEndTime().isAfter(req.getStartTime())) {
            throw CustomException.badRequest("Window endTime must be after startTime");
        }
        ExamWindow window = ExamWindow.builder()
                .exam(exam)
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .timezone(req.getTimezone())
                .status("SCHEDULED")
                .build();
        return windowRepository.save(window);
    }

    public List<ExamWindow> listWindows(Long examId) {
        getExam(examId);
        return windowRepository.findByExamId(examId);
    }

    @Transactional
    public ExamWindow openWindow(Long examId, Long windowId) {
        ExamWindow window = getWindowForExam(examId, windowId);
        window.setStatus("OPEN");
        ExamWindow saved = windowRepository.save(window);
        log.info("[EXAM_EVENT] action=WINDOW_OPEN examId={} windowId={} actor={}", examId, windowId, currentActor());
        return saved;
    }

    @Transactional
    public ExamWindow closeWindow(Long examId, Long windowId) {
        ExamWindow window = getWindowForExam(examId, windowId);
        window.setStatus("CLOSED");
        ExamWindow saved = windowRepository.save(window);
        log.info("[EXAM_EVENT] action=WINDOW_CLOSE examId={} windowId={} actor={}", examId, windowId, currentActor());
        return saved;
    }

    private ExamWindow getWindowForExam(Long examId, Long windowId) {
        ExamWindow window = windowRepository.findById(windowId)
                .orElseThrow(() -> CustomException.notFound("Window not found: " + windowId));
        if (window.getExam() == null || !window.getExam().getId().equals(examId)) {
            throw CustomException.notFound("Window not found for exam: " + examId);
        }
        return window;
    }

    // ---------- Registrations ----------

    @Transactional
    public ExamRegistration register(Long examId, RegistrationRequest req) {
        Exam exam = getExam(examId);
        String studentId = (req != null && req.getStudentId() != null && !req.getStudentId().isBlank())
                ? req.getStudentId() : currentActor();
        if (registrationRepository.existsByExamIdAndStudentId(examId, studentId)) {
            throw CustomException.conflict("Student already registered for exam");
        }
        ExamRegistration reg = ExamRegistration.builder()
                .exam(exam)
                .studentId(studentId)
                .status("REGISTERED")
                .build();
        return registrationRepository.save(reg);
    }

    // ---------- Attempts ----------

    @Transactional
    public ExamAttempt startAttempt(Long examId) {
        Exam exam = getExam(examId);

        if (!"PUBLISHED".equals(exam.getStatus())) {
            throw CustomException.conflict("Exam is not open for attempts");
        }

        LocalDateTime now = LocalDateTime.now();
        List<ExamWindow> activeWindows =
                windowRepository.findByExamIdAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(examId, now, now);
        if (activeWindows.isEmpty()) {
            throw CustomException.conflict("No active exam window");
        }

        String studentId = currentActor();

        // Enrollment is enforced on the frontend (only students enrolled in the
        // exam's course see it); auto-register the student on first attempt.
        if (!registrationRepository.existsByExamIdAndStudentId(examId, studentId)) {
            registrationRepository.save(ExamRegistration.builder()
                    .exam(exam)
                    .studentId(studentId)
                    .status("REGISTERED")
                    .build());
        }

        if (attemptRepository.existsByExamIdAndStudentIdAndStatus(examId, studentId, "IN_PROGRESS")) {
            throw CustomException.conflict("An attempt is already in progress for this exam");
        }

        ExamAttempt attempt = ExamAttempt.builder()
                .exam(exam)
                .studentId(studentId)
                .windowId(activeWindows.get(0).getId())
                .status("IN_PROGRESS")
                .startedAt(now)
                .build();
        ExamAttempt savedAttempt = attemptRepository.save(attempt);

        List<ExamQuestion> questions = new ArrayList<>(questionRepository.findByExamId(examId));
        Collections.shuffle(questions);
        for (ExamQuestion q : questions) {
            ExamAttemptAnswer answer = ExamAttemptAnswer.builder()
                    .attempt(savedAttempt)
                    .questionId(q.getId())
                    .build();
            attemptAnswerRepository.save(answer);
        }

        return savedAttempt;
    }

    @Transactional
    public ExamAttempt submitAttempt(Long examId, Long attemptId, AttemptSubmitRequest req) {
        getExam(examId);
        ExamAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> CustomException.notFound("Attempt not found: " + attemptId));
        if (attempt.getExam() == null || !attempt.getExam().getId().equals(examId)) {
            throw CustomException.notFound("Attempt not found for exam: " + examId);
        }
        if (!"IN_PROGRESS".equals(attempt.getStatus())) {
            throw CustomException.conflict("Attempt is not in progress");
        }

        double totalScore = 0d;
        List<ExamAttemptAnswer> answers = attemptAnswerRepository.findByAttemptId(attemptId);

        if (req != null && req.getAnswers() != null) {
            for (AttemptSubmitRequest.AnswerSubmission sub : req.getAnswers()) {
                ExamAttemptAnswer answer = answers.stream()
                        .filter(a -> a.getQuestionId() != null && a.getQuestionId().equals(sub.getQuestionId()))
                        .findFirst()
                        .orElse(null);
                if (answer == null) {
                    continue;
                }
                answer.setSelectedOptionId(sub.getSelectedOptionId());
                boolean isCorrect = false;
                double marks = 0d;
                if (sub.getSelectedOptionId() != null) {
                    ExamQuestionOption option = optionRepository.findById(sub.getSelectedOptionId()).orElse(null);
                    if (option != null && option.isCorrect()) {
                        isCorrect = true;
                        ExamQuestion q = questionRepository.findById(sub.getQuestionId()).orElse(null);
                        marks = (q != null && q.getMarks() != null) ? q.getMarks() : 0d;
                    }
                }
                answer.setCorrect(isCorrect);
                answer.setMarksAwarded(marks);
                totalScore += marks;
                attemptAnswerRepository.save(answer);
            }
        }

        attempt.setStatus("SUBMITTED");
        attempt.setSubmittedAt(LocalDateTime.now());
        attempt.setScore(totalScore);
        return attemptRepository.save(attempt);
    }

    // ---------- Results ----------

    @Transactional
    public List<ResultResponse> publishResults(Long examId) {
        Exam exam = getExam(examId);
        assertCanAuthor(exam);
        List<ResultResponse> results = new ArrayList<>();
        List<ExamAttempt> attempts = attemptRepository.findByExamId(examId);
        for (ExamAttempt attempt : attempts) {
            if (!"SUBMITTED".equals(attempt.getStatus())) {
                continue;
            }
            ExamResult result = ExamResult.builder()
                    .exam(exam)
                    .studentId(attempt.getStudentId())
                    .attemptId(attempt.getId())
                    .score(attempt.getScore())
                    .grade(computeGrade(attempt.getScore(), exam))
                    .published(true)
                    .finalized(false)
                    .build();
            results.add(toResultResponse(resultRepository.save(result)));
        }
        log.info("[EXAM_EVENT] action=RESULTS_PUBLISH examId={} actor={}", examId, currentActor());
        return results;
    }

    private String computeGrade(Double score, Exam exam) {
        if (score == null) {
            return "NA";
        }
        if (exam.getPassingMarks() != null && score >= exam.getPassingMarks()) {
            return "PASS";
        }
        return "FAIL";
    }

    @Transactional(readOnly = true)
    public List<ResultResponse> listResults(Long examId) {
        Exam exam = getExam(examId);
        assertCanAuthor(exam);
        return resultRepository.findByExamId(examId).stream()
                .map(this::toResultResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ResultResponse> listMyResults() {
        return resultRepository.findByStudentIdAndPublishedTrue(currentActor()).stream()
                .map(this::toResultResponse)
                .collect(Collectors.toList());
    }

    /** Flattens an ExamResult (with its lazy exam association) into a serialization-safe DTO. */
    private ResultResponse toResultResponse(ExamResult r) {
        Exam exam = r.getExam();
        return ResultResponse.builder()
                .id(r.getId())
                .examId(exam != null ? exam.getId() : null)
                .examTitle(exam != null ? exam.getTitle() : null)
                .totalMarks(exam != null ? exam.getTotalMarks() : null)
                .studentId(r.getStudentId())
                .attemptId(r.getAttemptId())
                .score(r.getScore())
                .grade(r.getGrade())
                .published(r.isPublished())
                .finalized(r.isFinalized())
                .build();
    }

    @Transactional
    public ExamResult finalizeResult(Long examId, Long resultId) {
        getExam(examId);
        ExamResult result = resultRepository.findById(resultId)
                .orElseThrow(() -> CustomException.notFound("Result not found: " + resultId));
        if (result.getExam() == null || !result.getExam().getId().equals(examId)) {
            throw CustomException.notFound("Result not found for exam: " + examId);
        }
        result.setFinalized(true);
        ExamResult saved = resultRepository.save(result);
        log.info("[EXAM_EVENT] action=RESULT_FINALIZE examId={} resultId={} actor={}", examId, resultId, currentActor());
        return saved;
    }
}
