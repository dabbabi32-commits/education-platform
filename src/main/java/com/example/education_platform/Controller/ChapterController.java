package com.example.education_platform.Controller;

import com.example.education_platform.DTO.Dtos.ChapterResponse;
import com.example.education_platform.DTO.Dtos.CreateChapterRequest;
import com.example.education_platform.Model.Chapter;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.ServiceImlpl.ChapterImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chapters")
@RequiredArgsConstructor
public class ChapterController {

    private final ChapterImpl chapterImpl;

    // Only admins create chapters. The position is the next free number for that subject and grade.
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ChapterResponse> create(@Valid @RequestBody CreateChapterRequest req) {
        Chapter saved = chapterImpl.create(req.name(), req.subject(), req.grade());
        return ResponseEntity.status(HttpStatus.CREATED).body(ChapterResponse.from(saved));
    }

    // Used by the upload page to choose a chapter. Students get their chapters through /api/videos/library.
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<ChapterResponse> list(@RequestParam(required = false) Subject subject,
                                      @RequestParam(required = false) Grade grade) {
        return chapterImpl.list(subject, grade).stream().map(ChapterResponse::from).toList();
    }

    // Only an empty chapter can be deleted
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        chapterImpl.delete(id);
        return ResponseEntity.noContent().build();
    }
}
