package cl.duoc.m.mpaz.repo;

import cl.duoc.m.mpaz.domain.Photo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PhotoRepository extends JpaRepository<Photo, Long> {
    List<Photo> findByStudentIdOrderByIdAsc(Long studentId);

    List<Photo> findByStudentIdInOrderByIdAsc(List<Long> studentIds);
}
