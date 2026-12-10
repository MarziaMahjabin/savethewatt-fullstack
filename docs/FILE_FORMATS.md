# TXT file formats and restart behaviour

All files are UTF-8. The evaluator normally runs from `backend`; runtime data is then in `backend/data`. Running from the repository root also defaults to `backend/data`. `--data PATH` or `DATA_DIR` may select an isolated copy. Runtime data and real config.txt files are ignored by Git. `backend/sample-data` contains synthetic examples only.

## config.txt: evaluator-owned credentials

One `KEY=value` entry per line. Blank lines and `#` comments are accepted. Parsing uses `indexOf('=')`, `substring` and `trim`; no Properties, Map or external library is used. Unknown settings and malformed lines cause the AI exception/fallback path, without showing their values. No shell quotes or `export` syntax is used. This file is read on each AI request, so replacing a key takes effect on the next request.

| Key | Value |
|---|---|
| OPENAI_API_KEY | The evaluator's private server-side key; blank/missing means the next ask throws AIServiceException. |
| OPENAI_MODEL | Model identifier available to that API account. |
| GOOGLE_WEATHER_API_KEY | Optional key for the separate weather feature; restart after changing it. |

Copy `backend/config.example.txt` to `backend/config.txt` and enter your own values. From a repository-root or backend working directory, the default config location is found automatically. `--config PATH` takes priority over the `CONFIG_FILE` path setting. Environment variables never supply the AI key itself.

## General data rules

Pipe-separated records reject user-entered pipes, CR and LF in names to keep the format unambiguous. Numeric fields use decimal points, not locale commas. Booleans are `true`/`false`; dates are ISO `YYYY-MM-DD`. File writes replace a temporary file atomically when the operating system supports it. Array counts are reconstructed while reading rows; unused array elements remain null.

## rooms.txt

One room per line:

```text
id|name
R001|Kitchen
```

At most 20 active rooms. A room cannot be deleted while an appliance refers to it.

## appliances.txt: atomic inventory and schedule history

This single file contains four record types so a schedule change and its history can be saved together.

### Appliance row (12 fields)

```text
id|type|name|roomId|watts|hoursPerActiveDay|quantity|dutyCycle|category|alwaysOn|createdOn|weeklyHours
A001|COOLING|Sample Kitchen Fridge|R001|100.0|24.0|1|0.5|Refrigerator|true|2026-12-01|24.0,24.0,24.0,24.0,24.0,24.0,24.0
```

`type` is REGULAR or COOLING. `hoursPerActiveDay` is the maximum of the seven daily values. `weeklyHours` contains exactly seven comma-separated numbers, Monday through Sunday. Unused days are 0. Protected devices always return 24 for all seven values. Duty cycle affects compressor draw, not powered hours. Maximum 100 active appliances.

Legacy 8-field rows (ending at dutyCycle) and 9-field rows (ending at category) are accepted on read. On first upgrade, a dated plan is created from the earliest known log for that device, or the current Malaysian date when no earlier tracking evidence exists. Existing logs are not removed.

### Dated snapshot row (10 fields)

```text
@PLAN|applianceId|effectiveFrom|watts|quantity|dutyCycle|alwaysOn|active|weeklyHours|version
@PLAN|A001|2026-12-01|100.0|1|0.5|true|true|24.0,24.0,24.0,24.0,24.0,24.0,24.0|v1
```

The most recent plan effective on or before a date supplies that date's power factors and routine. `active=false` stops future estimates after deletion. Earlier snapshots remain available for charts. At most 10,000 plan rows. Same-day edits replace the same device/date snapshot, because chart history is daily rather than hourly.

### Date exception row (4 fields)

```text
@OVERRIDE|applianceId|date|hours
@OVERRIDE|A002|2026-12-18|0.0
```

An explicit device/date runtime takes priority over the recurring weekday schedule and self-reported logged totals for the historical graph. Protected devices require 24 hours. Range input is validated, then expanded into individual dates. At most 10,000 exceptions. Saving the same device/date again replaces its previous exception.

### Weekly-review row (2 fields)

```text
@REVIEW|lastReviewed
@REVIEW|2026-12-07
```

A check-in becomes due seven Malaysian calendar days after confirmation. An overdue review leaves the current routine in effect. A migrated legacy household has no review row until its first confirmed check-in.

## settings.txt (8 fields)

```text
location|latitude|longitude|rateRmPerKwh|monthlyBudgetRm|previousMonthBillRm|billingPeriod|onboardingCompleted
Petaling Jaya|3.1073|101.6067|0.5|180.0||1st – 30th of every month|true
```

An empty previous-month field means unknown, not zero. Legacy 5-field settings rows are accepted. Rate and budget must be finite and positive. The billing-period value is a stored preference; the household forecast always covers the next 30 calendar dates.

## usage_logs.txt (7 fields)

```text
id|applianceId|applianceNameAtLogging|date|minutes|estimatedKwh|estimatedCostRm
example-log|A002|Sample Fan|2026-12-07|60|0.045|0.0225
```

Maximum 10,000 rows. Runtime totals for a device/date must not exceed 1440 minutes. Protected devices require a full powered-day entry. Logged totals replace that device/date's scheduled historical estimate; they are not added on top. The name, kWh and cost are retained as historical values even after a device is changed or deleted. These are estimated appliance-use entries, not cumulative meter measurements.

## meter_readings.txt (3 fields)

```text
id|date|cumulativeKwh
M001|2026-12-01|1540.5
```

Maximum 365 readings. Dates must increase strictly and cumulative kWh cannot decrease. Only the latest reading can be deleted. Manual reading intervals produce a separate meter-derived forecast.

## ai_log.txt: JSON lines stored in a TXT file

One complete assistant response per line:

```json
{"timestamp":"2026-12-07T12:30:00+08:00","response":{"reply":"Review your adjustable usage days.","source":"RULE_BASED","status":"offline"}}
```

A row records the exact backend response before it is displayed: provider advice, fallback advice, usage confirmations, device-import previews, weekly schedule proposals and photo prompts. Newlines and quotes inside replies are JSON escaped. The entire structured response is retained so the displayed values can be inspected. API keys are never part of responses or logs. If logging fails, the request reports a storage error instead of displaying an unlogged assistant response.

History is re-read after restart for console option 16 or `GET /api/ui/ai-history`. A bounded plain array holds only the latest 20 log rows in chronological order while the full file remains available for inspection. Initial static UI greetings and decorative suggestion labels are not provider AI responses.

## reports/energy-report-UUID.txt

Every generated UI/console CSV report is also archived by Java under a unique TXT filename. The report contains:

1. A CSV header and device rows: name, category, room, wattage, quantity, active-day hours, forecast kWh, forecast cost, always-on flag and Monday–Sunday hours.
2. A blank line and usage-history header, followed by historical date, appliance name, minutes, estimated kWh and cost.

CSV text fields are quoted; embedded quotation marks are doubled. Spreadsheet-formula prefixes are neutralized. The web GUI can download the same contents as `.csv`, while the required Java archive remains `.txt`. Native `GET /api/reports` archives its JSON report body in a TXT file and adds the saved filename to the returned metadata. Old reports are not overwritten.

## Restart demonstration

Run with an empty temporary data directory. Add a device, save a schedule, log usage, ask Watt AI (fallback works with no config), and save a report. Exit and restart against the same directory. View the device, usage history, weekly routine and console option 16; inspect the retained report files. All persisted application records are independent of the React browser session.
