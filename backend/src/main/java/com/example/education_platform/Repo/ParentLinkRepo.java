package com.example.education_platform.Repo;

import com.example.education_platform.Model.ParentLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ParentLinkRepo extends JpaRepository<ParentLink, Long> {
    Optional<ParentLink> findByStudentId(Long studentId);
    List<ParentLink> findAllByParentIdOrderByCreatedAtAsc(Long parentId);
    boolean existsByStudentId(Long studentId);
    long countByParentId(Long parentId);
    void deleteByParentIdOrStudentId(Long parentId, Long studentId);
}
