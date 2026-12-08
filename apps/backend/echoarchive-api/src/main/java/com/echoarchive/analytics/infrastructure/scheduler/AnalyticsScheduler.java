package com.echoarchive.analytics.infrastructure.scheduler;

import com.echoarchive.analytics.config.AnalyticsProperties;
import com.echoarchive.analytics.domain.model.AnalyticsEnums.PeriodType;
import com.echoarchive.analytics.domain.port.AnalyticsRepository;
import com.echoarchive.analytics.domain.port.ReportStoragePort;
import com.echoarchive.analytics.domain.service.AnalyticsAggregationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;

@Component
public class AnalyticsScheduler {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsScheduler.class);

    private final AnalyticsAggregationService aggregationService;
    private final AnalyticsRepository repository;
    private final ReportStoragePort storagePort;
    private final AnalyticsProperties properties;

    public AnalyticsScheduler(
        AnalyticsAggregationService aggregationService,
        AnalyticsRepository repository,
        ReportStoragePort storagePort,
        AnalyticsProperties properties
    ) {
        this.aggregationService = aggregationService;
        this.repository = repository;
        this.storagePort = storagePort;
        this.properties = properties;
    }

    @Scheduled(cron = "0 15 2 * * *")
    public void runDailyAggregationAndCleanup() {
        if (!properties.isEnabled() || !properties.isAggregationEnabled()) {
            return;
        }
        try {
            if (properties.isDailyAggregationEnabled()) {
                LocalDate yesterday = LocalDate.now().minusDays(1);
                aggregationService.runAggregation(PeriodType.DAILY, yesterday, yesterday, null, true);
            }
            if (properties.isMonthlyAggregationEnabled() && LocalDate.now().getDayOfMonth() == 1) {
                LocalDate prevMonthStart = LocalDate.now().minusMonths(1).withDayOfMonth(1);
                LocalDate prevMonthEnd = LocalDate.now().withDayOfMonth(1).minusDays(1);
                aggregationService.runAggregation(PeriodType.MONTHLY, prevMonthStart, prevMonthEnd, null, true);
            }
            repository.deleteExpiredEvents(Instant.now());
            repository.expireOldReportJobs(Instant.now());
            storagePort.deleteExpiredReports();
        } catch (Exception ex) {
            log.warn("Scheduled analytics aggregation encountered an issue: {}", ex.getMessage());
        }
    }
}
