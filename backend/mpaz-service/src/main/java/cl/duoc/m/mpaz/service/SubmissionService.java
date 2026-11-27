package cl.duoc.m.mpaz.service;

import cl.duoc.m.mpaz.config.DemoAccounts.Actor;
import cl.duoc.m.mpaz.config.DemoAccounts.Role;
import cl.duoc.m.mpaz.domain.Submission;
import cl.duoc.m.mpaz.domain.Work;
import cl.duoc.m.mpaz.repo.SubmissionRepository;
import cl.duoc.m.mpaz.web.dto.SubmissionRequest;
import cl.duoc.m.mpaz.web.dto.SubmissionResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SubmissionService {
    private final SubmissionRepository submissions;
    private final WorkService works;

    public SubmissionService(SubmissionRepository submissions, WorkService works) {
        this.submissions = submissions;
        this.works = works;
    }

    @Transactional(readOnly = true)
    public List<SubmissionResponse> all(Actor actor, Long workId) {
        works.find(actor, workId);
        boolean teacher = actor.role() == Role.DOCENTE;
        List<Submission> visible = teacher
                ? submissions.findByWorkIdOrderByIdAsc(workId)
                : submissions.findByWorkIdAndStudentIdOrderByIdAsc(workId, actor.id());
        return visible.stream().map(submission -> SubmissionResponse.from(submission, teacher)).toList();
    }

    @Transactional
    public SubmissionResponse create(Actor student, SubmissionRequest request) {
        if (student.role() != Role.ESTUDIANTE || student.id() != request.studentId()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes enviar tu propia entrega");
        }
        if (request.gradeTenths() != null || hasFeedback(request) || Boolean.TRUE.equals(request.published())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Una entrega estudiantil no incluye una evaluación");
        }
        Work work = works.findForWrite(student, request.workId());
        boolean delivered = submissions.existsByWorkIdAndStudentId(work.getId(), student.id());
        String blockReason = WorkService.submissionBlockReason(work, delivered, LocalDate.now());
        if (blockReason != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, blockReason);
        }

        Submission submission = new Submission();
        submission.setWork(work);
        submission.setStudentId(student.id());
        submission.setResponse(request.response().trim());
        submission.setSubmittedAt(LocalDateTime.now());
        return SubmissionResponse.from(submissions.save(submission), false);
    }

    @Transactional
    public SubmissionResponse update(Actor teacher, Long id, SubmissionRequest request) {
        if (teacher.role() != Role.DOCENTE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el docente puede evaluar una entrega");
        }
        Submission submission = submissions.findForReview(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Entrega no encontrada"));
        works.requireVisible(teacher, submission.getWork());
        if (!submission.getWork().getId().equals(request.workId())
                || !submission.getStudentId().equals(request.studentId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona una entrega del trabajo y alumno indicados");
        }
        if (submission.isPublished()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La evaluación ya está publicada");
        }
        boolean publish = Boolean.TRUE.equals(request.published());
        if (publish && (request.gradeTenths() == null || !hasFeedback(request))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escribe una nota y retroalimentación para publicar");
        }

        submission.setGradeTenths(request.gradeTenths());
        submission.setFeedback(hasFeedback(request) ? request.feedback().trim() : "");
        submission.setPublished(publish);
        return SubmissionResponse.from(submissions.save(submission), true);
    }

    private static boolean hasFeedback(SubmissionRequest request) {
        return request.feedback() != null && !request.feedback().isBlank();
    }
}
