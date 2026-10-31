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

    @Query("select v from Video v where (:subject is null or v.subject = :subject) order by v.createdAt desc")
    List<Video> search(@Param("subject") Subject subject);

    boolean existsByUploaderId(Long uploaderId);

    // Videos that list the given video as a prerequisite
    List<Video> findAllByPrerequisitesContaining(Video prerequisite);
}
