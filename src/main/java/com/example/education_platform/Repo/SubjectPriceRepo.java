package com.example.education_platform.Repo;

import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.SubjectPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SubjectPriceRepo extends JpaRepository<SubjectPrice, Subject> {
}
