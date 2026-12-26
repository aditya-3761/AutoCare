
package com.autocare.backend.repository;

import com.autocare.backend.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    boolean existsByServiceRecordRecordId(Long recordId);

    Optional<Feedback> findByServiceRecordRecordId(Long recordId);

    List<Feedback> findByRating(Integer rating);

    @Query("SELECT AVG(f.rating) FROM Feedback f")
    Double getAverageRating();
}
