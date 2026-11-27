package cl.duoc.m.mpaz.service;

import cl.duoc.m.mpaz.domain.Submission;
import cl.duoc.m.mpaz.domain.Work;
import cl.duoc.m.mpaz.repo.SubmissionRepository;
import cl.duoc.m.mpaz.repo.WorkRepository;
import cl.duoc.m.mpaz.web.dto.SubmissionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SubmissionService {
    private final SubmissionRepository submissions;
    private final WorkRepository works;

    public SubmissionService(SubmissionRepository submissions, WorkRepository works) {
        this.submissions = submissions;
        this.works = works;
    }

    public List<Submission> all(Long workId) {
        return workId == null ? submissions.findAll() : submissions.findByWorkIdOrderByIdAsc(workId);
    }

    public Submission create(SubmissionRequest request) {
        Submission submission = new Submission();
        apply(submission, request);
        submission.setSubmittedAt(LocalDateTime.now());
        return submissions.save(submission);
    }

    public Submission update(Long id, SubmissionRequest request) {
        Submission submission = submissions.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Entrega no encontrada"));
        apply(submission, request);
        return submissions.save(submission);
    }

    private void apply(Submission submission, SubmissionRequest request) {
        Work work = works.findById(request.workId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trabajo no encontrado"));
        submission.setWork(work);
        submission.setStudentId(request.studentId());
        submission.setResponse(request.response());
        submission.setGradeTenths(request.gradeTenths());
        submission.setFeedback(request.feedback() == null ? "" : request.feedback());
        submission.setPublished(Boolean.TRUE.equals(request.published()));
    }
}
