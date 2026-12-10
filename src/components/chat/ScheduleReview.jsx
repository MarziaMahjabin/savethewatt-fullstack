import React, { useState } from 'react';
import { WeeklyHoursEditor } from '../schedules/WeeklyHoursEditor';

export function ScheduleReview({ message, appliances, onConfirm }) {
  const [changes, setChanges] = useState(message.scheduleChanges || []);
  const [dates, setDates] = useState(message.dateChanges || []);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const adjustable = appliances.filter(a => !a.alwaysOn);
  if (message.actionConfirmed) return <p role="status">✓ {message.actionSummary}</p>;
  return <form className="chat-action-stack" onSubmit={async e => {
    e.preventDefault(); setSaving(true); setError('');
    try {
      await onConfirm(message.id, 'schedule', { changes: changes.map(c => ({ applianceId: c.applianceId, weeklyHours: c.weeklyHours.map(Number) })),
        dateChanges: dates.map(d => ({ ...d, hours: Number(d.hours), to: d.to || d.from })), reviewed: true });
    } catch (err) { setError(err.message || 'Unable to save schedule.'); }
    finally { setSaving(false); }
  }}>
    {changes.map((c, i) => <div key={c.applianceId} className="import-device">
      <h4 className="text-title-md">{c.name}</h4>
      <WeeklyHoursEditor name={c.name} hours={c.weeklyHours} alwaysOn={c.alwaysOn} disabled={saving}
        onChange={weeklyHours => setChanges(old => old.map((v, j) => i === j ? { ...v, weeklyHours } : v))} />
    </div>)}
    <h4 className="text-title-md">Days away or one-off changes</h4>
    <p className="text-body-sm text-muted">A date exception takes priority over the routine and logged usage for that device. Use 0 for a holiday; normal usage resumes afterward. Fridges and other protected devices stay on.</p>
    {message.existingDateChanges?.length > 0 && <details className="text-body-sm"><summary>Saved upcoming date exceptions ({message.existingDateChanges.length})</summary>
      {message.existingDateChanges.map((d, i) => <p key={i}>{d.name}: {d.from} to {d.to}, {d.hours}h/day</p>)}
      <p>To change an existing exception, add the same dates below with the new hours.</p>
    </details>}
    {dates.map((d, i) => <fieldset className="import-device" disabled={saving} key={i}>
      <legend className="text-label-md">Date exception {i + 1}</legend>
      <label className="form-field text-body-sm">Device<select className="select" value={d.applianceId} required onChange={e => setDates(old => old.map((v, j) => i === j ? { ...v, applianceId: e.target.value } : v))}>
        {adjustable.map(a => <option value={a.id} key={a.id}>{a.name}</option>)}
      </select></label>
      <div className="import-fields">
        {['from', 'to'].map(key => <label className="form-field text-body-sm" key={key}>{key === 'from' ? 'From' : 'Until'}<input type="date" className="input" required value={d[key]} onChange={e => setDates(old => old.map((v, j) => i === j ? { ...v, [key]: e.target.value } : v))} /></label>)}
        <label className="form-field text-body-sm">Hours per day<input type="number" className="input" required min="0" max="24" step="0.25" value={d.hours} onChange={e => setDates(old => old.map((v, j) => i === j ? { ...v, hours: e.target.value } : v))} /></label>
      </div>
      <button type="button" className="btn btn-subtle btn-sm" onClick={() => setDates(old => old.filter((_, j) => i !== j))}>Remove this proposal</button>
    </fieldset>)}
    {adjustable.length > 0 && <button type="button" className="btn btn-secondary btn-sm" disabled={saving} onClick={() => setDates(old => [...old, { applianceId: adjustable[0].id, from: '', to: '', hours: 0 }])}>Add date exception</button>}
    {error && <p role="alert" className="text-error text-body-sm">{error}</p>}
    <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving…' : 'Save schedule and weekly check-in'}</button>
  </form>;
}
