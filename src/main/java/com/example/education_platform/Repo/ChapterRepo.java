package com.example.education_platform.Repo;

import com.example.education_platform.Model.Chapter;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChapterRepo extends JpaRepository<Chapter, Long> {

    // Both filters are optional. Ordered the way the sidebar shows them.
    @Query("select c from Chapter c where (:subject is null or c.subject = :subject) "
            + "and (:grade is null or c.grade = :grade) order by c.subject, c.grade, c.position")
    List<Chapter> search(@Param("subject") Subject subject, @Param("grade") Grade grade);

    boolean existsBySubjectAndGradeAndNameIgnoreCase(Subject subject, Grade grade, String name);

    @Query("select coalesce(max(c.position), 0) from Chapter c where c.subject = :subject and c.grade = :grade")
    int maxPosition(@Param("subject") Subject subject, @Param("grade") Grade grade);
}
