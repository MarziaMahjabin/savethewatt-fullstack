# WIX1002 coursework requirement mapping

This document maps the exact brief supplied in the conversation to the implementation. It describes implemented technical requirements and separates the team's administrative/submission tasks. It is supporting documentation, not a claim of completed registration or a replacement for the lecturer's final rubric.

## Project definition

- **Project:** SaveTheWatt Enhanced.
- **Track:** 4 — Environment & Sustainability.
- **User role:** Household user. The same household owner can manage devices, rooms, rates, schedules, manual usage, readings, energy advice and reports. The project does not define a separate administrator or multi-tenant role.
- **Problem:** A household can enter appliance power values but may struggle to understand recurring usage, days away and adjustable energy costs.
- **Result:** Java calculates transparent schedule-based estimates, supports safe changes, and provides useful personalized advice with a mandatory AI fallback.

## SDG connection

The primary connection is **UN Sustainable Development Goal 7: Affordable and Clean Energy**, particularly target 7.3's focus on improving energy efficiency. The official UN goal description is available at https://sdgs.un.org/goals/goal7 (consulted 7 December 2026).

Our project-specific contribution is to help a household identify unnecessary appliance runtime, compare realistic alternatives and review weekly routines. The dashboard makes device-level electricity estimates visible; the simulator compares adjustable hours; Watt AI explains practical options; and the weekly review accounts for washing/cooking days and holidays. Protected refrigerators and other essential devices retain continuous powered hours. This supports awareness and informed efficiency choices. It does not measure a household's actual energy saving, GDP-level energy intensity or carbon reduction, and the application does not claim to have achieved UN target 7.3. Meter data or a controlled before/after evaluation would be needed for measured impact.

## Technical requirement matrix

| Brief requirement | Implementation evidence | How to demonstrate |
|---|---|---|
| Java application and useful AI feature | `integration/AIHelper.java`, `EnergyAdvisor.java`, `service/FrontendService.java` | Ask Watt AI for advice based on registered devices, rate and budget. |
| At least 10 Java classes | More than 30 production Java classes, in model/service/storage/integration/server/console/exception packages. | Open the source packages and explain each class's responsibility. |
| Scanner text menu | `console/ConsoleMenu.java`, `Main --console` | Type menu numbers; add/view/edit/delete a device; ask AI; save a report. |
| Plain object arrays and separate counters | `EnergyManager`: appliances/applianceCount, rooms/roomCount, readings/readingCount, logs/logCount, plans/planCount, overrides/overrideCount. | Walk through `findAppliance`, `addRoom`, `commitDevices` and `deleteAppliance`. |
| Loops for search/add/delete | `EnergyManager` and bounded `FileManager` load methods | Show the ID search and the array-copy deletion loop. |
| No Java Collections for application object storage | App objects use plain arrays. Core-library types such as Scanner/UUID/Locale are not collection-backed application object stores. | Search for ArrayList, LinkedList and HashMap in production source. |
| All stored application data in TXT and reload after restart | `FileManager`, `EnergyManager`, `ai_log.txt` history reader | Restart the same data directory and view devices, usage, routine and saved AI replies. |
| Document every file format | `docs/FILE_FORMATS.md` | Explain one inventory row, one plan, one usage log and one AI log entry. |
| Generated reports saved to file | `FrontendService.report`, `EnergyManager.saveReport`, `FileManager.saveReport` | Save a report and open the Java-created `reports/energy-report-UUID.txt`; the GUI also downloads CSV. |
| One AI helper with `String ask(String prompt)` | `AIHelper.ask` | Trace both interface requests through FrontendService → EnergyAdvisor → AIHelper.ask. |
| AI HTTP request uses HttpURLConnection | `AIHelper.ask` | Show method POST, timeouts, JSON content type and server-only Authorization header. |
| JSON uses String operations without external libraries | `AIHelper.buildPayload`, `extractReply`, `field`, `valueEnd`, `decode` | Explain `indexOf`, `substring`, `charAt`, escaping and array/object traversal. Other app JSON uses the own-source array-backed JsonHelper. |
| API key comes from config.txt | `AppConfig.load`, `AIHelper.ask`, `backend/config.example.txt` | Copy the safe example locally and configure a valid evaluator-owned key. The key is not taken from an AI-key environment variable. |
| AIServiceException fallback | `exception/AIServiceException.java`, catch in `EnergyAdvisor.ask` | Omit the key or disconnect the provider. Show the clear fallback, then continue with devices/billing. |
| Save every displayed backend assistant reply | `FrontendService.advice/photoPrompt/scheduleReview` → `FileManager.appendAiReply` | Ask advice and request a photo prompt. Inspect exact response content in ai_log.txt, then reload console option 16. |
| Safe error handling and working business rules | Shared model validation, custom exceptions, console catches and WebServer HTTP catches | Enter an invalid choice, negative input, malformed date, unknown ID and a proposed fridge reduction. |
| Class and key-method comments | Java class-level Javadocs and comments on constructors, processing, storage, parser and menu methods | Explain the method's responsibility and validation before walking through its code. |
| Optional abstract parent and two subclasses | `Appliance`, `RegularAppliance`, `CoolingAppliance` | Explain dynamic dispatch of `calculateEnergy` and compressor duty cycle. |
| Compilation/run check | `backend/test.sh`, `tests/fullstack.mjs`, `tests/console_flow.py`, browser CI | Run the checks and the actual main class. Use JDK 21 or supported JDK 17+. |

