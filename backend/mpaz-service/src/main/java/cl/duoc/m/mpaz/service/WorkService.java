package cl.duoc.m.mpaz.service;

import cl.duoc.m.mpaz.domain.Work;
import cl.duoc.m.mpaz.repo.WorkRepository;
import cl.duoc.m.mpaz.web.dto.WorkRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class WorkService {
    private final WorkRepository works;

    public WorkService(WorkRepository works) {
        this.works = works;
    }

    public List<Work> all() {
        return works.findAllByOrderByDueDateAscIdAsc();
    }

    public Work find(Long id) {
        return works.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trabajo no encontrado"));
    }

    public Work create(WorkRequest request) {
        Work work = new Work();
        apply(work, request);
        return works.save(work);
    }

    public Work update(Long id, WorkRequest request) {
        Work work = find(id);
        apply(work, request);
        return works.save(work);
    }

    public void delete(Long id) {
        works.delete(find(id));
    }

    private void apply(Work work, WorkRequest request) {
        work.setTeacherId(request.teacherId());
        work.setCourse(request.course());
        work.setSubject(request.subject());
        work.setTitle(request.title());
        work.setInstructions(request.instructions());
        work.setDueDate(request.dueDate());
        work.setEtiqueta(request.etiqueta() == null ? "" : request.etiqueta());
    }
}
