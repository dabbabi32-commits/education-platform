package com.example.education_platform.Controller;

import com.example.education_platform.DTO.Dtos.OfferResponse;
import com.example.education_platform.DTO.Dtos.PricesResponse;
import com.example.education_platform.DTO.Dtos.UpdatePriceRequest;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.ServiceImlpl.PriceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

// Prices per month for each subject, and the active offers: visible to every logged-in person
@RestController
@RequestMapping("/api/prices")
@RequiredArgsConstructor
public class PriceController {

    private final PriceImpl priceImpl;

    @GetMapping
    public PricesResponse get() {
        return new PricesResponse(priceImpl.currency(), priceImpl.prices(),
                priceImpl.activeOffers().stream()
                        .map(o -> new OfferResponse(o.getId(), o.getTitle(), o.getDescription(), o.isActive()))
                        .toList());
    }

    // Admin: the price of one month of a subject
    @PutMapping("/{subject}")
    @PreAuthorize("hasRole('ADMIN')")
    public PricesResponse setPrice(@PathVariable Subject subject,
                                   @Valid @RequestBody UpdatePriceRequest req,
                                   @AuthenticationPrincipal User admin) {
        priceImpl.setPrice(admin, subject, req.amount());
        return get();
    }
}
