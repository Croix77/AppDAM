package cl.duoc.m.mpaz.config;

import cl.duoc.m.mpaz.domain.Submission;
import cl.duoc.m.mpaz.domain.Work;
import cl.duoc.m.mpaz.repo.SubmissionRepository;
import cl.duoc.m.mpaz.repo.WorkRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {
    private final WorkRepository works;
    private final SubmissionRepository submissions;

    public DataInitializer(WorkRepository works, SubmissionRepository submissions) {
        this.works = works;
        this.submissions = submissions;
    }

    @Override
    public void run(String... args) {
        if (works.count() > 0) return;

        Work language = new Work();
        language.setTeacherId(2L);
        language.setCourse("2° Básico A");
        language.setSubject("Lenguaje");
        language.setTitle("Reseña de un cuento de Marcela Paz");
        language.setInstructions("Escribe una reseña breve del cuento leído y explica qué aprendizaje deja.");
        language.setDueDate(LocalDate.now().plusDays(7));
        language.setEtiqueta("demo");
        works.save(language);

        Work math = new Work();
        math.setTeacherId(2L);
        math.setCourse("2° Básico A");
        math.setSubject("Matemática");
        math.setTitle("Problemas con unidades y decenas");
        math.setInstructions("Resuelve los problemas y explica el procedimiento usado.");
        math.setDueDate(LocalDate.now().plusDays(10));
        math.setEtiqueta("repaso");
        works.save(math);

        Submission submission = new Submission();
        submission.setWork(language);
        submission.setStudentId(3L);
        submission.setResponse("El cuento muestra la importancia de la imaginación y de compartir con otros.");
        submission.setSubmittedAt(LocalDateTime.now().minusDays(1));
        submission.setFeedback("Buen resumen, falta citar una escena concreta.");
        submission.setPublished(false);
        submissions.save(submission);
    }
}
