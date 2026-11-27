package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.DTO.Dtos.OfferRequest;
import com.example.education_platform.DTO.Dtos.PriceInfo;
import com.example.education_platform.Model.Offer;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.SubjectPrice;
import com.example.education_platform.Model.User;
import com.example.education_platform.Repo.OfferRepo;
import com.example.education_platform.Repo.SubjectPriceRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

// The price of a month of each subject, and the offers shown in the banner. Edited by the admin.
@Service
@RequiredArgsConstructor
public class PriceImpl {

    private final SubjectPriceRepo priceRepo;
    private final OfferRepo offerRepo;
    private final ChangeLogImpl changeLog;

    @Value("${app.currency:TND}")
    private String currency;

    public String currency() {
        return currency;
    }

    // One entry per subject that needs a subscription. The amount is null while the admin has not set it.
    @Transactional(readOnly = true)
    public List<PriceInfo> prices() {
        return SubscriptionImpl.SUBJECTS.stream()
                .map(subject -> new PriceInfo(subject,
                        priceRepo.findById(subject).map(SubjectPrice::getAmount).orElse(null)))
                .toList();
    }

    @Transactional
    public void setPrice(User admin, Subject subject, BigDecimal amount) {
        if (!SubscriptionImpl.SUBJECTS.contains(subject)) {
            throw new IllegalArgumentException("The subject " + subject + " is free: it has no price");
        }
        SubjectPrice price = priceRepo.findById(subject).orElseGet(() -> {
            SubjectPrice created = new SubjectPrice();
            created.setSubject(subject);
            return created;
        });
        price.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        priceRepo.save(price);
        changeLog.record(admin, subject, null, "Set the price of " + subject.name().toLowerCase()
                + " to " + price.getAmount() + " " + currency + " per month");
    }

    @Transactional(readOnly = true)
    public List<Offer> activeOffers() {
        return offerRepo.findAllByActiveTrueOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public List<Offer> allOffers() {
        return offerRepo.findAllByOrderByIdAsc();
    }

    @Transactional
    public Offer createOffer(User admin, OfferRequest req) {
        Offer offer = new Offer();
        apply(offer, req);
        offer.setCreatedAt(Instant.now());
        Offer saved = offerRepo.save(offer);
        changeLog.record(admin, null, null, "Created the offer \"" + saved.getTitle() + "\"");
        return saved;
    }

    @Transactional
    public Offer updateOffer(User admin, Long id, OfferRequest req) {
        Offer offer = find(id);
        apply(offer, req);
        changeLog.record(admin, null, null, "Edited the offer \"" + offer.getTitle() + "\"");
        return offer;
    }

    @Transactional
    public void deleteOffer(User admin, Long id) {
        Offer offer = find(id);
        offerRepo.delete(offer);
        changeLog.record(admin, null, null, "Deleted the offer \"" + offer.getTitle() + "\"");
    }

    private void apply(Offer offer, OfferRequest req) {
        offer.setTitle(req.title().trim());
        offer.setDescription(req.description() == null ? "" : req.description().trim());
        offer.setActive(req.active());
    }

    private Offer find(Long id) {
        return offerRepo.findById(id).orElseThrow(() -> new NoSuchElementException("Offer " + id + " not found"));
    }
}
