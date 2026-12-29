# Lunar calendar validation

Engine: `VietnameseLunarCalendar` (UTC+7) and `VietnameseAlmanac`.

## 1. Algorithm

- **Solar → lunar**: astronomical Vietnamese conversion. New-moon instants from Meeus' low-precision
  series (`newMoonDay`), lunar months delimited by the sun's ecliptic longitude (`sunLongitude`), month 11
  being the lunar month that contains the winter solstice (sun longitude ≥ 270°). Leap months are inserted
  after the first lunar month of the year that contains no principal solar term (`leapMonthOffset`).
  Civil time zone fixed at UTC+7, as required for Vietnamese dates.
- **Lunar → solar**: inverse of the same model (`toSolar`). Returns `null` for a lunar day that does not
  exist in the month (29/30-day months) and for a leap month requested in a year without that leap month.
- **Can Chi**: day from the Julian day number (`(jd + 9) % 10`, `(jd + 1) % 12`), month from the lunar
  year and month (`(year * 12 + month + 3) % 10`, `(month + 1) % 12`), year from
  `(year + 6) % 10`, `(year + 8) % 12`.
- **Tiết khí**: a date takes the term that begins on it when the sun's longitude (at local midnight at
  both ends of that date) crosses a multiple of 15° during the day, which is how printed almanacs mark
  the first day of a term; on other days it is the term in effect at that day's midnight. The 24 terms
  are `floor(sunLongitude° / 15)` mapped to the Vietnamese names.
- **Hoàng đạo / hắc đạo**: 12 Trực cycle; hoàng đạo = Trừ, Định, Chấp, Thành, Khai. Month branch from the
  lunar month (tháng Giêng = Dần … tháng 11 = Tý).
- **Giờ hoàng đạo**: Vietnamese almanac table; the six auspicious branches for a Tý day are Tý, Sửu, Mão,
  Ngọ, Thân, Dậu, rotated by two branches per day branch.
- **Tết countdown**: solar date of lunar 1/1 of the current or next lunar year.

No cultural value is invented: fields that would need an unverified source (e.g. "ngày tốt theo việc")
are not shown.

## 2. Test vectors (automated, `app/src/test`)

| Test | Covers | Result |
| --- | --- | --- |
| `tetNguyenDanVectorYears` | Tết 2023–2028 on both directions | PASS (CI) |
| `referenceDate2026December29MatchesVietnameseCalendar` | lunar 21/11, Bính Ngọ, Đinh Sửu | PASS |
| `designReferenceLunarToSolar` | 20/11 & 21/11/2026 → 28 & 29/12/2026, Bính Tý | PASS |
| `leapMonth2023SecondMonth` | 22/03/2023 = 1/2 nhuận, 20/02/2023 = 1/2 | PASS |
| `leapMonthsAppearOnlyInLunarLeapYears` | 2023 and 2025 have leap days, 2024 and 2026 do not; leap days round-trip | PASS |
| `fromSolarAndToSolarRoundTripOverDecades` | every day 2015-01-01 → 2040-12-31 (9497 days) round-trips | PASS |
| `lunarDayStaysWithinMonthBoundaries` | every day of 2026: lunar day increments, resets only after day 29 or 30 | PASS |
| `invalidLunarDatesReturnNull` | day 0/31, month 13, leap month in a non-leap year | PASS |
| `canChiYearFollowsSixtyYearCycle` | 2023 Quý Mão … 2027 Đinh Mùi | PASS |
| `canChiDayAdvancesEveryDay` | day Can Chi changes daily | PASS |
| `goodHoursMatchReferenceCalendarDays` | both design-reference days | PASS |
| `goodHoursAlwaysGiveSixDistinctHours` | 60 consecutive days | PASS |
| `solarTermsMatchKnownDates` | Đông chí, Tiểu hàn, Lập xuân, Tiểu thử, Thu phân | PASS |
| `solarTermChangesOnTheDayTheSunCrossesItsBoundary` | every day of 2026: a new term is shown exactly on the days the sun crosses a boundary; 13–17 days between terms; 23–25 changes in the year | PASS (CI) |
| `lunarDayThirtyFallsBackToLastDayOfShortMonth` | a day-30 anniversary falls on the 29th in a year whose month has 29 days | PASS (CI) |
| `lunarAnchorFindsADayThirtyYearForAShortMonth` | anchor for a day-30 event finds a year whose month has 30 days | PASS (CI) |
| `tetCountdownMatchesReferenceCalendar` | 40 / 39 days, 0 on Tết | PASS |
| `hoangDaoFollowsTrucCycle` | Trực of month 11 and month 1 | PASS |

> Status column reflects the GitHub Actions run for this branch; if a run fails the table must be
> corrected before release.

## 3. Known limitations

- Supported accuracy window: the implemented series is reliable from the early 19th century to about
  the mid-22nd century; the app is tested and intended for 2015–2040.
- The sun-longitude series is low precision (≈ 0.01°). Borderline new moons within minutes of local
  midnight can differ from high-precision ephemerides on rare occasions (the same limitation applies to
  the widely used Vietnamese almanac implementations derived from this algorithm).
- Leap-month lunar events (a giỗ that fell in a leap month) recur in the regular month of the same
  number; the leap month occurrence is not duplicated. This is documented behaviour, not an error.
- A lunar observance on the 30th day of a month that has only 29 days in a given year is kept on the
  29th (the last day of that month), following the common Vietnamese custom for a short month ("tháng
  thiếu"). The event editor stores the anchor date from the nearest year whose that month has 30 days so
  the event keeps its 30th lunar day.
- Giờ hoàng đạo and hoàng đạo/hắc đạo follow the tables cited above; other schools (dị bản) may label
  individual days differently. The app shows one documented calculation and never mixes two engines.
- "Ngày tốt theo từng việc", "hướng xuất hành" and similar tables are not implemented — no reliable
  source in the repository.
