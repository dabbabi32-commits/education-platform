package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.DTO.Dtos.CreateVideoRequest;
import com.example.education_platform.Model.AccountStatus;
import com.example.education_platform.Model.Chapter;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.Model.Video;
import com.example.education_platform.Model.VideoWatch;
import com.example.education_platform.Repo.ChapterRepo;
import com.example.education_platform.Repo.VideoRepo;
import com.example.education_platform.Repo.VideoWatchRepo;
import com.example.education_platform.Service.VideoAccessException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VideoImpl {

    public record StreamInfo(Resource resource, String contentType) {}

    // What the sidebar shows: chapters with their videos, plus the videos that have no chapter
    public record ChapterGroup(Chapter chapter, List<Video> videos) {}
    public record LibraryData(List<ChapterGroup> chapters, List<Video> otherVideos) {}

    private final VideoRepo videoRepo;
    private final ChapterRepo chapterRepo;
    private final VideoWatchRepo watchRepo;
    private final VideoStorageImpl storage;
    private final PlaybackTokenImpl playbackTokens;
    private final ChangeLogImpl changeLog;
    private final SubscriptionImpl subscriptions;

    @Transactional
    public Video upload(User uploader, CreateVideoRequest meta, MultipartFile file) {
        // Check everything BEFORE writing the file, so a bad request leaves nothing behind
        Chapter chapter = null;
        if (meta.subject() == Subject.OTHER) {
            if (meta.chapterId() != null) {
                throw new IllegalArgumentException("Videos with the subject OTHER do not belong to a chapter");
            }
        } else {
            if (meta.chapterId() == null) {
                throw new IllegalArgumentException("Please choose a chapter: every subject except OTHER needs one");
            }
            chapter = chapterRepo.findById(meta.chapterId())
                    .orElseThrow(() -> new IllegalArgumentException("The chapter does not exist"));
            if (chapter.getSubject() != meta.subject() || chapter.getGrade() != meta.grade()) {
                throw new IllegalArgumentException("The chapter belongs to a different subject or grade");
            }
        }

        VideoStorageImpl.Stored stored = storage.store(file);
        try {
            Video video = new Video();
            video.setTitle(meta.title().trim());
            video.setDescription(meta.description() == null ? "" : meta.description().trim());
            video.setSubject(meta.subject());
            video.setGrade(meta.grade());
            video.setChapter(chapter);
            video.setUploader(uploader);
            video.setStoredFileName(stored.fileName());
            video.setContentType(stored.contentType());
            video.setSizeBytes(stored.size());
            video.setCreatedAt(Instant.now());
            // A new video goes last in its chapter (the admin can move it later)
            video.setPosition(chapter == null ? 0 : videoRepo.maxPosition(chapter.getId()) + 1);
            return videoRepo.save(video);
        } catch (RuntimeException e) {
            storage.delete(stored.fileName()); // do not leave an orphan file if the database refused it
            throw e;
        }
    }

    // Students only ever get THEIR grade (plus videos for ALL grades that have no chapter).
    // Teachers and admins can filter by grade and subject. A student without a grade sees nothing.
    @Transactional(readOnly = true)
    public LibraryData library(User viewer, Subject subject, Grade grade) {
        Grade filterGrade = (grade == Grade.ALL) ? null : grade;
        if (viewer.getRole() == Role.STUDENT) {
            filterGrade = studentGrade(viewer);
            if (filterGrade == null) {
                return new LibraryData(List.of(), List.of());
            }
        }
        final Grade gradeFilter = filterGrade;

        // A student only gets the subjects they have a running subscription for, plus the OTHER videos.
        // null = no restriction (teachers and admins).
        final Set<Subject> subscribed = viewer.getRole() == Role.STUDENT
                ? subscriptions.activeSubjects(viewer.getId())
                : null;

        List<Chapter> chapters = (subject == Subject.OTHER)
                ? List.of()
                : chapterRepo.search(subject, gradeFilter).stream()
                        // Students do not see the "Unspecified" chapters (videos not sorted yet, or outdated)
                        .filter(c -> !(viewer.getRole() == Role.STUDENT && c.isUnspecified()))
                        .filter(c -> subscribed == null || subscribed.contains(c.getSubject()))
                        .toList();

        Map<Long, List<Video>> byChapter = new HashMap<>();
        List<Video> other = new ArrayList<>();
        for (Video video : videoRepo.search(subject)) { // oldest first
            if (video.getChapter() != null) {
                byChapter.computeIfAbsent(video.getChapter().getId(), k -> new ArrayList<>()).add(video);
            } else if ((subscribed == null || video.getSubject() == Subject.OTHER || subscribed.contains(video.getSubject()))
                    && (gradeFilter == null || video.getGrade() == gradeFilter || video.getGrade() == Grade.ALL)) {
                other.add(video);
            }
        }

        List<ChapterGroup> groups = chapters.stream()
                .map(c -> new ChapterGroup(c, byChapter.getOrDefault(c.getId(), List.of())))
                .toList();
        return new LibraryData(groups, other);
    }

    // All videos (teachers and admins)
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

    // Like get(), but a student cannot open a video of another grade
    @Transactional(readOnly = true)
    public Video getFor(User viewer, Long id) {
        Video video = get(id);
        requireVisible(viewer, video);
        return video;
    }

    @Transactional(readOnly = true)
    public Set<Long> watchedIds(Long userId) {
        return new HashSet<>(watchRepo.findVideoIdsByUserId(userId));
    }

    @Transactional(readOnly = true)
    public List<Video> watchedVideos(Long userId) {
        return videoRepo.findAllById(watchRepo.findVideoIdsByUserId(userId));
    }

    // Step 1 of watching: the server checks grade, status and the order of the chapter, then hands out a short-lived link
    @Transactional(readOnly = true)
    public PlaybackTokenImpl.Token startPlayback(User user, Long videoId) {
        Video video = get(videoId);
        requireAccess(user, video);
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

    // Called by the player when the video ends. Students only: it is what unlocks the next video.
    @Transactional
    public void markWatched(User student, Long videoId) {
        Video video = get(videoId);
        requireAccess(student, video);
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
        watchRepo.deleteByVideoId(id);
        videoRepo.delete(video);
        storage.delete(video.getStoredFileName());
    }

    // Admin: rename a video or change its description. The file and the chapter are not touched.
    @Transactional
    public Video updateVideo(User admin, Long id, String title, String description) {
        Video video = get(id);
        String newTitle = title.trim();
        String newDescription = description == null ? "" : description.trim();
        String oldTitle = video.getTitle();
        boolean titleChanged = !newTitle.equals(oldTitle);
        boolean descriptionChanged = !newDescription.equals(video.getDescription());

        video.setTitle(newTitle);
        video.setDescription(newDescription);
        if (titleChanged) {
            changeLog.record(admin, video.getSubject(), video.getGrade(),
                    "Renamed the video \"" + oldTitle + "\" to \"" + newTitle + "\"");
        }
        if (descriptionChanged) {
            changeLog.record(admin, video.getSubject(), video.getGrade(),
                    "Changed the description of the video \"" + newTitle + "\"");
        }
        return video;
    }

    // The videos that come before this one in its chapter. Videos without a chapter have none.
    @Transactional(readOnly = true)
    public List<Video> previousVideos(Video video) {
        // Videos in no chapter, or in an Unspecified chapter, are never locked
        if (video.getChapter() == null || video.getChapter().isUnspecified()) {
            return List.of();
        }
        List<Video> previous = new ArrayList<>();
        for (Video v : videoRepo.findAllByChapterIdOrderByPositionAscIdAsc(video.getChapter().getId())) {
            if (v.getId().equals(video.getId())) {
                break;
            }
            previous.add(v);
        }
        return previous;
    }

    // The previous videos of the chapter that these watched videos do not cover: while there are some, the video is locked
    @Transactional(readOnly = true)
    public List<Video> blockedBy(Video video, Set<Long> watchedIds) {
        return previousVideos(video).stream()
                .filter(v -> !watchedIds.contains(v.getId()))
                .toList();
    }

    // The one grade of a student account (GRADE_7, GRADE_8 or GRADE_9), or null if none was set
    static Grade studentGrade(User user) {
        return user.getGrades().stream().filter(g -> g != Grade.ALL).findFirst().orElse(null);
    }

    // A student only sees videos of their own grade, or videos for ALL grades
    private void requireVisible(User viewer, Video video) {
        if (viewer.getRole() != Role.STUDENT) {
            return;
        }
        Grade grade = studentGrade(viewer);
        boolean allowed = grade != null && (video.getGrade() == grade || video.getGrade() == Grade.ALL);
        if (!allowed) {
            throw new VideoAccessException("NOT_YOUR_GRADE", "This video is not part of your grade");
        }
        // Videos waiting in an Unspecified chapter are not for students
        if (video.getChapter() != null && video.getChapter().isUnspecified()) {
            throw new VideoAccessException("NOT_AVAILABLE", "This video is not available yet");
        }
        // A subject needs a running subscription. The OTHER videos are open to everybody.
        if (video.getSubject() != Subject.OTHER
                && !subscriptions.activeSubjects(viewer.getId()).contains(video.getSubject())) {
            throw new VideoAccessException("NOT_SUBSCRIBED", "You are not subscribed to "
                    + subjectName(video.getSubject()) + ", or your subscription has ended. "
                    + "After you pay, an administrator unlocks it.");
        }
    }

    // Grade and status first, then the order of the chapter. Teachers and admins can watch anything.
    private void requireAccess(User user, Video video) {
        if (user.getRole() != Role.STUDENT) {
            return;
        }
        requireVisible(user, video);
        List<Video> blocked = blockedBy(video, watchedIds(user.getId()));
        if (!blocked.isEmpty()) {
            throw new VideoAccessException("PREVIOUS_VIDEOS_MISSING",
                    "Watch the previous videos of this chapter first: " + titles(blocked));
        }
    }

    private static String subjectName(Subject subject) {
        String name = subject.name().toLowerCase();
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static String titles(List<Video> videos) {
        return videos.stream().map(Video::getTitle).collect(Collectors.joining(", "));
    }
}
