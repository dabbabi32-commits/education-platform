package com.example.education_platform.Controller;

import com.example.education_platform.DTO.Dtos.ChildProgress;
import com.example.education_platform.DTO.Dtos.LinkedAccountResponse;
import com.example.education_platform.DTO.Dtos.PairingCodeRequest;
import com.example.education_platform.DTO.Dtos.PairingCodeResponse;
import com.example.education_platform.DTO.Dtos.PairingPreview;
import com.example.education_platform.Model.User;
import com.example.education_platform.ServiceImlpl.PairingImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Linking a parent with a student: one of them creates a code, the other enters it and confirms
@RestController
@RequestMapping("/api/pairing")
@RequiredArgsConstructor
public class PairingController {

    private final PairingImpl pairingImpl;

    // Step 1: show a code (or its QR code) to the other person. Valid for a few minutes, usable once.
    @PostMapping("/code")
    @PreAuthorize("hasAnyRole('STUDENT','PARENT')")
    public PairingCodeResponse createCode(@AuthenticationPrincipal User me) {
        PairingImpl.Code code = pairingImpl.createCode(me);
        return new PairingCodeResponse(code.code(), code.expiresAt());
    }

    // Step 2: the other person enters the code and sees who owns it. Nothing is linked yet.
    @PostMapping("/preview")
    @PreAuthorize("hasAnyRole('STUDENT','PARENT')")
    public PairingPreview preview(@Valid @RequestBody PairingCodeRequest req, @AuthenticationPrincipal User me) {
        return pairingImpl.preview(me, req.code());
    }

    // Step 3: the other person confirms. Now the two accounts are linked.
    @PostMapping("/confirm")
    @PreAuthorize("hasAnyRole('STUDENT','PARENT')")
    public LinkedAccountResponse confirm(@Valid @RequestBody PairingCodeRequest req, @AuthenticationPrincipal User me) {
        return pairingImpl.confirm(me, req.code());
    }

    // A student gets their parent (0 or 1). A parent gets their students (0 to 4).
    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT','PARENT')")
    public List<LinkedAccountResponse> list(@AuthenticationPrincipal User me) {
        return pairingImpl.list(me);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT','PARENT','ADMIN')")
    public ResponseEntity<Void> unlink(@PathVariable Long id, @AuthenticationPrincipal User me) {
        pairingImpl.unlink(me, id);
        return ResponseEntity.noContent().build();
    }

    // The progress of each linked student (counts only)
    @GetMapping("/children")
    @PreAuthorize("hasRole('PARENT')")
    public List<ChildProgress> children(@AuthenticationPrincipal User me) {
        return pairingImpl.children(me);
    }
}
