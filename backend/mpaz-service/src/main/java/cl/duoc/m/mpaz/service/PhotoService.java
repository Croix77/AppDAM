package cl.duoc.m.mpaz.service;

import cl.duoc.m.mpaz.config.DemoAccounts;
import cl.duoc.m.mpaz.config.DemoAccounts.Actor;
import cl.duoc.m.mpaz.config.DemoAccounts.Role;
import cl.duoc.m.mpaz.domain.Photo;
import cl.duoc.m.mpaz.repo.PhotoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PhotoService {
    private final PhotoRepository photos;
    private final Path uploadDir;

    public PhotoService(PhotoRepository photos, @Value("${mpaz.photos.dir:./data/photos}") String uploadDir) {
        this.photos = photos;
        this.uploadDir = Path.of(uploadDir);
    }

    public List<Photo> all(Actor teacher, Long studentId) {
        requireTeacher(teacher);
        if (studentId != null) {
            requireAssigned(teacher, studentId);
            return photos.findByStudentIdOrderByIdAsc(studentId);
        }
        return photos.findByStudentIdInOrderByIdAsc(DemoAccounts.studentIds(teacher));
    }

    public Photo store(Actor teacher, Long studentId, MultipartFile file) {
        requireTeacher(teacher);
        requireAssigned(teacher, studentId);
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La imagen está vacía");
        }

        Path target = null;
        try (BufferedInputStream input = new BufferedInputStream(file.getInputStream())) {
            input.mark(12);
            String extension = imageExtension(input.readNBytes(12));
            input.reset();
            Files.createDirectories(uploadDir);
            target = Files.createTempFile(uploadDir, "student-" + studentId + "-", extension);
            Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
            Photo photo = new Photo();
            photo.setStudentId(studentId);
            photo.setFileName(target.getFileName().toString());
            photo.setPath(target.toString());
            photo.setUploadedAt(LocalDateTime.now());
            return photos.saveAndFlush(photo);
        } catch (IOException error) {
            discard(target, error);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No pudimos guardar la imagen", error);
        } catch (RuntimeException error) {
            discard(target, error);
            throw error;
        }
    }

    private static String imageExtension(byte[] header) {
        if (header.length >= 3 && header[0] == (byte) 0xff
                && header[1] == (byte) 0xd8 && header[2] == (byte) 0xff) {
            return ".jpg";
        }
        if (header.length >= 8 && header[0] == (byte) 0x89
                && header[1] == 'P' && header[2] == 'N' && header[3] == 'G'
                && header[4] == 13 && header[5] == 10 && header[6] == 26 && header[7] == 10) {
            return ".png";
        }
        if (header.length == 12 && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return ".webp";
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La imagen debe ser JPG, PNG o WebP");
    }

    private static void discard(Path target, Exception error) {
        if (target != null) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException cleanupError) {
                error.addSuppressed(cleanupError);
            }
        }
    }

    private static void requireTeacher(Actor actor) {
        if (actor.role() != Role.DOCENTE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el docente puede administrar fotos");
        }
    }

    private static void requireAssigned(Actor teacher, long studentId) {
        if (!DemoAccounts.managesStudent(teacher, studentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Estudiante no encontrado en tus cursos");
        }
    }
}
