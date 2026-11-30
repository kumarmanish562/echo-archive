-- EchoArchive Phase 04 - Archive & Collection Management
-- Database Migration V07: Create Languages Table

CREATE TABLE languages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(10) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    native_name VARCHAR(100),
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    script VARCHAR(50),
    region VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Seed initial languages
INSERT INTO languages (id, code, name, native_name, description, active, script, region, created_at) VALUES
    (gen_random_uuid(), 'hi', 'Hindi', 'हिन्दी', 'Hindi language', true, 'Devanagari', 'India', NOW()),
    (gen_random_uuid(), 'en', 'English', 'English', 'English language', true, 'Latin', 'Global', NOW()),
    (gen_random_uuid(), 'hne', 'Chhattisgarhi', 'छत्तीसगढ़ी', 'Chhattisgarhi dialect', true, 'Devanagari', 'Chhattisgarh', NOW()),
    (gen_random_uuid(), 'mr', 'Marathi', 'मराठी', 'Marathi language', true, 'Devanagari', 'Maharashtra', NOW()),
    (gen_random_uuid(), 'sa', 'Sanskrit', 'संस्कृतम्', 'Sanskrit language', true, 'Devanagari', 'India', NOW()),
    (gen_random_uuid(), 'ta', 'Tamil', 'தமிழ்', 'Tamil language', true, 'Tamil Script', 'Tamil Nadu', NOW()),
    (gen_random_uuid(), 'te', 'Telugu', 'తెలుగు', 'Telugu language', true, 'Telugu Script', 'Andhra Pradesh', NOW()),
    (gen_random_uuid(), 'bn', 'Bengali', 'বাংলা', 'Bengali language', true, 'Bengali-Assamese', 'West Bengal', NOW()),
    (gen_random_uuid(), 'gu', 'Gujarati', 'ગુજરાતી', 'Gujarati language', true, 'Gujarati Script', 'Gujarat', NOW()),
    (gen_random_uuid(), 'kn', 'Kannada', 'ಕನ್ನಡ', 'Kannada language', true, 'Kannada Script', 'Karnataka', NOW()),
    (gen_random_uuid(), 'ml', 'Malayalam', 'മലയാളം', 'Malayalam language', true, 'Malayalam Script', 'Kerala', NOW()),
    (gen_random_uuid(), 'or', 'Odia', 'ଓଡ଼ିଆ', 'Odia language', true, 'Odia Script', 'Odisha', NOW()),
    (gen_random_uuid(), 'pa', 'Punjabi', 'ਪੰਜਾਬੀ', 'Punjabi language', true, 'Gurmukhi', 'Punjab', NOW()),
    (gen_random_uuid(), 'ur', 'Urdu', 'اردو', 'Urdu language', true, 'Perso-Arabic', 'India', NOW())
ON CONFLICT (code) DO NOTHING;

-- Comment on purpose
COMMENT ON TABLE languages IS 'Language references for archive records';