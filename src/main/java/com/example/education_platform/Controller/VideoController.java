package com.example.education_platform.Controller;

import com.example.education_platform.DTO.Dtos.CreateVideoRequest;
import com.example.education_platform.DTO.Dtos.PlaybackResponse;
import com.example.education_platform.DTO.Dtos.VideoResponse;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Role;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.Model.Video;
import com.example.education_platform.ServiceImlpl.PlaybackTokenImpl;
import com.example.education_platform.ServiceImlpl.VideoImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/videos")
@RequiredArgsConstructor
public class VideoController {

    private final VideoImpl videoImpl;

    // ---- upload and delete: teachers and admins ----

    // multipart/form-data with two parts: "metadata" (JSON) and "file" (the video)
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<VideoResponse> upload(@Valid @RequestPart("metadata") CreateVideoRequest metadata,
                                                @RequestPart("file") MultipartFile file,
                                                @AuthenticationPrincipal User uploader) {
        Video saved = videoImpl.upload(uploader, metadata, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved, uploader));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal User actor) {
        videoImpl.delete(actor, id);
        return ResponseEntity.noContent().build();
    }

    // ---- browsing: students, teachers and admins (parents are not included for now) ----

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
    public List<VideoResponse> list(@RequestParam(required = false) Subject subject,
                                    @RequestParam(required = false) Grade grade,
                                    @AuthenticationPrincipal User viewer) {
        return toResponses(videoImpl.list(subject, grade), viewer);
    }

    // The videos this student has already watched
    @GetMapping("/watched")
    @PreAuthorize("hasRole('STUDENT')")
    public List<VideoResponse> watched(@AuthenticationPrincipal User student) {
        return toResponses(videoImpl.watchedVideos(student.getId()), student);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
    public VideoResponse get(@PathVariable Long id, @AuthenticationPrincipal User viewer) {
        return toResponse(videoImpl.get(id), viewer);
    }

    // ---- watching ----

    // Checks the prerequisites (403 PREREQUISITES_MISSING) and returns a short-lived token for the video link
    @PostMapping("/{id}/playback")
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
    public PlaybackResponse startPlayback(@PathVariable Long id, @AuthenticationPrincipal User viewer) {
        PlaybackTokenImpl.Token token = videoImpl.startPlayback(viewer, id);
        return new PlaybackResponse(token.value(), token.expiresAt());
    }

    // The video file itself. It has no Authorization header (a <video> element cannot send one),
    // so access is decided by the signed token in the link. Range requests make seeking work.
    @GetMapping("/{id}/stream")
    public ResponseEntity<Resource> stream(@PathVariable Long id, @RequestParam String token) {
        VideoImpl.StreamInfo info = videoImpl.open(id, token);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(info.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(info.resource());
    }

    // Called when a student reaches the end of a video: this unlocks the videos that need it
    @PostMapping("/{id}/watched")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Void> markWatched(@PathVariable Long id, @AuthenticationPrincipal User student) {
        videoImpl.markWatched(student, id);
        return ResponseEntity.noContent().build();
    }

    // ---- helpers ----

    // Only students have a watch history and are held back by prerequisites
    private VideoResponse toResponse(Video video, User viewer) {
        boolean student = viewer.getRole() == Role.STUDENT;
        Set<Long> watched = student ? videoImpl.watchedIds(viewer.getId()) : Set.of();
        return VideoResponse.from(video, watched, student);
    }

    private List<VideoResponse> toResponses(List<Video> videos, User viewer) {
        boolean student = viewer.getRole() == Role.STUDENT;
        Set<Long> watched = student ? videoImpl.watchedIds(viewer.getId()) : Set.of();
        return videos.stream().map(v -> VideoResponse.from(v, watched, student)).toList();
    }
}
