package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Model.Chapter;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Subject;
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

    private final ChapterRepo chapterRepo;
    private final VideoRepo videoRepo;

    @Transactional
    public Chapter create(String name, Subject subject, Grade grade) {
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
        return chapterRepo.save(chapter);
    }

    @Transactional(readOnly = true)
    public List<Chapter> list(Subject subject, Grade grade) {
        return chapterRepo.search(subject, grade);
    }

    @Transactional
    public void delete(Long id) {
        Chapter chapter = chapterRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Chapter " + id + " not found"));
        if (videoRepo.existsByChapterId(id)) {
            throw new IllegalArgumentException("This chapter still contains videos. Delete its videos first.");
        }
        chapterRepo.delete(chapter);
    }
}
