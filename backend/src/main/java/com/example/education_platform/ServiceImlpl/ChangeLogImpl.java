package com.example.education_platform.ServiceImlpl;

import com.example.education_platform.Model.ChangeLog;
import com.example.education_platform.Model.Grade;
import com.example.education_platform.Model.Subject;
import com.example.education_platform.Model.User;
import com.example.education_platform.Repo.ChangeLogRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

// Who changed what in the courses, and when
@Service
@RequiredArgsConstructor
public class ChangeLogImpl {

    private final ChangeLogRepo repo;

    @Transactional
    public void record(User actor, Subject subject, Grade grade, String description) {
        ChangeLog entry = new ChangeLog();
        entry.setCreatedAt(Instant.now());
        entry.setActorName(actor.getName());
        entry.setSubject(subject);
        entry.setGrade(grade);
        entry.setDescription(description.length() > 2000 ? description.substring(0, 1997) + "..." : description);
        repo.save(entry);
    }

    // The 30 latest entries, for one subject and grade or (if one of them is missing) for everything
    @Transactional(readOnly = true)
    public List<ChangeLog> recent(Subject subject, Grade grade) {
        if (subject != null && grade != null) {
            return repo.findTop30BySubjectAndGradeOrderByCreatedAtDescIdDesc(subject, grade);
        }
        return repo.findTop30ByOrderByCreatedAtDescIdDesc();
    }
}
