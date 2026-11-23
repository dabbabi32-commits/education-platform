package com.example.education_platform.Repo;

import com.example.education_platform.Model.Offer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OfferRepo extends JpaRepository<Offer, Long> {
    List<Offer> findAllByOrderByIdAsc();
    List<Offer> findAllByActiveTrueOrderByIdAsc();
}
