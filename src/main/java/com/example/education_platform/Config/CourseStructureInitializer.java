package com.example.education_platform.Config;

import com.example.education_platform.ServiceImlpl.ChapterImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// At every startup: makes sure each subject and grade has its "Unspecified" chapter, puts old videos
// that are in no chapter into it, and numbers the videos of each chapter. Safe to run again and again.
@Component
@RequiredArgsConstructor
public class CourseStructureInitializer implements CommandLineRunner {

    private final ChapterImpl chapterImpl;

    @Override
    public void run(String... args) {
        chapterImpl.prepareStructure();
    }
}
