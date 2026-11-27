package com.example.education_platform.Config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Turns on @Scheduled methods (see TokenCleanupJob)
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
