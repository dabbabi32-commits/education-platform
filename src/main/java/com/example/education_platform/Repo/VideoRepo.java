package com.example.education_platform.Repo;

import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.Video;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VideoRepo extends JpaRepository<Video, Long> {

    // Oldest first: that is the order videos appear in inside a chapter
    @Query("select v from Video v where (:subject is null or v.subject = :subject) order by v.createdAt asc, v.id asc")
    List<Video> search(@Param("subject") Subject subject);

    // The videos of one chapter, in the order a student has to watch them
    List<Video> findAllByChapterIdOrderByCreatedAtAscIdAsc(Long chapterId);

    boolean existsByUploaderId(Long uploaderId);

    boolean existsByChapterId(Long chapterId);
}
