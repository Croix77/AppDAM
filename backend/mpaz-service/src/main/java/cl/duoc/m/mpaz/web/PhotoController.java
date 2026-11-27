package cl.duoc.m.mpaz.web;

import cl.duoc.m.mpaz.domain.Photo;
import cl.duoc.m.mpaz.service.PhotoService;
import cl.duoc.m.mpaz.web.dto.PhotoResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/photos")
@CrossOrigin(origins = "*")
public class PhotoController {
    private final PhotoService service;

    public PhotoController(PhotoService service) {
        this.service = service;
    }

    @GetMapping
    public List<PhotoResponse> all(@RequestParam(required = false) Long studentId) {
        return service.all(studentId).stream().map(PhotoResponse::from).toList();
    }

    @PostMapping
    public PhotoResponse upload(
            @RequestParam Long studentId,
            @RequestPart("file") MultipartFile file
    ) {
        try {
            return PhotoResponse.from(service.store(studentId, file));
        } catch (IllegalArgumentException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, error.getMessage());
        }
    }
}
