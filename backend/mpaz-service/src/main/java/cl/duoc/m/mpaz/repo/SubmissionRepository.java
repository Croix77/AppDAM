package cl.duoc.m.mpaz.repo;

import cl.duoc.m.mpaz.domain.Submission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByWorkIdOrderByIdAsc(Long workId);
}
