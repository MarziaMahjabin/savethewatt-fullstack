# SaveTheWatt Enhanced ⚡
A separate enhanced fullstack edition of the electricity-management web application for the WIX1002 Fundamentals of Programming project. React provides the interface; Core Java owns validation, electricity estimates, usage logging, weekly schedules, photo response validation, advice integration, savings simulation, CSV reports, and persistent data. This repository was created independently from `MuhammadMahinAli/SaveTheWatt-FullStack` at commit `b25aba5acd582f8d5ad318dad3aae6e713bbbfd1`. The existing source repositories were not modified. The original UI was imported from [MarziaMahjabin/FOP_hackathon](https://github.com/MarziaMahjabin/FOP_hackathon).
 
## What changed

1. **Continuous power protection.** Fridges/freezers stay powered for 24 hours every day. Mark other essential devices **Must stay on 24/7**. Java enforces the rule in appliance creation, weekly schedules, date exceptions, usage logging and both savings APIs. Details, recommendations and simulator sliders respect the same rule. A compressor duty cycle changes estimated draw, not powered hours.
2. **Photo-assisted device import.** In **My Devices → Import from photos** (or Watt AI), get the supplied prompt. Take a full device photo and a sharp close-up of its input-power/model label. Use the prompt with the images in ChatGPT, Gemini, Claude or another image-capable AI. Paste its JSON into Watt AI. Review names, watts, rooms, quantities and Monday–Sunday hours, fill unknown values, and confirm. Java validates the whole batch before adding devices. Duplicate names in the same room are rejected. No paid vision API is required inside this app.
3. **Recurring usage and weekly check-ins.** Enter each device once with seven daily hours. A washer can run on Sunday only, and cooking devices can use Monday–Friday. This pattern repeats until changed. A saved date range can override runtime, including zero hours while away; normal usage resumes afterward. After seven Malaysian calendar days, an in-app banner and notification ask for a review in Watt AI. Save the embedded check-in to acknowledge or change the routine. Estimates continue even when a review is overdue.

### Why the old graph went to zero

The original `FrontendService.trend()` summed only `UsageLog` entries. Registering a device affected the bill forecast but did not generate daily history. The new graph evaluates the saved schedule for every tracked date, without creating fake usage logs. A manually logged total replaces that device's schedule for that day, so it is never counted twice. An explicit date exception takes priority over both. Protected devices always retain a full powered day. Estimates are not smart-meter measurements.

- Daily: the last seven dates including today.
- Weekly: four rolling seven-day periods including today.
- Monthly: six calendar-month buckets; the current month includes only dates so far.
- No device estimate is invented before its tracking date. Updating a routine, wattage or duty cycle stores a dated snapshot; earlier days keep their previous estimate. Deletion stops future estimates and retains history. Edits take effect from the current Malaysian date.
- Dashboard and native API forecasts use the **next 30 calendar days**, including weekly days off and dated exceptions. Rates are the user's flat RM/kWh rate, not a complete electricity tariff calculation.

### Chat examples

- `Give me the photo import prompt`
- `Review my weekly usage` — edit the seven daily fields, or confirm that the routine is unchanged.
- `Washing Machine 1 hour on Sunday; Rice Cooker 30 minutes Monday to Friday`
- `Living Room AC 0 hours from 2026-12-18 to 2026-12-20`

Use the full saved device name when there are several similar devices. Explicit supported phrases open a review card before writing. Unclear schedules, missing weekdays, multiple durations in one clause or ambiguous names open the complete editor instead of guessing. Photo imports and schedule parsing work without an OpenAI key. General conversational advice retains the optional OpenAI integration and labelled fallback. Check-ins appear while opening/using the app; this version does not send push notifications or emails when it is closed.

## Quick start (Windows, macOS or Linux)

Install Git, **JDK 21** (Java 17+ also works), and **Node.js 22 LTS**. Clone this repository:

```sh
git clone https://github.com/MuhammadMahinAli/SaveTheWatt-Enhanced.git
cd SaveTheWatt-Enhanced
npm ci
```

### Terminal 1: Java backend

macOS/Linux or Git Bash on Windows:

```sh
bash backend/run.sh
```

PowerShell on Windows:

```powershell
cd backend
New-Item -ItemType Directory -Force out | Out-Null
$files = Get-ChildItem src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $files
java -cp out savethewatt.Main
```

### Terminal 2: React frontend

From the repository root:

```sh
npm run dev
```

Open **http://localhost:5173**. The Java health endpoint is http://localhost:8080/api/health. Vite proxies `/api` to Java, so no separate frontend configuration is required. Onboarding is remembered after refresh/restart. All working interface features use the Java backend. If Java is unavailable, the app displays the connection error and offers a retry.

### Required Scanner console

The application includes both the web GUI and the assignment's Java text menu. They use the same Java business services and TXT data. To start the text menu:

```sh
bash backend/run.sh --console
```

Choose a number for devices, billing, schedules, AI advice, photo-response import, settings, rooms, readings, simulations, weather, report saving or saved AI replies. Type `0` to exit. An invalid choice, invalid number, invalid date or missing AI key returns a clear message and keeps the program working. Do not run two application processes against the same data directory at once.

### config.txt setup for the evaluator

Copy the supplied template, then edit **only your private local copy**:

```sh
cp backend/config.example.txt backend/config.txt
```

On Windows PowerShell use `Copy-Item backend/config.example.txt backend/config.txt`. Enter your own keys and model:

```text
OPENAI_API_KEY=YOUR_OPENAI_KEY
OPENAI_MODEL=gpt-6-luna
GOOGLE_WEATHER_API_KEY=
```

The file uses plain `KEY=value` lines, without shell quotes or `export`. A line beginning with `#` is a comment. `config.txt` is excluded from Git and the Docker build context. Real keys are never committed or sent to the React frontend. **AI reads its key from config.txt, not OPENAI_API_KEY environment variables.** `--config PATH` or `CONFIG_FILE` may select another private file location; the default finds `backend/config.txt` from the repository root, or `config.txt` from the backend folder.

`AIHelper.ask(String prompt)` is the only AI network entry point. It sends requests with `java.net.HttpURLConnection`, constructs and parses JSON through String operations, and throws `AIServiceException` for missing configuration, connection failures, unsuccessful provider responses or malformed replies. `EnergyAdvisor` catches that exception and returns a labelled rule-based fallback. All displayed backend assistant replies, including fallback text and structured proposals, are saved to `ai_log.txt` in the household data directory. Console option 16 reloads recent replies after a restart. `GET /api/ui/ai-history` provides the same bounded history.

No keys are needed for appliances, estimates, schedules, parsing, settings, simulations or TXT report export. The photo-assisted import uses the user's chosen external image-capable AI and the validated response, so the app itself requires no paid vision call. Live general AI advice requires a valid provider key and available API access. Obtain an OpenAI key from https://platform.openai.com/api-keys and select a model available to that account. Set OPENAI_MODEL to a model enabled in your API project.

Google Weather is optional. Add its key to the same private config.txt after enabling the Weather API: https://developers.google.com/maps/documentation/weather/get-api-key . Without it, the interface explicitly displays weather as unavailable. User-entered location coordinates remain editable in Settings.

### IDE launch (NetBeans, IntelliJ or VS Code)

VS Code users can open the repository and select the included **SaveTheWatt - Scanner console** launch configuration with the Java extensions enabled. Use **JDK 21** (17+ is supported). For NetBeans or IntelliJ, open the `backend` directory as a Java project/source folder, with `src` as the source root. Run the main class `savethewatt.Main` with program argument `--console`. The working directory can be the repository root or backend folder; both now resolve the default config/data paths. For a completely explicit IDE setup, use `--console --config /absolute/path/config.txt --data /absolute/path/data` as program arguments. The web server starts with `--web` or no mode argument. For Windows compilation commands, see the earlier Quick start section; append `--console` to the final `java -cp out savethewatt.Main` command.

The automated checks compile with the JDK and launch the actual main class in console/web modes. Manual IDE execution is still part of the team's demonstration; an IDE GUI session has not been claimed by the tests.

## Architecture

```mermaid
flowchart TD
    Web["React GUI"] --> Service["Java FrontendService"]
    Console["Scanner console"] --> Service
    Service --> Manager["EnergyManager: arrays and counters"]
    Manager --> Files["FileManager: TXT data, AI logs and reports"]
    Service --> Advisor["EnergyAdvisor"]
    Advisor --> Helper["AIHelper.ask: HttpURLConnection"]
    Helper --> Provider["AI provider"]
    Config["Private config.txt"] --> Helper
```

```text
SaveTheWatt-Enhanced/
  src/
    pages/             # Onboarding, Overview, MyDevices, WattAI, Insights
    components/        # Original React design and interactions
    services/api.js    # REST requests
    styles/            # Original styles
  public/assets/
  backend/
    src/savethewatt/
      Main.java
      model/           # Appliance subclasses, UsagePlan, UsageOverride, Room, Settings, logs
      service/         # EnergyManager, FrontendService, ScheduleService, DeviceImportService
      server/          # WebServer and array-backed JsonHelper
      storage/         # FileManager (TXT)
      integration/     # AIHelper, AppConfig, advisor and weather
      console/         # Scanner text menu for the household-user role
      exception/       # Custom exceptions
    tests/             # Backend, enhancement and exact-brief coursework checks
    config.example.txt # Safe evaluator setup template
    run.sh
    test.sh
    API.md
  tests/               # HTTP integration and optional browser smoke tests
  Dockerfile
```

### FOP assignment requirements

- Core Java only for server/business logic (no Spring Boot, database, or third-party Java libraries). The required Scanner text menu and React GUI use the same services.
- OOP, encapsulated data models, inheritance and runtime polymorphism using an abstract Appliance class.
- Arrays and counters for appliances, rooms, usage logs, readings, serialization and calculations. No Java Collections used for storing app objects.
- Custom exceptions thrown by model/service validation and caught by HTTP server.
- TXT reads, writes and reloads. Default directory `backend/data` when running `run.sh`.
- React GUI connected to Java REST API; OpenAI and Google Weather integration are server-side.
- Input validation (rate, budget, duration, quantity, wattage, category, room).
- All AI network calls use AIHelper.ask(String), HttpURLConnection and String-based JSON. The key comes from private config.txt. Missing keys/network throw AIServiceException, which is caught for a clear fallback. Assistant replies are archived in ai_log.txt before display.
- Weather is never fabricated. Watt AI asks for confirmation before actual usage is written. Ambiguous parser results ask for clarification.
- Java calculates each date as watts × quantity × scheduled hours × duty cycle ÷ 1000, then sums the forecast dates. Weekly schedules and date exceptions affect the result. The flat RM/kWh rate is not an official tariff calculator. Usage logs are self-reported runtime estimates, separate from cumulative meter readings. Graphs clearly describe their schedule and override source. The billing-period field remains a saved preference; forecasts use the next 30 days.
- Potential savings use a hypothetical 25% runtime reduction of adjustable devices only, excluding every always-on device. The simulator scales runtime on active scheduled dates, retaining zero-hour days and protected devices. It neither changes schedules nor controls appliances.
- Text history stores up to 100 active appliances, 20 rooms, 365 meter readings, 10,000 usage logs, 10,000 dated schedule snapshots and 10,000 date exceptions per household. OCR meter scanning and smart meter integration remain intentionally marked Coming Soon, as in the original design.
- One household-user role, with the complete menus described in [the compliance and course-topic mapping](docs/COURSEWORK_COMPLIANCE.md). This is a single-household coursework application.
- Every generated report is archived by Java as TXT; the GUI also downloads CSV. All TXT schemas are documented in [FILE_FORMATS.md](docs/FILE_FORMATS.md).

## Test the application

```sh
bash backend/test.sh
npm run build
node tests/fullstack.mjs
```

The test script compiles Java and runs the original backend checks, dated-clock enhancement regressions, HttpURLConnection fixture tests and scripted Scanner user flows. The integration test starts a separate server on port 18080 using a temporary data folder, exercises the actual HTTP API and serves the built React HTML. It does not use your personal data or live API keys. The key-backed Google/OpenAI network calls cannot be verified until configured; original Java fixture tests and offline behavior are covered.

### Optional browser validation

With Python Playwright and Chromium installed, run `python3 tests/browser_smoke.py` after the Java checks and React build. This launches an isolated household and exercises chat schedule edits, protected forms, photo prompt and import confirmation, reminder dismissal, the simulator and a mobile viewport. No personal household data or live API keys are used.

### Stored data and upgrades

The default runtime directory is `backend/data`. For an existing installation, back up its TXT files, then point the enhanced app's `DATA_DIR` at a **copy** of that directory. Do not run both versions against the same files. No existing installation or repository is changed by this new repository.

Legacy eight/nine-field appliance records are supported. On first load, each existing device's earliest known manual log is used as its tracking start; devices with no date evidence start on the upgrade date. A first weekly review is requested. Existing logs are preserved. The inventory file now stores extended appliance rows plus `@PLAN`, `@OVERRIDE` and `@REVIEW` records in one atomic TXT write, keeping schedule history and settings together. Earlier versions cannot read this new format; retain the backup if reverting.

`backend/sample-data` contains synthetic TXT examples for coursework. To try them, copy that directory into a separate runtime data folder and set `DATA_DIR` to that copy. The application normally starts empty; no household data or real API keys are committed. See `docs/ENHANCEMENTS.md` for the feature contract, `docs/FILE_FORMATS.md` for every TXT layout, and `docs/COURSEWORK_COMPLIANCE.md` for the requirement-to-code mapping, SDG explanation and remaining team submission steps.

## Production build without Docker

From repository root:
```sh
npm ci
npm run build
STATIC_DIR="$PWD/dist" bash backend/run.sh
```
Open http://localhost:8080. One Java process now serves both the built frontend and the API.

## Free hosting options

### A. Local demo / self-host (best for presentation)
Use the production build above. TXT data lives on your own machine. For a remote demo, expose it only via an HTTPS reverse proxy/tunnel with access controls, with `APP_PASSWORD` set; never expose plain HTTP with credentials to the internet. Your computer must remain powered on and connected.

### B. Oracle Cloud Always Free eligible VM (best for persistent cloud hosting, if available)
See https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm .
Create an Always Free-eligible Linux VM in your home region with persistent boot/block storage, install Docker, clone this repo using your GitHub-authorized access, and run:
```sh
docker build -t savethewatt .
mkdir -p "$HOME/savethewatt-data"
# Copy backend/.env.example to a private file and set APP_PASSWORD.
# Also prepare a separate private config.txt using backend/config.example.txt.
cp backend/.env.example "$HOME/savethewatt.env"
cp backend/config.example.txt "$HOME/savethewatt-config.txt"
chmod 600 "$HOME/savethewatt-config.txt"
chmod 600 "$HOME/savethewatt.env"
# Edit the env file before starting: set a long, unique APP_PASSWORD.
docker run -d --name savethewatt --restart unless-stopped \
  --env-file "$HOME/savethewatt.env" \
  -p 127.0.0.1:8080:8080 \
  -v "$HOME/savethewatt-data:/app/data" \
  -v "$HOME/savethewatt-config.txt:/app/config.txt:ro" savethewatt
```
For an internet-facing deployment, configure an HTTPS reverse proxy (e.g. Caddy with a domain and TLS), opening only required TLS web ports and keeping port 8080 private. The single shared password protects the site and APIs. Use a strong unique password and backups; this is not a multi-tenant service. Oracle capacity is not guaranteed, idle instances can be reclaimed, and usage outside Always Free limits may cost money. Verify the cost estimate and avoid billable resources. Keep backups of TXT files.

### C. Render free web service (quick demo only, not recommended for permanent storage)
Connect your GitHub repo, choose **Docker** runtime, set `APP_PASSWORD` (required for cloud bind), provide a private config.txt as a platform secret file and set `CONFIG_FILE` to its path; set health check path to `/api/health`. Render supplies PORT. Add `FRONTEND_ORIGIN` as your actual HTTPS Render URL if needed. Render hosts the HTTPS UI and Java API together; no separate frontend deploy. Free web services spin down after inactivity and file changes can disappear on restart/redeploy; free persistent disks are unavailable. Use only dummy demo data. See https://render.com/docs/free .

### Deployment environment variables

| Variable | Purpose |
|---|---|
| PORT | HTTP port (default 8080) |
| HOST | Default 127.0.0.1; Docker sets 0.0.0.0 |
| DATA_DIR | Persistent TXT directory |
| STATIC_DIR | Built React dist directory |
| FRONTEND_ORIGIN | Allowed separate React origin, if needed |
| APP_USERNAME | Optional shared account username (default savethewatt) |
| APP_PASSWORD | Password required for non-local bind |
| CONFIG_FILE | Optional path to the private config.txt; keys remain inside that TXT file |

Docker data is stored in a mounted volume; never commit the actual household text files or API keys. For the full coursework demonstration, use the live Java backend and ideally configure both API keys.

## Track, SDG and submission status

Track 4: Environment & Sustainability. SaveTheWatt supports **SDG 7: Affordable and Clean Energy**, particularly awareness of energy efficiency under target 7.3, by estimating device usage, comparing adjustable routines and helping households identify avoidable consumption. The software does not claim measured environmental improvements or replace actual meter verification. The official UN goal reference and the project-specific explanation appear in `docs/COURSEWORK_COMPLIANCE.md`.

Technical requirements are implemented and tested in this repository. The team must separately verify four students from the same OCC, compulsory UM SiswaMail portal registration, the lecturer's four required deliverables, actual member contributions and the submission deadline. The provided instructions specify 10 December 2026 at 11:00 pm, with delivery to both the hackathon portal and Spectrum/course platform. The repository does not claim that registration or submission has been completed.
