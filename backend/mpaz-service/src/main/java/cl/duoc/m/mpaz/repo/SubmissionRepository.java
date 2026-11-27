package cl.duoc.m.mpaz.repo;

import cl.duoc.m.mpaz.domain.Submission;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByWorkIdOrderByIdAsc(Long workId);

    List<Submission> findByWorkIdAndStudentIdOrderByIdAsc(Long workId, Long studentId);

    boolean existsByWorkId(Long workId);

    boolean existsByWorkIdAndStudentId(Long workId, Long studentId);

    @Query("select submission.work.id from Submission submission where submission.studentId = :studentId")
    Set<Long> submittedWorkIds(@Param("studentId") Long studentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select submission from Submission submission where submission.id = :id")
    Optional<Submission> findForReview(@Param("id") Long id);
}
