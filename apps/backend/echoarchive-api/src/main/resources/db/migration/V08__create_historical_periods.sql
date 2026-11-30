-- EchoArchive Phase 04 - Archive & Collection Management
-- Database Migration V08: Create Historical Periods Table

CREATE TABLE historical_periods (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(200) NOT NULL,
    description TEXT,
    start_year INTEGER,
    end_year INTEGER,
    date_precision VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN',
    region VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Create indexes
CREATE INDEX idx_historical_periods_name ON historical_periods(name);
CREATE INDEX idx_historical_periods_start_year ON historical_periods(start_year);
CREATE INDEX idx_historical_periods_end_year ON historical_periods(end_year);
CREATE INDEX idx_historical_periods_date_precision ON historical_periods(date_precision);

-- Seed initial historical periods
INSERT INTO historical_periods (id, name, description, start_year, end_year, date_precision, region, created_at) VALUES
    (gen_random_uuid(), 'Modern Era (1947-present)', 'Post-independence India', 1947, NULL, 'EXACT', 'India', NOW()),
    (gen_random_uuid(), 'Post-Independence (1950-1980)', 'Early years of independent India', 1950, 1980, 'APPROXIMATE', 'India', NOW()),
    (gen_random_uuid(), 'Late 20th Century (1980-2000)', 'Economic liberalization era', 1980, 2000, 'APPROXIMATE', 'India', NOW()),
    (gen_random_uuid(), '21st Century (2000-present)', 'Digital and全球化 era', 2000, NULL, 'EXACT', 'India', NOW()),
    (gen_random_uuid(), 'Medieval Period', 'Historical medieval period', 500, 1500, 'APPROXIMATE', 'India', NOW()),
    (gen_random_uuid(), 'Ancient Period', 'Historical ancient period', 500, 500, 'UNKNOWN', 'India', NOW()),
    (gen_random_uuid(), 'British Colonial Period', 'British rule in India', 1858, 1947, 'EXACT', 'India', NOW()),
    (gen_random_uuid(), 'Pre-British Era', 'Pre-colonial India', 1500, 1858, 'APPROXIMATE', 'India', NOW())
ON CONFLICT DO NOTHING;

-- Comment on purpose
COMMENT ON TABLE historical_periods IS 'Historical period references for archive records';
COMMENT ON COLUMN historical_periods.date_precision IS 'EXACT, APPROXIMATE, BEFORE, AFTER, RANGE, UNKNOWN';