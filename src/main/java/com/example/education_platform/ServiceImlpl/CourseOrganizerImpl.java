package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.DTO.Dtos.ChapterArrangement;
import com.example.education_platform.Model.Chapter;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.Model.Video;
import com.example.education_platform.Repo.ChapterRepo;
import com.example.education_platform.Repo.VideoRepo;
import com.example.education_platform.Service.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// Saves the new order of the chapters and the new place of the videos of ONE subject and ONE grade.
// The page sends the whole arrangement it shows. Everything is checked and saved in one transaction:
// either all of it is saved, or nothing.
@Service
@RequiredArgsConstructor
public class CourseOrganizerImpl {

    public record Result(boolean changed, String summary) {}

    private final ChapterRepo chapterRepo;
    private final VideoRepo videoRepo;
    private final ChangeLogImpl changeLog;

    @Transactional
    public Result arrange(User admin, Subject subject, Grade grade, List<ChapterArrangement> requested) {
        if (subject == Subject.OTHER || grade == Grade.ALL) {
            throw new IllegalArgumentException("Only a subject with chapters and one specific grade can be organized");
        }

        List<Chapter> chapters = chapterRepo.search(subject, grade); // normal chapters in order, Unspecified last
        Map<Long, Chapter> chapterById = new LinkedHashMap<>();
        for (Chapter chapter : chapters) {
            chapterById.put(chapter.getId(), chapter);
        }

        // The page shows the courses as they were when it was opened. If somebody changed them since,
        // saving would overwrite their work with an old picture: refuse and ask to reload.
        List<Long> requestedChapterIds = requested.stream().map(ChapterArrangement::chapterId).toList();
        if (!sameIds(chapterById.keySet(), requestedChapterIds)) {
            throw new ConflictException("The chapters changed since you opened this page. Reload the page and try again.");
        }

        List<Video> videos = chapterById.isEmpty() ? List.of() : videoRepo.findAllByChapterIdIn(chapterById.keySet());
        Map<Long, Video> videoById = new HashMap<>();
        for (Video video : videos) {
            videoById.put(video.getId(), video);
        }
        List<Long> requestedVideoIds = requested.stream().flatMap(a -> a.videoIds().stream()).toList();
        if (!sameIds(videoById.keySet(), requestedVideoIds)) {
            throw new ConflictException("The videos changed since you opened this page. Reload the page and try again.");
        }

        // How things are now (needed for the summary)
        Map<Long, Long> chapterBefore = new HashMap<>();
        Map<Long, List<Long>> orderBefore = new HashMap<>();
        videos.stream()
                .sorted(Comparator.comparingInt(Video::getPosition).thenComparing(Video::getId))
                .forEach(v -> {
                    chapterBefore.put(v.getId(), v.getChapter().getId());
                    orderBefore.computeIfAbsent(v.getChapter().getId(), k -> new ArrayList<>()).add(v.getId());
                });
        List<Long> chapterOrderBefore = chapters.stream().filter(c -> !c.isUnspecified()).map(Chapter::getId).toList();

        // Apply the new arrangement
        List<Long> chapterOrderAfter = new ArrayList<>();
        int chapterPosition = 1;
        for (ChapterArrangement arrangement : requested) {
            Chapter chapter = chapterById.get(arrangement.chapterId());
            if (!chapter.isUnspecified()) { // the Unspecified chapter always stays last
                chapter.setPosition(chapterPosition++);
                chapterOrderAfter.add(chapter.getId());
            }
            int videoPosition = 1;
            for (Long videoId : arrangement.videoIds()) {
                Video video = videoById.get(videoId);
                video.setChapter(chapter);
                video.setPosition(videoPosition++);
            }
        }

        // What changed, in words
        List<String> lines = new ArrayList<>();
        if (!chapterOrderBefore.equals(chapterOrderAfter)) {
            lines.add("chapter order is now " + chapterOrderAfter.stream()
                    .map(id -> chapterById.get(id).getName())
                    .collect(Collectors.joining(", ")));
        }
        for (ChapterArrangement arrangement : requested) {
            Chapter target = chapterById.get(arrangement.chapterId());
            for (Long videoId : arrangement.videoIds()) {
                Long from = chapterBefore.get(videoId);
                if (!from.equals(target.getId())) {
                    lines.add("\"" + videoById.get(videoId).getTitle() + "\" moved from "
                            + chapterById.get(from).getName() + " to " + target.getName());
                }
            }
            List<Long> before = orderBefore.getOrDefault(arrangement.chapterId(), List.of());
            List<Long> stayingBefore = before.stream().filter(arrangement.videoIds()::contains).toList();
            List<Long> stayingAfter = arrangement.videoIds().stream().filter(before::contains).toList();
            if (!stayingBefore.equals(stayingAfter)) {
                lines.add("videos reordered in " + target.getName());
            }
        }

        if (lines.isEmpty()) {
            return new Result(false, "No change");
        }
        String summary = String.join("; ", lines);
        changeLog.record(admin, subject, grade, "Organized the courses: " + summary);
        return new Result(true, summary);
    }

    // Same ids, each one exactly once
    private static boolean sameIds(Set<Long> expected, List<Long> requested) {
        return requested.size() == expected.size() && new HashSet<>(requested).equals(expected);
    }
}
