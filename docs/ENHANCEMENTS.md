# Enhancement implementation and project rules

## FOP constraints

The supplied `FOP_Project_Report_Template.pdf`, Part A pages 1–2, requires a Java backend, a GUI connected to Java for processing, plain arrays with counters instead of Java Collections for app objects, inheritance/polymorphism, custom exceptions and text-file persistence. The enhanced project preserves those constraints. There is no Spring, database or third-party Java dependency. `Appliance` remains abstract with `RegularAppliance` and `CoolingAppliance` implementations. The React UI renders forms and Java results. Validation, scheduling, energy calculations, import parsing, confirmation and file writes run in Java. Demo mode is explicitly labelled and is not the coursework processing mode.

## UI API additions

| Method | Route | Purpose |
|---|---|---|
| GET | `/api/ui/import/prompt` | Returns the provider-independent photo-analysis prompt. |
| POST | `/api/ui/advice` | Existing chat; accepts ordinary messages or pasted device JSON, up to 60,000 characters (HTTP body remains limited to 100,000 bytes). |
| POST | `/api/ui/import/confirm` | `{ "devices": [...] }`; validates 1–50 device objects, rejects duplicates and commits the complete device inventory batch. |
| GET | `/api/ui/schedules/review` | Editable schedule proposal for all active devices and saved upcoming date exceptions. |
| POST | `/api/ui/schedules/update` | `{ "changes": [{"applianceId":"A001","weeklyHours":[8,8,8,8,8,0,0]}], "dateChanges": [{"applianceId":"A001","from":"2026-12-18","to":"2026-12-20","hours":0}], "reviewed":true }` |

The dashboard includes `weeklyReview` (`due`, `lastReviewed`, `nextReview`, `message`), upcoming `dateOverrides`, and trend `source`/`note`. Appliance responses add `alwaysOn`, `weeklyHours` (Monday first), and `createdOn`. `hours` is the maximum runtime on an active day. When only `hours` changes, the existing active weekdays are preserved. A different explicit `weeklyHours` array defines the new routine. Duty cycle is preserved when omitted during an update.

New chat statuses are `photo_prompt`, `device_import` and `schedule_review`. Each includes display text and its own structured payload (`prompt`, `devices`, or `scheduleChanges`/`dateChanges`). Chat parsing never writes by itself. Confirmation buttons call Java mutation endpoints, and errors remain visible beside the proposal. New import/schedule actions require Live Java mode.

## Interchange schema

```json
{
  "schema": "savethewatt_devices_v1",
  "devices": [
    {
      "name": "Laundry Washer",
      "category": "Washing Machine",
      "room": "Laundry",
      "watts": 500,
      "qty": 1,
      "hours": 1,
      "weeklyHours": [0, 0, 0, 0, 0, 0, 1],
      "alwaysOn": false,
      "dutyCycle": 1,
      "powerSource": "label",
      "notes": "Verify input watts and Sunday usage."
    }
  ]
}
```

Supported categories are Air Conditioner, Washing Machine, Cooking Appliance, Refrigerator, Water Heater, Fan, Lights, Custom. One outer Markdown JSON fence is accepted. Missing input watts/usage remain null in a preview and must be filled before confirmation. Photos are handled by the user's chosen AI provider; this application receives only the reviewed text response. The prompt explicitly distinguishes electrical input watts from cooling output capacity and asks for the user's actual usage routine.

All numeric fields are validated, names/rooms cannot contain TXT delimiters/newlines, array sizes are bounded, and duplicate name/room pairs are rejected case-insensitively. External content is data and never executable. Every import input is checked before any room/device creation. Device inventory writes are atomic; a storage failure while creating new rooms may leave an unused room, but no partly imported appliance batch.

## Calculation rules

1. Select the latest dated `UsagePlan` snapshot at or before the requested date. No snapshot means the device was not tracked yet. A deletion snapshot is inactive.
2. A protected active device always has 24 powered hours. For other devices an explicit date exception overrides the weekday routine.
3. For the historical graph, explicit date exceptions take precedence. Otherwise a manually logged device/date total replaces its scheduled energy. It is never added on top. Protected devices retain the full powered-day estimate even if a legacy partial log exists.
4. Watts × quantity × hours × compressor duty cycle ÷ 1000 gives estimated kWh. No actual meter measurement is inferred.
5. Sum the next 30 dates for the forecast, and elapsed dates only for the chart. Rounding occurs for display after summing.

Schedule revisions apply today onward. Date exceptions can correct an individual tracked date or a future date, limited to a range of 1–366 dates within one year of today. To revise an existing date exception, save new hours for the same dates. A zero-hour vacation range leaves other devices unchanged, then the recurring pattern resumes. A normal schedule change does not remove existing explicit date exceptions.

## Persistence

`appliances.txt` is the atomic inventory file: appliance rows include category, always-on flag, tracking start and seven hours. `@PLAN` rows snapshot physical energy factors, seven weekly hours and active/deleted state. `@OVERRIDE` rows store individual date exceptions. `@REVIEW` stores the most recent confirmed weekly check-in. Other files retain rooms, settings, usage logs and meter readings. All objects are held in plain arrays with separate counters.

Legacy records are upgraded conservatively: the earliest log for an active device is its earliest known tracking date, or today if there is no date evidence. Old runtime logs remain separate. The migration cannot recover unrecorded historical schedule changes. Always retain a backup before pointing the enhanced app at a copy of old data.

## Verification

`bash backend/test.sh` runs existing model/API checks and new regressions using a controllable Malaysian clock, including the exact 5 December → 6 December continuation bug, weekly off days, vacation zeros, automatic resumption, protected schedules/simulators/advice, batch validation, JSON fences, duplicate imports, CSV, TXT reload, dated history after edits/deletion and legacy migration. `node tests/fullstack.mjs` exercises the built React document and Java HTTP flows in isolated temporary data. `python3 tests/browser_smoke.py` provides optional real Chromium user-flow and mobile checks.

Live paid OpenAI and Google Weather calls are not exercised by the offline regression suite. Existing server-side integrations and provider fixtures remain, with no credentials committed. Generic AI advice is constrained to preserve continuous-power appliances; exact import/schedule mutation uses validated deterministic Java logic, not unconstrained generated commands.


## Exact coursework brief updates

The required Scanner console is launched with `bash backend/run.sh --console`; the existing web server is `--web` or the default. Both interfaces use the same services and TXT data. AI requests now go only through `AIHelper.ask(String prompt)`, use HttpURLConnection and String-based JSON, and read the key from private config.txt. AIServiceException is caught for fallback. Assistant replies are written to ai_log.txt before display, and recent replies can be reloaded after restart using console option 16 or `GET /api/ui/ai-history`. Generated reports are archived as TXT before CSV is returned to the GUI. See [the compliance mapping](COURSEWORK_COMPLIANCE.md) and [file formats](FILE_FORMATS.md) for setup, role menus, SDG explanation and course-topic examples.
