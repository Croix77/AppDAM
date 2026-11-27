package cl.duoc.m.mpaz.web.dto;

import cl.duoc.m.mpaz.domain.Photo;

import java.time.LocalDateTime;

public record PhotoResponse(
        Long id,
        Long studentId,
        String fileName,
        LocalDateTime uploadedAt
) {
    public static PhotoResponse from(Photo photo) {
        return new PhotoResponse(
                photo.getId(),
                photo.getStudentId(),
                photo.getFileName(),
                photo.getUploadedAt()
        );
    }
}
