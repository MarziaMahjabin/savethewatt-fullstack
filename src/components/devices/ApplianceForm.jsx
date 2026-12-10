import React, { useState, useEffect } from 'react';
import { Modal } from '../common/Modal';
import { WeeklyHoursEditor, isContinuousDevice } from '../schedules/WeeklyHoursEditor';
import { APPLIANCE_CATEGORIES, HOUSEHOLD_ROOMS } from '../../data/mockData';

/**
 * Modal form for adding a new appliance or editing an existing one.
 */
export function ApplianceForm({ isOpen, initialAppliance, onClose, onSave }) {
  const isEditing = Boolean(initialAppliance);

  const [name, setName] = useState('');
  const [category, setCategory] = useState('Air Conditioner');
  const [room, setRoom] = useState('Living Room');
  const [watts, setWatts] = useState(1000);
  const [qty, setQty] = useState(1);
  const [hours, setHours] = useState(2);
  const [weeklyHours, setWeeklyHours] = useState(Array(7).fill(2));
  const [alwaysOn, setAlwaysOn] = useState(false);
  const [dutyCycle, setDutyCycle] = useState(1);
  const continuous = isContinuousDevice({name, category, alwaysOn});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!isOpen) return;
    if (initialAppliance) {
      setName(initialAppliance.name);
      setCategory(initialAppliance.category);
      setRoom(initialAppliance.room || 'Other');
      setWatts(initialAppliance.watts);
      setQty(initialAppliance.qty);
      setHours(initialAppliance.hours);
      setWeeklyHours(initialAppliance.weeklyHours || Array(7).fill(initialAppliance.hours));
      setAlwaysOn(Boolean(initialAppliance.alwaysOn));
      setDutyCycle(initialAppliance.dutyCycle ?? 1);
    } else {
      setName('');
      setCategory('Air Conditioner');
      setRoom('Living Room');
      setWatts(1000);
      setQty(1);
      setHours(2);
      setWeeklyHours(Array(7).fill(2));
      setAlwaysOn(false);
      setDutyCycle(1);
    }
    setError('');
  }, [isOpen, initialAppliance]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    const trimmedName = name.trim();
    const parsedWatts = parseFloat(watts);
    const parsedQty = parseInt(qty, 10);
    const parsedHours = parseFloat(hours);

    if (!trimmedName) {
      setError('Appliance name is required.');
      return;
    }
    if (Number.isNaN(parsedWatts) || parsedWatts < 1) {
      setError('Wattage must be at least 1W.');
      return;
    }
    if (Number.isNaN(parsedQty) || parsedQty < 1 || parsedQty > 50) {
      setError('Quantity must be between 1 and 50.');
      return;
    }
    if (Number.isNaN(parsedHours) || parsedHours < 0 || parsedHours > 24) {
      setError('Daily usage hours must be between 0 and 24.');
      return;
    }

    setSaving(true);
    try {
      await onSave({
        ...(initialAppliance ? { id: initialAppliance.id } : {}),
        name: trimmedName,
        category,
        room,
        watts: parsedWatts,
        qty: parsedQty,
        hours: continuous ? 24 : parsedHours,
        weeklyHours: continuous ? Array(7).fill(24) : weeklyHours.map(Number),
        alwaysOn: continuous,
        dutyCycle: Number(dutyCycle),
      });
      onClose();
    } catch (err) {
      setError(err.message || 'Unable to save appliance.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={isEditing ? 'Edit Appliance' : 'Add Appliance'}
    >
      <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
        <div className="form-field">
          <label htmlFor="modal-device-name" className="text-label-md">
            Appliance Name *
          </label>
          <input
            id="modal-device-name"
            type="text"
            placeholder="e.g. Master Bedroom AC"
            value={name}
            onChange={(e) => setName(e.target.value)}
            className="input"
          />
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
          <div className="form-field">
            <label htmlFor="modal-device-cat" className="text-label-md">
              Category
            </label>
            <select
              id="modal-device-cat"
              value={category}
              onChange={(e) => setCategory(e.target.value)}
              className="select"
            >
              {APPLIANCE_CATEGORIES.map((cat) => (
                <option key={cat} value={cat}>
                  {cat}
                </option>
              ))}
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="modal-device-room" className="text-label-md">
              Room
            </label>
            <select
              id="modal-device-room"
              value={room}
              onChange={(e) => setRoom(e.target.value)}
              className="select"
            >
              {HOUSEHOLD_ROOMS.map((r) => (
                <option key={r} value={r}>
                  {r}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: '12px' }}>
          <div className="form-field">
            <label htmlFor="modal-device-watts" className="text-label-md">
              Wattage (W)
            </label>
            <input
              id="modal-device-watts"
              type="number"
              min="1"
              value={watts}
              onChange={(e) => setWatts(e.target.value)}
              className="input tabular-nums"
            />
          </div>

          <div className="form-field">
            <label htmlFor="modal-device-qty" className="text-label-md">
              Qty
            </label>
            <input
              id="modal-device-qty"
              type="number"
              min="1"
              max="50"
              value={qty}
              onChange={(e) => setQty(e.target.value)}
              className="input tabular-nums"
            />
          </div>

          <div className="form-field">
            <label htmlFor="modal-device-hours" className="text-label-md">
              Hours on active days
            </label>
            <input
              id="modal-device-hours"
              type="number"
              step="0.25"
              min="0"
              max="24"
              value={continuous ? 24 : hours}
              disabled={continuous}
              onChange={(e) => { setHours(e.target.value); setWeeklyHours(old => old.map(h => Number(h) > 0 ? e.target.value : 0)); }}
              className="input tabular-nums"
            />
          </div>
        </div>

        <label className="text-body-sm"><input type="checkbox" checked={continuous}
          disabled={category === 'Refrigerator' || /\b(fridge|refrigerator|freezer)\b/i.test(name)}
          onChange={e => setAlwaysOn(e.target.checked)} /> Must stay on 24/7 (for example, a router or security device)</label>
        <WeeklyHoursEditor name={name || 'Device'} hours={weeklyHours} alwaysOn={continuous} disabled={saving}
          onChange={values => { setWeeklyHours(values); setHours(Math.max(...values.map(Number))); }} />
        {(category === 'Air Conditioner' || category === 'Refrigerator' || /\b(fridge|refrigerator|freezer)\b/i.test(name)) && <label className="form-field text-label-md">Estimated compressor duty cycle (0–1)
          <input className="input" type="number" min="0.01" max="1" step="0.01" required value={dutyCycle} onChange={e => setDutyCycle(e.target.value)} />
          <span className="text-body-sm text-muted">The fraction of powered time drawing rated watts. Leave 1 if unknown; this may overestimate energy.</span>
        </label>}
        {error && (
          <p className="text-body-sm text-error" role="alert">
            {error}
          </p>
        )}

        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '12px', paddingTop: '8px' }}>
          <button type="button" onClick={onClose} className="btn btn-secondary">
            Cancel
          </button>
          <button type="submit" disabled={saving} className="btn btn-primary">
            {saving ? 'Saving...' : 'Save Appliance'}
          </button>
        </div>
      </form>
    </Modal>
  );
}
