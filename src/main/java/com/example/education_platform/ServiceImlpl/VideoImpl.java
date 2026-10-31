package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.DTO.Dtos.CreateVideoRequest;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.Model.Video;
import com.example.education_platform.Model.VideoWatch;
import com.example.education_platform.Repo.VideoRepo;
import com.example.education_platform.Repo.VideoWatchRepo;
import com.example.education_platform.Service.VideoAccessException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VideoImpl {

    public record StreamInfo(Resource resource, String contentType) {}

    private final VideoRepo videoRepo;
    private final VideoWatchRepo watchRepo;
    private final VideoStorageImpl storage;
    private final PlaybackTokenImpl playbackTokens;

    @Transactional
    public Video upload(User uploader, CreateVideoRequest meta, MultipartFile file) {
        // Check everything BEFORE writing the file, so a bad request leaves nothing behind
        Set<Video> prerequisites = new HashSet<>();
        if (meta.prerequisiteIds() != null) {
            for (Long id : new HashSet<>(meta.prerequisiteIds())) {
                prerequisites.add(videoRepo.findById(id).orElseThrow(
                        () -> new IllegalArgumentException("Prerequisite video " + id + " does not exist")));
            }
        }

        VideoStorageImpl.Stored stored = storage.store(file);
        try {
            Video video = new Video();
            video.setTitle(meta.title().trim());
            video.setDescription(meta.description() == null ? "" : meta.description().trim());
            video.setSubject(meta.subject());
            video.setGrade(meta.grade());
            video.setUploader(uploader);
            video.setPrerequisites(prerequisites);
            video.setStoredFileName(stored.fileName());
            video.setContentType(stored.contentType());
            video.setSizeBytes(stored.size());
            video.setCreatedAt(Instant.now());
            return videoRepo.save(video);
        } catch (RuntimeException e) {
            storage.delete(stored.fileName()); // do not leave an orphan file if the database refused it
            throw e;
        }
    }

    // A video for grade ALL shows up whatever grade is asked for
    @Transactional(readOnly = true)
    public List<Video> list(Subject subject, Grade grade) {
        List<Video> videos = videoRepo.search(subject);
        if (grade == null || grade == Grade.ALL) {
            return videos;
        }
        return videos.stream()
                .filter(v -> v.getGrade() == grade || v.getGrade() == Grade.ALL)
                .toList();
    }

    @Transactional(readOnly = true)
    public Video get(Long id) {
        return videoRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Video " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public Set<Long> watchedIds(Long userId) {
        return new HashSet<>(watchRepo.findVideoIdsByUserId(userId));
    }

    @Transactional(readOnly = true)
    public List<Video> watchedVideos(Long userId) {
        return videoRepo.findAllById(watchRepo.findVideoIdsByUserId(userId));
    }

    // Step 1 of watching: the server checks the prerequisites, then hands out a short-lived link
    @Transactional(readOnly = true)
    public PlaybackTokenImpl.Token startPlayback(User user, Long videoId) {
        Video video = get(videoId);
        requireUnlocked(user, video);
        return playbackTokens.create(user.getId(), videoId);
    }

    // Step 2: the player uses that link to download the file (with Range support, so seeking works)
    @Transactional(readOnly = true)
    public StreamInfo open(Long videoId, String token) {
        if (token == null || !playbackTokens.isValidFor(token, videoId)) {
            throw new VideoAccessException("PLAYBACK_LINK_INVALID", "This video link is invalid or has expired");
        }
        Video video = get(videoId);
        return new StreamInfo(storage.load(video.getStoredFileName()), video.getContentType());
    }

    // Called by the player when the video ends. Students only: it is what unlocks the next videos.
    @Transactional
    public void markWatched(User student, Long videoId) {
        Video video = get(videoId);
        requireUnlocked(student, video);
        if (!watchRepo.existsByUserIdAndVideoId(student.getId(), videoId)) {
            VideoWatch watch = new VideoWatch();
            watch.setUserId(student.getId());
            watch.setVideoId(videoId);
            watch.setWatchedAt(Instant.now());
            watchRepo.save(watch);
        }
    }

    @Transactional
    public void delete(User actor, Long id) {
        Video video = get(id);
        boolean isOwner = video.getUploader().getId().equals(actor.getId());
        if (actor.getRole() != Role.ADMIN && !isOwner) {
            throw new VideoAccessException("NOT_YOUR_VIDEO", "You can only delete your own videos");
        }
        List<Video> dependents = videoRepo.findAllByPrerequisitesContaining(video);
        if (!dependents.isEmpty()) {
            throw new IllegalArgumentException("This video is a prerequisite of: " + titles(dependents)
                    + ". Delete those videos first.");
        }
        watchRepo.deleteByVideoId(id);
        videoRepo.delete(video);
        storage.delete(video.getStoredFileName());
    }

    // Prerequisites that this set of watched videos does not cover yet
    public List<Video> missingPrerequisites(Video video, Set<Long> watchedIds) {
        return video.getPrerequisites().stream()
                .filter(p -> !watchedIds.contains(p.getId()))
                .sorted(Comparator.comparing(Video::getTitle))
                .toList();
    }

    // Only students are held back by prerequisites: teachers and admins can watch anything
    private void requireUnlocked(User user, Video video) {
        if (user.getRole() != Role.STUDENT) {
            return;
        }
        List<Video> missing = missingPrerequisites(video, watchedIds(user.getId()));
        if (!missing.isEmpty()) {
            throw new VideoAccessException("PREREQUISITES_MISSING",
                    "Watch these videos first: " + titles(missing));
        }
    }

    private static String titles(List<Video> videos) {
        return videos.stream().map(Video::getTitle).collect(Collectors.joining(", "));
    }
}
