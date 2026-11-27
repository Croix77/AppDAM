package cl.duoc.m.mpaz.web.dto;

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
        String etiqueta
) {
    public static WorkResponse from(Work work) {
        return new WorkResponse(
                work.getId(),
                work.getTeacherId(),
                work.getCourse(),
                work.getSubject(),
                work.getTitle(),
                work.getInstructions(),
                work.getDueDate(),
                work.getEtiqueta()
        );
    }
}
