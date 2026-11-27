package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Model.Chapter;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.Model.Video;
import com.example.education_platform.Repo.ChapterRepo;
import com.example.education_platform.Repo.VideoRepo;
import com.example.education_platform.Service.DuplicateAccountException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class ChapterImpl {

    private static final String UNSPECIFIED_NAME = "Unspecified";
    private static final List<Subject> SUBJECTS_WITH_CHAPTERS = List.of(Subject.MATH, Subject.PHYSICS);
    private static final List<Grade> SCHOOL_GRADES = List.of(Grade.GRADE_7, Grade.GRADE_8, Grade.GRADE_9);

    private final ChapterRepo chapterRepo;
    private final VideoRepo videoRepo;
    private final ChangeLogImpl changeLog;

    @Transactional
    public Chapter create(User admin, String name, Subject subject, Grade grade) {
        if (subject == Subject.OTHER) {
            throw new IllegalArgumentException("Chapters exist only for subjects other than OTHER");
        }
        if (grade == Grade.ALL) {
            throw new IllegalArgumentException("A chapter belongs to one specific grade, not ALL");
        }
        String cleanName = name.trim();
        if (chapterRepo.existsBySubjectAndGradeAndNameIgnoreCase(subject, grade, cleanName)) {
            throw new DuplicateAccountException(
                    "A chapter named '" + cleanName + "' already exists for this subject and grade");
        }

        Chapter chapter = new Chapter();
        chapter.setName(cleanName);
        chapter.setSubject(subject);
        chapter.setGrade(grade);
        chapter.setPosition(chapterRepo.maxPosition(subject, grade) + 1); // the next number in this subject and grade
        chapter.setCreatedAt(Instant.now());
        Chapter saved = chapterRepo.save(chapter);
        changeLog.record(admin, subject, grade, "Created the chapter \"" + cleanName + "\"");
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Chapter> list(Subject subject, Grade grade) {
        return chapterRepo.search(subject, grade);
    }

    @Transactional
    public Chapter rename(User admin, Long id, String name) {
        Chapter chapter = find(id);
        if (chapter.isUnspecified()) {
            throw new IllegalArgumentException("The Unspecified chapter cannot be renamed");
        }
        String cleanName = name.trim();
        String oldName = chapter.getName();
        if (!cleanName.equals(oldName)) {
            if (chapterRepo.existsBySubjectAndGradeAndNameIgnoreCaseAndIdNot(
                    chapter.getSubject(), chapter.getGrade(), cleanName, id)) {
                throw new DuplicateAccountException(
                        "A chapter named '" + cleanName + "' already exists for this subject and grade");
            }
            chapter.setName(cleanName);
            changeLog.record(admin, chapter.getSubject(), chapter.getGrade(),
                    "Renamed the chapter \"" + oldName + "\" to \"" + cleanName + "\"");
        }
        return chapter;
    }

    @Transactional
    public void delete(User admin, Long id) {
        Chapter chapter = find(id);
        if (chapter.isUnspecified()) {
            throw new IllegalArgumentException("The Unspecified chapter cannot be deleted");
        }
        if (videoRepo.existsByChapterId(id)) {
            throw new IllegalArgumentException(
                    "This chapter still contains videos. Move them to another chapter (or to Unspecified) first.");
        }
        chapterRepo.delete(chapter);
        changeLog.record(admin, chapter.getSubject(), chapter.getGrade(),
                "Deleted the chapter \"" + chapter.getName() + "\"");
    }

    // Run at every startup (see CourseStructureInitializer):
    //  1. every subject and grade has its "Unspecified" chapter,
    //  2. old videos that are in no chapter go into the Unspecified chapter of their subject and grade,
    //  3. the videos of every chapter get the numbers 1, 2, 3... (keeping the order they already had).
    @Transactional
    public void prepareStructure() {
        for (Subject subject : SUBJECTS_WITH_CHAPTERS) {
            for (Grade grade : SCHOOL_GRADES) {
                Chapter unspecified = chapterRepo.findBySubjectAndGradeAndUnspecifiedTrue(subject, grade)
                        .orElseGet(() -> createUnspecified(subject, grade));
                for (Video video : videoRepo.findAllBySubjectAndGradeAndChapterIsNull(subject, grade)) {
                    video.setChapter(unspecified);
                }
            }
        }
        for (Chapter chapter : chapterRepo.findAll()) {
            int expected = 1;
            for (Video video : videoRepo.findAllByChapterIdOrderByPositionAscIdAsc(chapter.getId())) {
                if (video.getPosition() != expected) {
                    video.setPosition(expected);
                }
                expected++;
            }
        }
    }

    private Chapter createUnspecified(Subject subject, Grade grade) {
        String name = UNSPECIFIED_NAME;
        if (chapterRepo.existsBySubjectAndGradeAndNameIgnoreCase(subject, grade, name)) {
            name = UNSPECIFIED_NAME + " (not sorted)"; // a normal chapter already has that name
        }
        Chapter chapter = new Chapter();
        chapter.setName(name);
        chapter.setSubject(subject);
        chapter.setGrade(grade);
        chapter.setPosition(0);
        chapter.setUnspecified(true);
        chapter.setCreatedAt(Instant.now());
        return chapterRepo.save(chapter);
    }

    private Chapter find(Long id) {
        return chapterRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Chapter " + id + " not found"));
    }
}
