package com.example.education_platform.Controller;

import com.example.education_platform.DTO.Dtos.ArrangementRequest;
import com.example.education_platform.DTO.Dtos.ArrangementResult;
import com.example.education_platform.DTO.Dtos.ChangeLogEntry;
import com.example.education_platform.DTO.Dtos.ChapterResponse;
import com.example.education_platform.DTO.Dtos.CreateChapterRequest;
import com.example.education_platform.DTO.Dtos.RenameChapterRequest;
import com.example.education_platform.Model.Chapter;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.ServiceImlpl.ChangeLogImpl;
import com.example.education_platform.ServiceImlpl.ChapterImpl;
import com.example.education_platform.ServiceImlpl.CourseOrganizerImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chapters")
@RequiredArgsConstructor
public class ChapterController {

    private final ChapterImpl chapterImpl;
    private final CourseOrganizerImpl organizer;
    private final ChangeLogImpl changeLog;

    // Only admins create chapters. The position is the next free number for that subject and grade.
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ChapterResponse> create(@Valid @RequestBody CreateChapterRequest req,
                                                  @AuthenticationPrincipal User admin) {
        Chapter saved = chapterImpl.create(admin, req.name(), req.subject(), req.grade());
        return ResponseEntity.status(HttpStatus.CREATED).body(ChapterResponse.from(saved));
    }

    // Used by the upload page to choose a chapter (the Unspecified chapter comes last).
    // Students get their chapters through /api/videos/library.
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<ChapterResponse> list(@RequestParam(required = false) Subject subject,
                                      @RequestParam(required = false) Grade grade) {
        return chapterImpl.list(subject, grade).stream().map(ChapterResponse::from).toList();
    }

    // The new order of the chapters and the new place of the videos, for one subject and grade.
    // The page only calls this after the admin confirmed. 409 if the courses changed since the page was opened.
    @PutMapping("/arrangement")
    @PreAuthorize("hasRole('ADMIN')")
    public ArrangementResult arrange(@Valid @RequestBody ArrangementRequest req, @AuthenticationPrincipal User admin) {
        CourseOrganizerImpl.Result result = organizer.arrange(admin, req.subject(), req.grade(), req.chapters());
        return new ArrangementResult(result.changed(), result.summary());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ChapterResponse rename(@PathVariable Long id,
                                  @Valid @RequestBody RenameChapterRequest req,
                                  @AuthenticationPrincipal User admin) {
        return ChapterResponse.from(chapterImpl.rename(admin, id, req.name()));
    }

    // Only an empty chapter can be deleted (move its videos away first). The Unspecified chapter cannot be deleted.
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal User admin) {
        chapterImpl.delete(admin, id);
        return ResponseEntity.noContent().build();
    }

    // Who changed what: the 30 latest entries, for one subject and grade or for everything
    @GetMapping("/changes")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ChangeLogEntry> changes(@RequestParam(required = false) Subject subject,
                                        @RequestParam(required = false) Grade grade) {
        return changeLog.recent(subject, grade).stream()
                .map(e -> new ChangeLogEntry(e.getId(), e.getCreatedAt(), e.getActorName(), e.getDescription()))
                .toList();
    }
}
