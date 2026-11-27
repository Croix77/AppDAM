package cl.duoc.m.mpaz.web.dto;

import cl.duoc.m.mpaz.config.DemoAccounts;
import cl.duoc.m.mpaz.domain.Work;

import java.time.LocalDate;

public record WorkResponse(
        Long id,
        Long teacherId,
        String course,
        String subject,
        String title,
        String instructions,
        LocalDate dueDate,
        String etiqueta,
        boolean canSubmit,
        String submissionBlockReason
) {
    public static WorkResponse from(Work work) {
        return from(work, false, null);
    }

    public static WorkResponse from(Work work, boolean canSubmit, String submissionBlockReason) {
        return new WorkResponse(
                work.getId(),
                work.getTeacherId(),
                DemoAccounts.canonicalCourse(work.getCourse()),
                work.getSubject(),
                work.getTitle(),
                work.getInstructions(),
                work.getDueDate(),
                work.getEtiqueta(),
                canSubmit,
                submissionBlockReason
        );
    }
}
