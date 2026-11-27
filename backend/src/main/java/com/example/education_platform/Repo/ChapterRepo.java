package com.example.education_platform.Repo;

import com.example.education_platform.Model.Chapter;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChapterRepo extends JpaRepository<Chapter, Long> {

    // Both filters are optional. Ordered the way the sidebar shows them: the "Unspecified" chapter comes last.
    @Query("select c from Chapter c where (:subject is null or c.subject = :subject) "
            + "and (:grade is null or c.grade = :grade) "
            + "order by c.subject, c.grade, c.unspecified, c.position, c.id")
    List<Chapter> search(@Param("subject") Subject subject, @Param("grade") Grade grade);

    boolean existsBySubjectAndGradeAndNameIgnoreCase(Subject subject, Grade grade, String name);

    boolean existsBySubjectAndGradeAndNameIgnoreCaseAndIdNot(Subject subject, Grade grade, String name, Long id);

    Optional<Chapter> findBySubjectAndGradeAndUnspecifiedTrue(Subject subject, Grade grade);

    // Highest number among the normal chapters of a subject and grade
    @Query("select coalesce(max(c.position), 0) from Chapter c "
            + "where c.subject = :subject and c.grade = :grade and c.unspecified = false")
    int maxPosition(@Param("subject") Subject subject, @Param("grade") Grade grade);
}
