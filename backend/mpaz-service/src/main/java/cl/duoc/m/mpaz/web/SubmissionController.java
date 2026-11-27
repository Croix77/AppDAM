package cl.duoc.m.mpaz.web;

import cl.duoc.m.mpaz.config.DemoAccounts.Actor;
import cl.duoc.m.mpaz.service.SubmissionService;
import cl.duoc.m.mpaz.web.dto.SubmissionRequest;
import cl.duoc.m.mpaz.web.dto.SubmissionResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/submissions")
public class SubmissionController {
    private final SubmissionService service;

    public SubmissionController(SubmissionService service) {
        this.service = service;
    }

    @GetMapping
    public List<SubmissionResponse> all(@RequestAttribute(DemoAuthFilter.ACTOR) Actor actor,
                                        @RequestParam Long workId) {
        return service.all(actor, workId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionResponse create(@RequestAttribute(DemoAuthFilter.ACTOR) Actor actor,
                                     @Valid @RequestBody SubmissionRequest request) {
        return service.create(actor, request);
    }

    @PutMapping("/{id}")
    public SubmissionResponse update(@RequestAttribute(DemoAuthFilter.ACTOR) Actor actor, @PathVariable Long id,
                                     @Valid @RequestBody SubmissionRequest request) {
        return service.update(actor, id, request);
    }
}
