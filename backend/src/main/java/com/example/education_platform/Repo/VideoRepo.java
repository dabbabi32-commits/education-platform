package com.example.education_platform.Repo;

import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.Video;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface VideoRepo extends JpaRepository<Video, Long> {

    // In the order students watch them inside a chapter: by position, then by upload order
    @Query("select v from Video v where (:subject is null or v.subject = :subject) order by v.position asc, v.id asc")
    List<Video> search(@Param("subject") Subject subject);

    // The videos of one chapter, in the order a student has to watch them
    List<Video> findAllByChapterIdOrderByPositionAscIdAsc(Long chapterId);

    List<Video> findAllByChapterIdIn(Collection<Long> chapterIds);

    // Videos of a subject and grade that are in no chapter (old videos from before the chapters existed)
    List<Video> findAllBySubjectAndGradeAndChapterIsNull(Subject subject, Grade grade);

    @Query("select coalesce(max(v.position), 0) from Video v where v.chapter.id = :chapterId")
    int maxPosition(@Param("chapterId") Long chapterId);

    boolean existsByUploaderId(Long uploaderId);

    boolean existsByChapterId(Long chapterId);
}
