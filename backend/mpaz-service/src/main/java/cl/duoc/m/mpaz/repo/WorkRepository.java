package cl.duoc.m.mpaz.repo;

import cl.duoc.m.mpaz.domain.Work;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkRepository extends JpaRepository<Work, Long> {
    List<Work> findAllByOrderByDueDateAscIdAsc();
}
