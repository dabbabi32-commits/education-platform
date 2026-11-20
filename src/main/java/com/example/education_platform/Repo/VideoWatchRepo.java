package com.example.education_platform.Repo;

import com.example.education_platform.Model.VideoWatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface VideoWatchRepo extends JpaRepository<VideoWatch, Long> {

    boolean existsByUserIdAndVideoId(Long userId, Long videoId);

    @Query("select w.videoId from VideoWatch w where w.userId = :userId")
    List<Long> findVideoIdsByUserId(@Param("userId") Long userId);

    void deleteByVideoId(Long videoId);

    void deleteByUserId(Long userId);

    // null if the student has not watched anything yet
    @Query("select max(w.watchedAt) from VideoWatch w where w.userId = :userId")
    Instant lastWatchedAt(@Param("userId") Long userId);
}
