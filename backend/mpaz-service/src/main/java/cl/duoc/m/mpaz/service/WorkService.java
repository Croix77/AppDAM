package cl.duoc.m.mpaz.service;

import cl.duoc.m.mpaz.config.DemoAccounts;
import cl.duoc.m.mpaz.config.DemoAccounts.Actor;
import cl.duoc.m.mpaz.config.DemoAccounts.Role;
import cl.duoc.m.mpaz.domain.Work;
import cl.duoc.m.mpaz.repo.SubmissionRepository;
import cl.duoc.m.mpaz.repo.WorkRepository;
import cl.duoc.m.mpaz.web.dto.WorkRequest;
import cl.duoc.m.mpaz.web.dto.WorkResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
public class WorkService {
    private static final Set<String> SUBJECTS =
            Set.of("Lenguaje", "Matemática", "Ciencias Naturales", "Historia y Geografía");

    private final WorkRepository works;
    private final SubmissionRepository submissions;

    public WorkService(WorkRepository works, SubmissionRepository submissions) {
        this.works = works;
        this.submissions = submissions;
    }

    @Transactional(readOnly = true)
    public List<WorkResponse> all(Actor actor) {
        requireParticipant(actor);
        Set<Long> delivered = actor.role() == Role.ESTUDIANTE
                ? submissions.submittedWorkIds(actor.id())
                : Set.of();
        LocalDate today = LocalDate.now();
        return works.findAllByOrderByDueDateAscIdAsc().stream()
                .filter(work -> canSee(actor, work))
                .map(work -> response(actor, work, delivered.contains(work.getId()), today))
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkResponse details(Actor actor, Long id) {
        Work work = find(actor, id);
        boolean delivered = actor.role() == Role.ESTUDIANTE
                && submissions.existsByWorkIdAndStudentId(id, actor.id());
        return response(actor, work, delivered, LocalDate.now());
    }

    public Work find(Actor actor, Long id) {
        requireParticipant(actor);
        Work work = works.findById(id).orElseThrow(WorkService::notFound);
        requireVisible(actor, work);
        return work;
    }

    @Transactional
    public Work create(Actor teacher, WorkRequest request) {
        requireTeacher(teacher);
        validate(teacher, request);
        if (request.dueDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige hoy o una fecha posterior");
        }
        Work work = new Work();
        work.setTeacherId(teacher.id());
        apply(work, request);
        return works.save(work);
    }

    @Transactional
    public Work update(Actor teacher, Long id, WorkRequest request) {
        requireTeacher(teacher);
        Work work = findForWrite(teacher, id);
        validate(teacher, request);
        if (!work.getDueDate().equals(request.dueDate()) && request.dueDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige hoy o una fecha posterior");
        }
        if (submissions.existsByWorkId(id) && changesAssignment(work, request)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El trabajo ya tiene entregas. Solo puedes editar su etiqueta");
        }
        apply(work, request);
        return works.save(work);
    }

    @Transactional
    public void delete(Actor teacher, Long id) {
        requireTeacher(teacher);
        Work work = findForWrite(teacher, id);
        if (submissions.existsByWorkId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El trabajo tiene entregas y no se puede eliminar");
        }
        works.delete(work);
    }

    // La creación de entregas y los cambios de trabajo comparten el mismo bloqueo de fila.
    Work findForWrite(Actor actor, Long id) {
        requireParticipant(actor);
        Work work = works.findForWrite(id).orElseThrow(WorkService::notFound);
        requireVisible(actor, work);
        return work;
    }

    void requireVisible(Actor actor, Work work) {
        if (!canSee(actor, work)) {
            throw notFound();
        }
    }

    static String submissionBlockReason(Work work, boolean delivered, LocalDate today) {
        if (delivered) {
            return "Este trabajo ya fue entregado";
        }
        if (work.getDueDate().isBefore(today)) {
            return "El plazo de entrega terminó";
        }
        return null;
    }

    private static WorkResponse response(Actor actor, Work work, boolean delivered, LocalDate today) {
        if (actor.role() != Role.ESTUDIANTE) {
            return WorkResponse.from(work);
        }
        String reason = submissionBlockReason(work, delivered, today);
        return WorkResponse.from(work, reason == null, reason);
    }

    private boolean canSee(Actor actor, Work work) {
        String course = DemoAccounts.canonicalCourse(work.getCourse());
        return switch (actor.role()) {
            case DOCENTE -> work.getTeacherId() == actor.id() && DemoAccounts.managesCourse(actor, course);
            case ESTUDIANTE -> work.getTeacherId().equals(actor.teacherId()) && course.equals(actor.course());
            case UTP -> false;
        };
    }

    private static void requireParticipant(Actor actor) {
        if (actor.role() == Role.UTP) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Los trabajos corresponden a docentes y estudiantes");
        }
    }

    private static void requireTeacher(Actor actor) {
        if (actor.role() != Role.DOCENTE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el docente puede administrar trabajos");
        }
    }

    private static void validate(Actor teacher, WorkRequest request) {
        if (request.teacherId() != teacher.id() || !DemoAccounts.managesCourse(teacher, request.course())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Selecciona un curso asignado a tu cuenta docente");
        }
        if (!SUBJECTS.contains(request.subject().trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona una asignatura válida");
        }
    }

    private static boolean changesAssignment(Work work, WorkRequest request) {
        return !DemoAccounts.canonicalCourse(work.getCourse()).equals(DemoAccounts.canonicalCourse(request.course()))
                || !work.getSubject().equals(request.subject().trim())
                || !work.getTitle().equals(request.title().trim())
                || !work.getInstructions().equals(request.instructions().trim())
                || !work.getDueDate().equals(request.dueDate());
    }

    private static void apply(Work work, WorkRequest request) {
        work.setCourse(DemoAccounts.canonicalCourse(request.course()));
        work.setSubject(request.subject().trim());
        work.setTitle(request.title().trim());
        work.setInstructions(request.instructions().trim());
        work.setDueDate(request.dueDate());
        work.setEtiqueta(request.etiqueta() == null ? "" : request.etiqueta().trim());
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Trabajo no encontrado");
    }
}
