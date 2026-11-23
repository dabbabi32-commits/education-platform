package com.example.education_platform.Controller;

import com.example.education_platform.DTO.Dtos.OfferRequest;
import com.example.education_platform.DTO.Dtos.OfferResponse;
import com.example.education_platform.Model.Offer;
import com.example.education_platform.Model.User;
import com.example.education_platform.ServiceImlpl.PriceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Admin: manage the offers (the students and parents only get the active ones, through /api/prices)
@RestController
@RequestMapping("/api/offers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class OfferController {

    private final PriceImpl priceImpl;

    @GetMapping
    public List<OfferResponse> all() {
        return priceImpl.allOffers().stream().map(OfferController::toResponse).toList();
    }

    @PostMapping
    public ResponseEntity<OfferResponse> create(@Valid @RequestBody OfferRequest req, @AuthenticationPrincipal User admin) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(priceImpl.createOffer(admin, req)));
    }

    @PutMapping("/{id}")
    public OfferResponse update(@PathVariable Long id, @Valid @RequestBody OfferRequest req,
                                @AuthenticationPrincipal User admin) {
        return toResponse(priceImpl.updateOffer(admin, id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal User admin) {
        priceImpl.deleteOffer(admin, id);
        return ResponseEntity.noContent().build();
    }

    private static OfferResponse toResponse(Offer o) {
        return new OfferResponse(o.getId(), o.getTitle(), o.getDescription(), o.isActive());
    }
}
