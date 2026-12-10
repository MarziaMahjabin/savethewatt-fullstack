import React from 'react';

export const WEEKDAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
// Presentation hints only; Java remains responsible for enforcing continuous power.
export const isContinuousDevice = (device) => Boolean(device.alwaysOn) || device.category === 'Refrigerator' || /\b(fridge|refrigerator|freezer)\b/i.test(device.name || '');

export function WeeklyHoursEditor({ name, hours, alwaysOn, disabled, onChange }) {
  return <fieldset className="weekly-editor" disabled={disabled}>
    <legend className="text-label-md">Hours by day {alwaysOn && '· stays on 24/7'}</legend>
    <div className="weekly-hours">
      {WEEKDAYS.map((day, index) => <label key={day} className="form-field text-body-sm">
        {day}
        <input type="number" className="input tabular-nums" min="0" max="24" step="0.25"
          aria-label={`${name} ${day} hours`} required value={alwaysOn ? 24 : (hours?.[index] ?? '')}
          disabled={alwaysOn || disabled} onChange={e => {
            const values = [...(hours || Array(7).fill(''))];
            values[index] = e.target.value === '' ? '' : Number(e.target.value);
            onChange(values);
          }} />
      </label>)}
    </div>
    <p className="text-body-sm text-muted">{alwaysOn ? 'Powered all day, every day. Compressor cycling is reflected separately by the duty cycle.' : 'Set unused days to 0. This pattern repeats every week until you change it.'}</p>
  </fieldset>;
}
