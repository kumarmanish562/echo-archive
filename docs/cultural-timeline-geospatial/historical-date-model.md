# Historical Date & Chronology Conventions

`HistoricalDateService` separates event/practice/creation/recording/digitization dates (`DateType`) and date precision (`EXACT`, `APPROXIMATE`, `BEFORE`, `AFTER`, `RANGE`, `CENTURY`, `DECADE`, `UNKNOWN`):
- **BCE & Non-Gregorian Convention:** Positive integers represent CE (`1947`), negative integers represent BCE (`-300` = `300 BCE`), and `calendarSystem` tracks `GREGORIAN`, `JULIAN`, `SAKA`, `VIKRAM_SAMVAT`, `HIJRI`, `REGIONAL_ORAL`, or `UNKNOWN`.
- **Uncertainty Preservation:** Approximate, range, and unknown dates retain their original `displayDate` and `uncertaintyExplanation`; `UNKNOWN` dates remain unplaced (`sortYear = null`) and are never fabricated into exact years or matched by bounded `[fromYear, toYear]` interval queries.
