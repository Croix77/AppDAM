package cl.duoc.m.mpaz.web;

import cl.duoc.m.mpaz.config.DemoAccounts.Actor;
import cl.duoc.m.mpaz.service.PhotoService;
import cl.duoc.m.mpaz.web.dto.PhotoResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/photos")
public class PhotoController {
    private final PhotoService service;

    public PhotoController(PhotoService service) {
        this.service = service;
    }

    @GetMapping
    public List<PhotoResponse> all(@RequestAttribute(DemoAuthFilter.ACTOR) Actor actor,
                                   @RequestParam(required = false) Long studentId) {
        return service.all(actor, studentId).stream().map(PhotoResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PhotoResponse upload(
            @RequestAttribute(DemoAuthFilter.ACTOR) Actor actor,
            @RequestParam Long studentId,
            @RequestPart("file") MultipartFile file
    ) {
        return PhotoResponse.from(service.store(actor, studentId, file));
    }
}
