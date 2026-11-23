package com.example.education_platform.Config;

import com.example.education_platform.ServiceImlpl.SubscriptionImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Sends the "ends in 4 days" and "ended" emails, and updates the status of the students whose subscriptions ended.
// Runs 1 minute after startup, then 1 hour after each run finishes (app.subscription.check-interval).
// Also gives the students activated before subscriptions existed one month of each subject (see below).
@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionJob implements CommandLineRunner {

    private final SubscriptionImpl subscriptions;

    @Value("${app.subscription.migrate-legacy:true}")
    private boolean migrateLegacy;

    @Override
    public void run(String... args) {
        if (migrateLegacy) {
            int count = subscriptions.migrateLegacyActiveStudents();
            if (count > 0) {
                log.info("{} student(s) activated before subscriptions existed got one month of Math and Physics", count);
            }
        }
    }

    @Scheduled(initialDelayString = "${app.subscription.initial-delay:PT1M}",
            fixedDelayString = "${app.subscription.check-interval:PT1H}")
    public void check() {
        int[] result = subscriptions.runChecks();
        log.info("Subscription check: {} reminder email(s) and {} ended email(s) handled", result[0], result[1]);
    }
}
