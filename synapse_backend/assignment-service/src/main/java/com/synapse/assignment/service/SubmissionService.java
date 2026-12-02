package com.synapse.assignment.service;

import com.synapse.assignment.dto.request.SubmitAssignmentRequest;
import com.synapse.assignment.dto.response.AttemptStatusResponse;
import com.synapse.assignment.dto.response.ProgressResponse;
import com.synapse.assignment.dto.response.SubmissionDetailResponse;
import com.synapse.assignment.dto.response.SubmissionResponse;

import java.util.List;
import java.util.UUID;

public interface SubmissionService {

    SubmissionDetailResponse submitAssignment(UUID assignmentId, UUID studentId, SubmitAssignmentRequest request);

    SubmissionDetailResponse getSubmission(UUID submissionId);

    List<SubmissionResponse> getSubmissionsByAssignment(UUID assignmentId);

    ProgressResponse getStudentProgress(UUID studentId);

    /** Returns who has attempted and who hasn't for a given assignment (instructor view). */
    AttemptStatusResponse getAttemptStatus(UUID assignmentId);

    List<SubmissionResponse> getSubmissionsByStudent(UUID studentId);
}