All production AI network requests occur inside `AIHelper.ask`. The separate WeatherService contacts a weather API and is not another AI request path. The frontend runtime uses Java API processing for all real calculations and persistence; the former JavaScript mock calculation store and mode switch have been removed.

## Fundamentals-through-Classes topic map

The supplied course files cover Fundamentals, Selection, Repetition, Repetition II, Arrays, Methods and later class topics. This map uses topic names rather than inventing week numbers for slides that do not state them. The brief defines the scope as Week 1 through Week 10.

| Course topic | Real example in this project |
|---|---|
| Program structure, main method and imports | `Main.main` chooses console/web startup and constructs shared objects. |
| Primitive data, variables and constants | double watts/rate/hours, int quantities/counters, boolean alwaysOn, named maximum capacities. |
| Operators, conversion and formatting | Watts × quantity × hours × duty cycle ÷ 1000; `Integer.parseInt`, `Double.parseDouble`, formatted console output. |
| Console input/output | Scanner.nextLine, System.out/PrintStream, validated numeric conversion in ConsoleMenu. |
| Selection: if/else, switch and Boolean conditions | Console menu switch; continuous-power tests; numeric and date validation; AI response/error branches. |
| Repetition: while, for and loop control | Menu while loop; model-array searches; TXT reader loops; early return on exact device match. |
| Nested loops and two-dimensional arrays | `ConsoleMenu.showWeeklyTable` uses `double[][]` for devices × seven weekdays and nested display loops. |
| One-dimensional arrays and counters | EnergyManager appliance/room/log/plan/override arrays; JSON fields; bounded recent-AI-history ring buffer. |
| Strings and character processing | Config key/value parsing, weekday masks, CSV escaping and AI JSON substring/indexOf/charAt processing. |
| Methods, parameters, return values and scope | `AIHelper.ask(String)` returns text; FileManager load methods return counts; BillCalculator methods return energy/cost. |
| Method/constructor overloading | Appliance add/update overloads and UserSettings constructors; AIHelper default/config/test-fixture constructors. |
| Classes, objects, fields and encapsulation | Private model fields, validated constructors, accessor methods and separate service responsibilities. |
| Object collaboration | Console/GUI use FrontendService, which delegates to EnergyManager, integration and FileManager classes. |
| Text-file input/output | BufferedReader/Writer and Files operations for persistent TXT records, logs and reports. |
| Error handling | Required checked AIServiceException plus optional custom invalid-input, not-found and capacity exceptions. |
| Optional inheritance/polymorphism | Both Appliance subclasses override calculation behaviour and are stored as Appliance[]. |

