package cl.duoc.m.mpaz.web.dto;

import cl.duoc.m.mpaz.domain.Submission;

import java.time.LocalDateTime;

public record SubmissionResponse(
        Long id,
        Long workId,
        Long studentId,
        String response,
        LocalDateTime submittedAt,
        Integer gradeTenths,
        String feedback,
        boolean published
) {
    public static SubmissionResponse from(Submission submission, boolean teacher) {
        boolean showGrade = teacher || submission.isPublished();
        return new SubmissionResponse(
                submission.getId(),
                submission.getWork().getId(),
                submission.getStudentId(),
                submission.getResponse(),
                submission.getSubmittedAt(),
                showGrade ? submission.getGradeTenths() : null,
                showGrade ? submission.getFeedback() : "",
                submission.isPublished()
        );
    }
}
