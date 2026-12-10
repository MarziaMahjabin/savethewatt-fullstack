"""Optional browser smoke test: pip install playwright; Chromium must be installed.
Uses a temporary household, never the user's data, and no live API keys.
Run after bash backend/test.sh and npm run build.
"""
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import time
import urllib.request
from datetime import datetime, timedelta
from zoneinfo import ZoneInfo
from playwright.sync_api import sync_playwright, expect

ROOT = Path(__file__).resolve().parents[1]
BASE = 'http://127.0.0.1:18081'
checks = 0

def check(name):
    global checks
    checks += 1
    print('PASS:', name, flush=True)

def api(path, body=None):
    req = urllib.request.Request(BASE + '/api/ui/' + path, data=None if body is None else json.dumps(body).encode(), headers={'Content-Type': 'application/json'})
    with urllib.request.urlopen(req, timeout=10) as response:
        return json.load(response)

with tempfile.TemporaryDirectory(prefix='savethewatt-browser-') as temp:
    today = datetime.now(ZoneInfo('Asia/Kuala_Lumpur')).date()
    # Start with an old inventory to exercise legacy migration, graph continuation and due reminders.
    Path(temp, 'rooms.txt').write_text('R001|Kitchen\nR002|Living Room\n')
    Path(temp, 'appliances.txt').write_text('A001|COOLING|Kitchen Fridge|R001|100|24|1|0.5|Refrigerator\nA002|COOLING|Living Room AC|R002|1000|6|1|1|Air Conditioner\n')
    Path(temp, 'usage_logs.txt').write_text(f'fixture|A002|Living Room AC|{today-timedelta(days=2)}|60|1|0.5\n')
    env = dict(os.environ, PORT='18081', HOST='127.0.0.1', DATA_DIR=temp, CONFIG_FILE=str(Path(temp)/'config.txt'), STATIC_DIR=str(ROOT/'dist'), OPENAI_API_KEY='', GOOGLE_WEATHER_API_KEY='', APP_PASSWORD='')
    server = subprocess.Popen(['java', '-cp', str(ROOT/'backend/out'), 'savethewatt.Main'], cwd=ROOT, env=env, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    try:
        for _ in range(100):
            try:
                api('dashboard')
                break
            except Exception:
                time.sleep(.05)
        api('onboarding/complete', {'ratePerKwh': .5, 'monthlyBudget': 180, 'previousMonthBill': None, 'trackingMethod': 'Manual Tracking'})
        with sync_playwright() as p:
            chromium = os.environ.get('CHROMIUM_EXECUTABLE')
            if not chromium and not Path(p.chromium.executable_path).is_file():
                chromium = shutil.which('chromium') or shutil.which('chromium-browser')
            browser = p.chromium.launch(**({'executable_path': chromium} if chromium else {}), headless=True, args=['--no-sandbox'])
            page = browser.new_page(viewport={'width': 1440, 'height': 1050})
            errors = []
            page.on('pageerror', lambda error: errors.append(str(error)))
            page.goto(BASE)
            expect(page.get_by_text('Your weekly usage check-in is due')).to_be_visible()
            check('Weekly check-in reminder is visible after migration')
            page.get_by_role('button', name='Review with Watt AI', exact=True).click()
            expect(page.get_by_role('button', name='Save schedule and weekly check-in')).to_be_visible()
            expect(page.get_by_label('Kitchen Fridge Mon hours')).to_be_disabled()
            expect(page.get_by_label('Kitchen Fridge Mon hours')).to_have_value('24')
            check('Embedded chat review locks fridge at 24 hours')
            page.get_by_label('Living Room AC Tue hours').fill('0')
            page.get_by_role('button', name='Save schedule and weekly check-in').click()
            expect(page.get_by_text('Your weekly usage check-in is due')).to_have_count(0)
            assert api('appliances')['appliances'][1]['weeklyHours'][1] == 0
            check('Chat save updates schedule, refreshes dashboard and dismisses reminder')
            page.get_by_role('button', name='Import devices from photos', exact=True).click()
            expect(page.get_by_label('Photo analysis prompt')).to_contain_text('savethewatt_devices_v1')
            check('Photo import prompt is available from Watt AI')
            interchange = {'schema': 'savethewatt_devices_v1', 'devices': [{'name': 'Photo Desk Fan', 'category': 'Fan', 'room': 'Bedroom', 'watts': 45, 'qty': 1, 'hours': 6, 'weeklyHours': [6,6,6,6,6,0,0], 'alwaysOn': False, 'dutyCycle': 1, 'powerSource': 'label', 'notes': 'Check label.'}]}
            page.get_by_label('Message Watt AI').fill(json.dumps(interchange))
            page.get_by_role('button', name='Send', exact=True).click()
            expect(page.get_by_role('button', name='Add 1 device to dashboard')).to_be_visible()
            assert len(api('appliances')['appliances']) == 2
            check('Pasted device JSON renders editable review before writing')
            page.get_by_role('button', name='Add 1 device to dashboard').click()
            expect(page.get_by_text('✓ Added 1 device to your dashboard.')).to_be_visible()
            assert len(api('appliances')['appliances']) == 3
            check('Photo review confirmation adds the device to Java inventory')
            # Navigate using known application labels; verify the details drawer never recommends fridge reductions.
            page.get_by_role('button', name='My Devices', exact=True).click()
            page.get_by_role('button').filter(has=page.get_by_role('heading', name='Kitchen Fridge')).click()
            expect(page.get_by_text('Stays on 24/7', exact=True)).to_be_visible()
            assert 'Reducing daily runtime' not in page.get_by_role('dialog', name='Appliance details').inner_text()
            check('Fridge details explain continuous power without runtime-reduction advice')
            page.get_by_role('button', name='Edit Device', exact=True).click()
            expect(page.get_by_label('Hours on active days')).to_be_disabled()
            expect(page.get_by_label('Kitchen Fridge Sun hours')).to_have_value('24')
            page.get_by_role('button', name='Cancel', exact=True).click()
            check('Manual edit form also protects fridge runtime')
            page.get_by_role('button', name='Insights', exact=True).click()
            expect(page.locator('input[id="sim-slider-A001"]')).to_have_count(0)
            check('Savings simulator has no fridge slider')
            page.get_by_role('button', name='Watt AI', exact=True).click()
            page.set_viewport_size({'width': 390, 'height': 844})
            page.get_by_role('button', name='Review weekly usage', exact=True).click()
            expect(page.get_by_role('button', name='Save schedule and weekly check-in').last).to_be_visible()
            width = page.evaluate('({viewport:innerWidth,body:document.documentElement.scrollWidth})')
            assert width['body'] <= width['viewport'] + 2, width
            check('Weekly review fits a 390px mobile viewport without page overflow')
            assert not errors, errors
            check('No browser JavaScript errors during full user flows')
            browser.close()
    finally:
        server.terminate()
        server.wait(timeout=10)
print(f'ALL {checks} BROWSER CHECKS PASSED.')
