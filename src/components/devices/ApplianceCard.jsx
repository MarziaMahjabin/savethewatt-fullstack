import React from 'react';
import { Icon, getCategoryIconName } from '../common/Icon';
import { isContinuousDevice } from '../schedules/WeeklyHoursEditor';

/**
 * Individual appliance summary card used on the My Devices page.
 * Highlights high-consumption appliances with a Warning Amber border and badge.
 */
export function ApplianceCard({ appliance, onInspect }) {
  const isHighDraw = appliance.monthlyCost > 30 || appliance.monthlyKwh > 75;

  return (
    <article
      role="button"
      tabIndex={0}
      onClick={() => onInspect(appliance)}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          onInspect(appliance);
        }
      }}
      className="card"
      style={{
        padding: '20px',
        borderColor: isHighDraw ? 'var(--color-warning)' : 'var(--color-outline)',
        display: 'flex',
        flexDirection: 'column',
        justifyContent: 'space-between',
        gap: '16px',
        cursor: 'pointer',
        transition: 'background-color 120ms ease-out',
      }}
      onMouseEnter={(e) => {
        e.currentTarget.style.backgroundColor = 'var(--color-surface-subtle)';
      }}
      onMouseLeave={(e) => {
        e.currentTarget.style.backgroundColor = 'var(--color-surface-card)';
      }}
    >
      <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: '8px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '12px', minWidth: 0 }}>
          <span
            style={{
              width: '40px',
              height: '40px',
              borderRadius: 'var(--radius-md)',
              backgroundColor: 'var(--color-surface-subtle)',
              border: '1px solid var(--color-outline)',
              color: 'var(--color-primary)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <Icon name={getCategoryIconName(appliance.category)} size={20} />
          </span>
          <div style={{ minWidth: 0 }}>
            <h3
              className="text-title-md"
              style={{
                overflow: 'hidden',
                textOverflow: 'ellipsis',
                whiteSpace: 'nowrap',
              }}
            >
              {appliance.name}
            </h3>
            <p
              className="text-body-sm text-muted"
              style={{
                overflow: 'hidden',
                textOverflow: 'ellipsis',
                whiteSpace: 'nowrap',
              }}
            >
              {appliance.room} · {appliance.category}
            </p>
          </div>
        </div>

        {isHighDraw && <span className="badge badge-warning">High Draw</span>}
      </div>

      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(3, 1fr)',
          gap: '8px',
          paddingTop: '12px',
          borderTop: '1px solid var(--color-outline-variant)',
        }}
      >
        <div>
          <p className="text-body-sm text-muted">Wattage</p>
          <p className="font-headline text-label-md tabular-nums">
            {appliance.watts}W × {appliance.qty}
          </p>
        </div>
        <div>
          <p className="text-body-sm text-muted">Runtime</p>
          <p className="font-headline text-label-md tabular-nums">{isContinuousDevice(appliance) ? '24/7' : `${appliance.hours}h · ${appliance.weeklyHours?.filter(h => h > 0).length ?? 7}d/wk`}</p>
        </div>
        <div style={{ textAlign: 'right' }}>
          <p className="text-body-sm text-muted">Est./mo</p>
          <p className="font-headline text-label-md text-primary tabular-nums">
            RM {appliance.monthlyCost.toFixed(2)}
          </p>
        </div>
      </div>
    </article>
  );
}
