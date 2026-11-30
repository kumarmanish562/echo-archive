package com.echoarchive.taxonomy.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Historical period reference
 */
public class HistoricalPeriod {
    private final UUID id;
    private final String name;
    private final String description;
    private final Integer startYear;
    private final Integer endYear;
    private final DatePrecision datePrecision;
    private final String region;
    private final Instant createdAt;
    private final Instant updatedAt;

    public enum DatePrecision {
        EXACT,
        APPROXIMATE,
        BEFORE,
        AFTER,
        RANGE,
        UNKNOWN
    }

    private HistoricalPeriod(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.description = builder.description;
        this.startYear = builder.startYear;
        this.endYear = builder.endYear;
        this.datePrecision = builder.datePrecision;
        this.region = builder.region;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Integer getStartYear() {
        return startYear;
    }

    public Integer getEndYear() {
        return endYear;
    }

    public DatePrecision getDatePrecision() {
        return datePrecision;
    }

    public String getRegion() {
        return region;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private String name;
        private String description;
        private Integer startYear;
        private Integer endYear;
        private DatePrecision datePrecision = DatePrecision.UNKNOWN;
        private String region;
        private Instant createdAt;
        private Instant updatedAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder startYear(Integer startYear) {
            this.startYear = startYear;
            return this;
        }

        public Builder endYear(Integer endYear) {
            this.endYear = endYear;
            return this;
        }

        public Builder datePrecision(DatePrecision datePrecision) {
            this.datePrecision = datePrecision;
            return this;
        }

        public Builder region(String region) {
            this.region = region;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public HistoricalPeriod build() {
            return new HistoricalPeriod(this);
        }
    }
}