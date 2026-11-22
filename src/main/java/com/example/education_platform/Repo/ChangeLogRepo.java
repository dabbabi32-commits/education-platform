package com.example.education_platform.Repo;

import com.example.education_platform.Model.ChangeLog;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChangeLogRepo extends JpaRepository<ChangeLog, Long> {
    List<ChangeLog> findTop30ByOrderByCreatedAtDescIdDesc();
    List<ChangeLog> findTop30BySubjectAndGradeOrderByCreatedAtDescIdDesc(Subject subject, Grade grade);
}
