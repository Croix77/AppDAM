package cl.duoc.m.mpaz.service;

import cl.duoc.m.mpaz.domain.Photo;
import cl.duoc.m.mpaz.repo.PhotoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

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

    public PhotoService(
            PhotoRepository photos,
            @Value("${mpaz.photos.dir:./data/photos}") String uploadDir
    ) {
        this.photos = photos;
        this.uploadDir = Path.of(uploadDir);
    }

    public List<Photo> all(Long studentId) {
        return studentId == null ? photos.findAll() : photos.findByStudentIdOrderByIdAsc(studentId);
    }

    public Photo store(Long studentId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("La imagen está vacía");
        }
        String original = file.getOriginalFilename() == null ? "avatar.jpg" : file.getOriginalFilename();
        String safeName = original.replace('\\', '/').substring(original.replace('\\', '/').lastIndexOf('/') + 1);
        String storedName = "student-" + studentId + "-" + System.currentTimeMillis() + "-" + safeName;
        try {
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(storedName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            Photo photo = new Photo();
            photo.setStudentId(studentId);
            photo.setFileName(storedName);
            photo.setPath(target.toString());
            photo.setUploadedAt(LocalDateTime.now());
            return photos.save(photo);
        } catch (IOException error) {
            throw new IllegalStateException("No pudimos guardar la imagen", error);
        }
    }
}
