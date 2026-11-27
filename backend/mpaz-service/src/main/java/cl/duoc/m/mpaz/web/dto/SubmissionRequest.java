package cl.duoc.m.mpaz.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmissionRequest(
        @NotNull Long workId,
        @NotNull Long studentId,
        @NotBlank @Size(max = 4000) String response,
        @Min(10) @Max(70) Integer gradeTenths,
        @Size(max = 2000) String feedback,
        Boolean published
) {
}
