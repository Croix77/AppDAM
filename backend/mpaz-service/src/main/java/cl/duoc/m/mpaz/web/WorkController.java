package cl.duoc.m.mpaz.web;

import cl.duoc.m.mpaz.domain.Work;
import cl.duoc.m.mpaz.service.WorkService;
import cl.duoc.m.mpaz.web.dto.WorkRequest;
import cl.duoc.m.mpaz.web.dto.WorkResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/works")
@CrossOrigin(origins = "*")
public class WorkController {
    private final WorkService service;

    public WorkController(WorkService service) {
        this.service = service;
    }

    @GetMapping
    public List<WorkResponse> all() {
        return service.all().stream().map(WorkResponse::from).toList();
    }

    @GetMapping("/{id}")
    public WorkResponse one(@PathVariable Long id) {
        return WorkResponse.from(service.find(id));
    }

    @PostMapping
    public WorkResponse create(@Valid @RequestBody WorkRequest request) {
        return WorkResponse.from(service.create(request));
    }

    @PutMapping("/{id}")
    public WorkResponse update(@PathVariable Long id, @Valid @RequestBody WorkRequest request) {
        return WorkResponse.from(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
