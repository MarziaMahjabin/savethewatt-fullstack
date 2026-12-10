"""Run the real Java main class with Scanner input and isolated TXT data; no API keys required."""
import json
import os
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
checks = 0


def check(condition, name):
    global checks
    assert condition, name
    checks += 1
    print('PASS:', name, flush=True)


with tempfile.TemporaryDirectory(prefix='savethewatt-main-') as temp:
    data = Path(temp) / 'household'
    config = Path(temp) / 'config.txt'
    config.write_text('# Key deliberately blank to demonstrate fallback\nOPENAI_API_KEY=\nOPENAI_MODEL=test-model\n', encoding='utf-8')
    command = ['java', '-cp', str(ROOT / 'backend/out'), 'savethewatt.Main', '--console', '--config', str(config), '--data', str(data)]
    env = dict(os.environ, OPENAI_API_KEY='ignored-environment-value', GOOGLE_WEATHER_API_KEY='')
    script = 'bad\n2\nKitchen Fridge\n4\nKitchen\n100\n1\n0.5\ny\n8\nCan I reduce fridge hours?\n8\nHow can I save energy?\n15\n0\n'
    first = subprocess.run(command, cwd=ROOT, env=env, input=script, capture_output=True, text=True, encoding='utf-8', timeout=15)
    check(first.returncode == 0, 'Main launches and exits the real Scanner console')
    check('Enter a whole number' in first.stdout and 'Saved:' in first.stdout, 'Malformed menu input recovers before a valid device is added')
    check('24/7' in first.stdout and '|true|' in (data / 'appliances.txt').read_text(), 'Actual console stores a protected fridge with full-day power')
    check('AIServiceException' in first.stderr and 'AI service is unavailable' in first.stdout, 'Blank config.txt uses required exception and fallback despite an environment key')
    rows = [json.loads(line) for line in (data / 'ai_log.txt').read_text().splitlines()]
    check(len(rows) == 2 and all('reply' in row['response'] for row in rows), 'Both displayed assistant replies are saved to TXT')
    check('ignored-environment-value' not in (data / 'ai_log.txt').read_text(), 'Environment credential never reaches the request or AI log')
    reports = list((data / 'reports').glob('*.txt'))
    check(len(reports) == 1 and 'Kitchen Fridge' in reports[0].read_text(), 'Actual main-class report is written by Java to a TXT archive')
    again = subprocess.run(command, cwd=ROOT, env=env, input='1\n16\n0\n', capture_output=True, text=True, encoding='utf-8', timeout=15)
    check(again.returncode == 0 and 'Kitchen Fridge' in again.stdout and 'STAYS ON 24/7' in again.stdout, 'A separate Java process reloads the saved appliance')
    check('AI service is unavailable' in again.stdout and 'must stay on 24/7' in again.stdout, 'A separate Java process reloads prior assistant responses')
    eof = subprocess.run(command, cwd=ROOT, env=env, input='', capture_output=True, text=True, encoding='utf-8', timeout=15)
    check(eof.returncode == 0 and 'Goodbye' in eof.stdout, 'Empty input exits the actual console cleanly')
    help_run = subprocess.run(['java', '-cp', str(ROOT / 'backend/out'), 'savethewatt.Main', '--help'], cwd=ROOT, capture_output=True, text=True, timeout=15)
    check(help_run.returncode == 0 and '--console' in help_run.stdout, 'IDE and command-line users can inspect launch options')

print(f'ALL {checks} MAIN-CLASS CONSOLE CHECKS PASSED.')
