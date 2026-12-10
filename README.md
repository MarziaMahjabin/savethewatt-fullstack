# SaveTheWatt ⚡

A fullstack home electricity-management application built with a **React** frontend and a **Core Java** backend (zero third-party Java frameworks or databases — all business logic, validation, and TXT persistence run in pure Java).

Built for **Track 4: Environment & Sustainability** (supporting **UN SDG 7: Affordable and Clean Energy**).

---

## Prerequisites

Make sure you have the following installed:

- **Java JDK 21** (Java 17 or newer also works)
- **Node.js 22 LTS** (Node.js 18 or newer also works)
- **Git**

---

## How to Run (Web App)

### 1. Clone & Install Dependencies

```sh
git clone https://github.com/MarziaMahjabin/savethewatt-fullstack.git
cd savethewatt-fullstack
npm install
```

### 2. Start the Java Backend (Terminal 1)

**macOS / Linux / Git Bash:**

```sh
bash backend/run.sh
```

**Windows (PowerShell):**

```powershell
cd backend
New-Item -ItemType Directory -Force out | Out-Null
$files = Get-ChildItem src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $files
java -cp out savethewatt.Main
```

When ready, you will see:
`SaveTheWatt Java backend: http://127.0.0.1:8080/api/health`

### 3. Start the React Frontend (Terminal 2)

From the project root:

```sh
npm run dev
```

### 4. Open the App

Open **http://localhost:5173** in your browser.

> **Note:** Vite automatically proxies all `/api` requests to the Java backend on port `8080`. Keep both terminals running while using the app.

---

## Alternative Ways to Run

### Single-Command Production Mode

Build the React app and serve both the UI and API directly from Java:

```sh
npm install
npm run build
STATIC_DIR="$PWD/dist" bash backend/run.sh
```

Then open **http://localhost:8080**.

### Java Console Menu (CLI Mode)

To test the Scanner-based text menu (powered by the same Java services and TXT storage):

```sh
bash backend/run.sh --console
```

*(On Windows PowerShell, append `--console` to `java -cp out savethewatt.Main --console`.)*

---

## Optional: API Keys (`config.txt`)

**No API keys are required to run or evaluate the project.** Device management, schedules, billing forecasts, savings simulation, photo-import JSON validation, TXT/CSV reports, and Watt AI's rule-based fallback all work out of the box.

To optionally enable live OpenAI chat or Google Weather:

1. Copy the template file:
   ```sh
   cp backend/config.example.txt backend/config.txt
   ```
   *(Windows PowerShell: `Copy-Item backend/config.example.txt backend/config.txt`)*
2. Open `backend/config.txt` and add your `OPENAI_API_KEY` and/or `GOOGLE_WEATHER_API_KEY`.
3. Restart the Java backend.

---

## Quick Demo Guide for Judges

1. **Onboarding:** Set your electricity rate (RM/kWh), monthly budget, and add initial appliances.
2. **Dashboard (`Overview`):** View estimated daily/weekly/monthly consumption charts, 30-day bill forecast, and budget warnings.
3. **24/7 Protected Appliances (`My Devices`):** Add or edit appliances. Refrigerators/freezers and devices marked **Must stay on 24/7** cannot be reduced below 24 hours/day.
4. **Watt AI (`Watt AI`):**
   - Ask energy questions or request advice based on your saved appliances.
   - Try natural-language scheduling, e.g.:
     - `Washing Machine 1 hour on Sunday; Rice Cooker 30 minutes Monday to Friday`
     - `Living Room AC 0 hours from 2026-12-18 to 2026-12-20`
   - Try **Photo-Assisted Device Import** (`Give me the photo import prompt`) to generate a prompt for any external image AI and paste back the resulting JSON for Java validation.
5. **Savings Simulator & Reports (`Insights`):** Test hypothetical runtime reductions on adjustable devices and export reports (saved as `.txt` in `backend/data/reports/` and downloadable as `.csv`).

---

## Run Automated Tests

```sh
npm test
```

This runs the Java unit/integration tests (`bash backend/test.sh`), builds the frontend (`npm run build`), and runs the end-to-end HTTP suite (`node tests/fullstack.mjs`).

---

## Project Structure & Technical Docs

```text
savethewatt-fullstack/
├── src/                  # React UI (pages, components, API client, styles)
├── backend/
│   ├── src/savethewatt/  # Core Java server, services, models, TXT FileManager, AI/Weather
│   ├── tests/            # Java test suites
│   ├── sample-data/      # Sample TXT datasets
│   ├── run.sh            # Compile & start Java backend
│   └── test.sh           # Compile & run Java tests
├── tests/                # Fullstack HTTP & smoke tests
└── docs/                 # Detailed technical & coursework documentation
```

For deeper technical details, see:
- [Coursework Compliance & Topic Map](docs/COURSEWORK_COMPLIANCE.md)
- [Enhancement Rules & Calculation Logic](docs/ENHANCEMENTS.md)
- [TXT Persistence File Formats](docs/FILE_FORMATS.md)
- [Backend REST API Reference](backend/API.md)
