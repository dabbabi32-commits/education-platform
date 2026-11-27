package com.example.education_platform.Controller;

import com.example.education_platform.DTO.Dtos.GrantSubscriptionRequest;
import com.example.education_platform.DTO.Dtos.SubscriptionInfoResponse;
import com.example.education_platform.Model.User;
import com.example.education_platform.ServiceImlpl.SubscriptionImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Access of the students to the subjects (the payment itself is made outside the app)
@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionImpl subscriptions;

    // A student: where they stand for each subject (used for the banners and the home page)
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<SubscriptionInfoResponse> mine(@AuthenticationPrincipal User me) {
        return toResponses(subscriptions.infoFor(me.getId()));
    }

    // Admin: the subscriptions of any student
    @GetMapping("/student/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SubscriptionInfoResponse> ofStudent(@PathVariable Long id) {
        return toResponses(subscriptions.infoFor(id));
    }

    // Admin: starts a subscription, or renews it (also in advance), for 1 to 12 months
    @PostMapping("/grant")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SubscriptionInfoResponse> grant(@Valid @RequestBody GrantSubscriptionRequest req,
                                                @AuthenticationPrincipal User admin) {
        return toResponses(subscriptions.grant(admin, req.studentId(), req.subject(), req.months()));
    }

    // Admin: ends a subscription now (for example one granted by mistake)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SubscriptionInfoResponse> cancel(@PathVariable Long id, @AuthenticationPrincipal User admin) {
        return toResponses(subscriptions.cancel(admin, id));
    }

    private static List<SubscriptionInfoResponse> toResponses(List<SubscriptionImpl.Info> infos) {
        return infos.stream()
                .map(i -> new SubscriptionInfoResponse(i.id(), i.subject(), i.state(), i.lastDay(), i.daysLeft(), i.daysSinceEnd()))
                .toList();
    }
}
