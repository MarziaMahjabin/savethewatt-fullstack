import React, { useEffect } from 'react';
import { Icon } from '../common/Icon';
import { isContinuousDevice, WEEKDAYS } from '../schedules/WeeklyHoursEditor';

/**
 * Slide-over drawer displaying detailed estimated consumption for a selected appliance,
 * plus Edit and Delete actions.
 */
export function ApplianceDetails({ appliance, ratePerKwh, onClose, onEdit, onRequestDelete }) {
  useEffect(() => {
    if (!appliance) return undefined;
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [appliance, onClose]);

  if (!appliance) return null;

  const continuous = isContinuousDevice(appliance);
  const dailyKwh = appliance.monthlyKwh / 30;

  return (
    <div
      className="drawer-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label="Appliance details"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="drawer-panel">
        <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
          <div
            style={{
              display: 'flex',
              alignItems: 'flex-start',
              justifyContent: 'space-between',
              paddingBottom: '16px',
              borderBottom: '1px solid var(--color-outline)',
              gap: '12px',
            }}
          >
            <div>
              <h2 className="text-headline-sm">{appliance.name}</h2>
              <p className="text-body-sm text-muted" style={{ marginTop: '2px' }}>
                {appliance.category} · {appliance.room} · {appliance.watts}W × {appliance.qty}
              </p>
            </div>
            <button
              type="button"
              onClick={onClose}
              aria-label="Close drawer"
              className="icon-btn icon-btn-ghost"
            >
              <Icon name="close" size={20} />
            </button>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
            <div
              style={{
                padding: '14px',
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--color-surface-subtle)',
                border: '1px solid var(--color-outline-variant)',
              }}
            >
              <p className="text-body-sm text-muted">Est. Monthly Cost</p>
              <p className="text-headline-md tabular-nums" style={{ marginTop: '4px' }}>
                RM {appliance.monthlyCost.toFixed(2)}
              </p>
            </div>

            <div
              style={{
                padding: '14px',
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--color-surface-subtle)',
                border: '1px solid var(--color-outline-variant)',
              }}
            >
              <p className="text-body-sm text-muted">Est. Monthly Energy</p>
              <p className="text-headline-md tabular-nums" style={{ marginTop: '4px' }}>
                {appliance.monthlyKwh.toFixed(1)} kWh
              </p>
            </div>
          </div>

          <div
            style={{
              padding: '14px',
              borderRadius: 'var(--radius-md)',
              backgroundColor: 'var(--color-surface-subtle)',
              border: '1px solid var(--color-outline-variant)',
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
            }}
          >
            <span className="text-body-sm text-muted">Active-day runtime &amp; forecast average</span>
            <span className="font-headline text-label-md tabular-nums">
              {appliance.hours} h/active day · {dailyKwh.toFixed(2)} kWh/day
            </span>
          </div>

          {appliance.weeklyHours && <div className="text-body-sm"><p className="text-label-md">Weekly routine</p>{WEEKDAYS.map((day, i) => <span key={day} style={{display:'inline-block', marginRight:10}}>{day}: {appliance.weeklyHours[i]}h</span>)}</div>}
          <div
            className="card-accent"
            style={{ padding: '16px', display: 'flex', flexDirection: 'column', gap: '6px' }}
          >
            <p className="font-headline text-label-md">{continuous ? 'Stays on 24/7' : 'Savings from adjustable usage'}</p>
            <p className="text-body-sm text-subtle">{continuous
              ? 'Keep this device powered all day, including holidays. Check maintenance, door seals and efficient settings without reducing its powered hours.'
              : `Try the Insights simulator to explore changes to your active-day runtime. A 25% reduction is estimated at RM ${(appliance.potentialSavingsRm || 0).toFixed(2)}/month.`}</p>
          </div>
        </div>

        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: '12px',
            paddingTop: '16px',
            borderTop: '1px solid var(--color-outline)',
          }}
        >
          <button
            type="button"
            onClick={() => onEdit(appliance)}
            className="btn btn-secondary"
            style={{ flex: 1 }}
          >
            Edit Device
          </button>
          <button
            type="button"
            onClick={() => onRequestDelete(appliance)}
            className="btn btn-danger"
            style={{ flex: 1 }}
          >
            Delete
          </button>
        </div>
      </div>
    </div>
  );
}