This demonstrates the named topic categories. The team should match these examples to its lecturer's exact week-by-week outline during the report and viva, and every member should understand the code they present.

## Role menus and business rules

| Household-user action | Console option | Web interface / service |
|---|---|---|
| View/add/edit/delete devices | 1–4 | My Devices / FrontendService.saveAppliance / EnergyManager.deleteAppliance |
| Bill forecast and daily history | 5 | Overview / FrontendService.dashboard |
| Recurring weekly hours and dated absences | 6 | Watt AI weekly check-in / ScheduleService |
| Confirm explicitly reported usage | 7 or 8 | Manual usage or chat confirmation / FrontendService.logUsage |
| Personalized AI advice and fallback | 8 | Watt AI / AIHelper and EnergyAdvisor |
| External photo prompt and reviewed JSON import | 9 or 8 | Import from photos / DeviceImportService |
| Rate, budget and location settings | 10 | Settings / validated UserSettings |
| Add/rename/delete rooms | 11 | Native rooms API; device forms create rooms as needed |
| Manually entered cumulative readings | 12 | Native meter-reading API; actual smart-meter integration remains a future feature |
| Hypothetical adjustable usage savings | 13 | Insights simulator / FrontendService.simulate |
| Explicit live/cached/unavailable weather | 14 | Dashboard weather / WeatherService |
| Java TXT report archive | 15 | Report export / FileManager.saveReport |
| Reload recent saved assistant replies | 16 | GET /api/ui/ai-history |

Principal rules: finite positive rates/watts/budgets; valid quantities; daily hours between 0 and 24; refrigerators/freezers always powered 24/7; explicit essential-device protection; weekly unused days may be zero; date exceptions resume the normal routine afterward; logged totals do not double-count the scheduled estimate; IDs cannot ambiguously identify multiple devices; unknown imports require user review; meter dates increase and cumulative readings do not fall; array capacities are checked; AI text alone never creates a device or changes a schedule without confirmation.

## Evaluator demonstration and run instructions

1. Use JDK 21 and Node 22, run `npm ci`, then `bash backend/test.sh`, `npm run build`, `node tests/fullstack.mjs`, and `python3 tests/console_flow.py`.
2. Copy `backend/config.example.txt` to private `backend/config.txt`; configure an evaluator-owned model/key for live AI. Leaving the key blank intentionally demonstrates AIServiceException and the useful fallback.
3. Run `bash backend/run.sh --console`. Show an invalid choice, create a device, review its week, log usage, ask AI, save a report and view saved replies. Exit with 0, restart, and show the records reloaded.
4. Run `bash backend/run.sh --web` and `npm run dev` in separate terminals. Show the GUI, photo prompt/import confirmation, schedule changes, fridge protection and graphs.
5. Open the Java-created TXT data, ai_log.txt and report archive. Never include a real config.txt in a recording or submission archive.
6. In NetBeans/another IDE, set source root `backend/src`, main class `savethewatt.Main`, JDK 21, and program arguments `--console`. The automated main-class check is not a claim that someone manually operated the IDE GUI; the team should perform that final IDE demonstration itself.

## Team and submission tasks that code cannot complete

| Required team task | Status to fill truthfully |
|---|---|
| Exactly four students, all from the same OCC | Team to verify and enter real details. |
| Read registration guide and register using UM SiswaMail | Team to complete/verify on the actual portal. |
| Confirm Track 4 and the SDG explanation in the formal report | Explanation provided above; include it in the submitted report. |
| Confirm the four deliverables from the full lecturer instructions | The pasted excerpt does not enumerate all four; use the actual submission list. |
| Record each real member's contribution and presentation | Team to prepare genuine contribution evidence and video. |
| Submit to both hackathon portal and Spectrum/course platform | Team to complete and retain receipts. |
| Deadline in the supplied brief | 10 December 2026, 11:00 pm; follow any later lecturer instruction. |

No team names, registration, member contributions, portal uploads, grading results or measured energy-saving outcomes have been invented.
