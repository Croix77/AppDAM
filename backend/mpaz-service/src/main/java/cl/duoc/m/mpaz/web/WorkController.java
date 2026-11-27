package cl.duoc.m.mpaz.web;

import cl.duoc.m.mpaz.config.DemoAccounts.Actor;
import cl.duoc.m.mpaz.service.WorkService;
import cl.duoc.m.mpaz.web.dto.WorkRequest;
import cl.duoc.m.mpaz.web.dto.WorkResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/works")
public class WorkController {
    private final WorkService service;

    public WorkController(WorkService service) {
        this.service = service;
    }

    @GetMapping
    public List<WorkResponse> all(@RequestAttribute(DemoAuthFilter.ACTOR) Actor actor) {
        return service.all(actor);
    }

    @GetMapping("/{id}")
    public WorkResponse one(@RequestAttribute(DemoAuthFilter.ACTOR) Actor actor, @PathVariable Long id) {
        return service.details(actor, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WorkResponse create(@RequestAttribute(DemoAuthFilter.ACTOR) Actor actor,
                               @Valid @RequestBody WorkRequest request) {
        return WorkResponse.from(service.create(actor, request));
    }

    @PutMapping("/{id}")
    public WorkResponse update(@RequestAttribute(DemoAuthFilter.ACTOR) Actor actor, @PathVariable Long id,
                               @Valid @RequestBody WorkRequest request) {
        return WorkResponse.from(service.update(actor, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute(DemoAuthFilter.ACTOR) Actor actor, @PathVariable Long id) {
        service.delete(actor, id);
    }
}
