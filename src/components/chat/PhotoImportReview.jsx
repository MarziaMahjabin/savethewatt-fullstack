import React, { useState } from 'react';
import { APPLIANCE_CATEGORIES } from '../../data/mockData';
import { WeeklyHoursEditor, isContinuousDevice } from '../schedules/WeeklyHoursEditor';

export function PhotoPrompt({ prompt }) {
  const [copied, setCopied] = useState(false);
  const [error, setError] = useState('');
  return <div className="chat-action-stack">
    <ol className="text-body-sm" style={{ paddingLeft: 20 }}>
      <li>Take a full photo of each device and a sharp close-up of its power label.</li>
      <li>Attach the photos and this prompt in ChatGPT, Gemini, Claude or another image-capable AI.</li>
      <li>Answer its questions about your usage, then paste the returned JSON into Watt AI below.</li>
    </ol>
    <textarea className="input" aria-label="Photo analysis prompt" readOnly rows="9" value={prompt} />
    <button type="button" className="btn btn-primary btn-sm" onClick={async () => {
      try { await navigator.clipboard.writeText(prompt); setCopied(true); setError(''); }
      catch { setError('Select the prompt above and copy it.'); }
    }}>{copied ? 'Prompt copied' : 'Copy photo prompt'}</button>
    {error && <p role="status" className="text-body-sm">{error}</p>}
  </div>;
}

export function PhotoImportReview({ message, onConfirm }) {
  const [devices, setDevices] = useState(() => message.devices.map(d => ({ ...d, watts: d.watts ?? '', hours: d.hours ?? '', weeklyHours: d.weeklyHours || Array(7).fill(d.hours ?? '') })));
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const update = (index, patch) => setDevices(old => old.map((d, i) => i === index ? { ...d, ...patch } : d));
  if (message.actionConfirmed) return <p role="status" className="text-body-md">✓ {message.actionSummary}</p>;
  return <form className="chat-action-stack" onSubmit={async e => {
    e.preventDefault(); setSaving(true); setError('');
    try {
      await onConfirm(message.id, 'import', { devices: devices.map(d => ({ ...d, watts: Number(d.watts), qty: Number(d.qty),
        dutyCycle: Number(d.dutyCycle), alwaysOn: isContinuousDevice(d),
        hours: isContinuousDevice(d) ? 24 : Math.max(...d.weeklyHours.map(Number)),
        weeklyHours: isContinuousDevice(d) ? Array(7).fill(24) : d.weeklyHours.map(Number) })) });
    } catch (err) { setError(err.message || 'Unable to import devices.'); }
    finally { setSaving(false); }
  }}>
    <p className="text-body-sm text-muted">Photos cannot establish your daily routine. Verify the input wattage, usage days and any estimated values before adding.</p>
    {devices.map((d, index) => <fieldset className="import-device" key={index} disabled={saving}>
      <legend className="text-title-md">Device {index + 1}</legend>
      <label className="form-field text-label-md">Name<input className="input" required maxLength="100" value={d.name} onChange={e => update(index, { name: e.target.value })} /></label>
      <div className="import-fields">
        <label className="form-field text-body-sm">Category<select className="select" value={d.category} onChange={e => {
          const category = e.target.value;
          update(index, { category, ...(category === 'Refrigerator' ? { alwaysOn: true, weeklyHours: Array(7).fill(24), hours: 24 } : {}) });
        }}>{APPLIANCE_CATEGORIES.map(c => <option key={c}>{c}</option>)}</select></label>
        <label className="form-field text-body-sm">Room<input className="input" required maxLength="60" value={d.room} onChange={e => update(index, { room: e.target.value })} /></label>
        <label className="form-field text-body-sm">Input watts<input className="input" required type="number" min="0.01" max="100000" step="any" value={d.watts} onChange={e => update(index, { watts: e.target.value })} /></label>
        <label className="form-field text-body-sm">Quantity<input className="input" required type="number" min="1" max="100" value={d.qty} onChange={e => update(index, { qty: e.target.value })} /></label>
        {(d.category === 'Air Conditioner' || d.category === 'Refrigerator' || /\b(fridge|refrigerator|freezer)\b/i.test(d.name)) && <label className="form-field text-body-sm">Duty cycle (0–1)<input className="input" required type="number" min="0.01" max="1" step="0.01" value={d.dutyCycle} onChange={e => update(index, { dutyCycle: e.target.value })} /></label>}
      </div>
      <p className="text-body-sm text-muted">Power source: {d.powerSource}. {d.notes}</p>
      <label className="text-body-sm"><input type="checkbox" checked={isContinuousDevice(d)} disabled={d.category === 'Refrigerator' || /\b(fridge|freezer|refrigerator)\b/i.test(d.name)} onChange={e => update(index, { alwaysOn: e.target.checked, ...(e.target.checked ? { weeklyHours: Array(7).fill(24), hours: 24 } : {}) })} /> Must stay on 24/7</label>
      <WeeklyHoursEditor name={d.name} hours={d.weeklyHours} alwaysOn={isContinuousDevice(d)} onChange={weeklyHours => update(index, { weeklyHours })} />
    </fieldset>)}
    {error && <p className="text-error text-body-sm" role="alert">{error}</p>}
    <button className="btn btn-primary" type="submit" disabled={saving}>{saving ? 'Adding…' : `Add ${devices.length} ${devices.length === 1 ? 'device' : 'devices'} to dashboard`}</button>
  </form>;
}
