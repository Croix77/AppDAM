package cl.duoc.m.mpaz.web;

import cl.duoc.m.mpaz.service.SubmissionService;
import cl.duoc.m.mpaz.web.dto.SubmissionRequest;
import cl.duoc.m.mpaz.web.dto.SubmissionResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/submissions")
@CrossOrigin(origins = "*")
public class SubmissionController {
    private final SubmissionService service;

    public SubmissionController(SubmissionService service) {
        this.service = service;
    }

    @GetMapping
    public List<SubmissionResponse> all(@RequestParam(required = false) Long workId) {
        return service.all(workId).stream().map(SubmissionResponse::from).toList();
    }

    @PostMapping
    public SubmissionResponse create(@Valid @RequestBody SubmissionRequest request) {
        return SubmissionResponse.from(service.create(request));
    }

    @PutMapping("/{id}")
    public SubmissionResponse update(@PathVariable Long id, @Valid @RequestBody SubmissionRequest request) {
        return SubmissionResponse.from(service.update(id, request));
    }
}
