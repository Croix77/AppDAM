package cl.duoc.m.mpaz.repo;

import cl.duoc.m.mpaz.domain.Work;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkRepository extends JpaRepository<Work, Long> {
    List<Work> findAllByOrderByDueDateAscIdAsc();

    List<Work> findByTeacherIdAndCourse(Long teacherId, String course);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select work from Work work where work.id = :id")
    Optional<Work> findForWrite(@Param("id") Long id);
}
