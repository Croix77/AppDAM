package cl.duoc.m.mpaz.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record WorkRequest(
        @NotNull Long teacherId,
        @NotBlank @Size(max = 120) String course,
        @NotBlank @Size(max = 120) String subject,
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 4000) String instructions,
        @NotNull LocalDate dueDate,
        @Size(max = 120) String etiqueta
) {
}
