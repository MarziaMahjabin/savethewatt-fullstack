import React from 'react';

/**
 * Interactive appliance cost breakdown list.
 * Displays top consuming devices and opens the Appliance Details drawer on click.
 */
export function CostBreakdown({ appliances, totalBill, onInspectDevice, onViewAllDevices }) {
  const topDevices = [...appliances].sort((a, b) => b.monthlyCost - a.monthlyCost).slice(0, 4);

  return (
    <article
      className="card col-span-5"
      style={{
        padding: '24px',
        display: 'flex',
        flexDirection: 'column',
        justifyContent: 'space-between',
        gap: '16px',
      }}
    >
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
        <div style={{ minWidth: 0 }}>
          <h2 className="text-headline-sm">Cost Breakdown by Device</h2>
          <p className="text-body-sm text-muted">Click a device to inspect details</p>
        </div>
        <button
          type="button"
          onClick={onViewAllDevices}
          style={{
            background: 'none',
            border: 'none',
            padding: 0,
            color: 'var(--color-primary)',
            fontSize: '12px',
            fontWeight: 600,
            whiteSpace: 'nowrap',
          }}
        >
          All devices
        </button>
      </div>

      {topDevices.length === 0 ? (
        <div
          style={{
            padding: '28px 16px',
            borderRadius: 'var(--radius-md)',
            backgroundColor: 'var(--color-surface-subtle)',
            textAlign: 'center',
          }}
        >
          <p className="text-body-md text-muted">
            No devices registered yet. Add an appliance to see its estimated cost share.
          </p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
          {topDevices.map((device) => {
            const share = totalBill > 0 ? Math.round((device.monthlyCost / totalBill) * 100) : 0;
            return (
              <button
                key={device.id}
                type="button"
                onClick={() => onInspectDevice(device)}
                style={{
                  width: '100%',
                  textAlign: 'left',
                  padding: '8px',
                  borderRadius: 'var(--radius-md)',
                  border: 'none',
                  backgroundColor: 'transparent',
                  display: 'flex',
                  flexDirection: 'column',
                  gap: '6px',
                  transition: 'background-color 120ms ease-out',
                }}
                onMouseEnter={(e) => {
                  e.currentTarget.style.backgroundColor = 'var(--color-surface-subtle)';
                }}
                onMouseLeave={(e) => {
                  e.currentTarget.style.backgroundColor = 'transparent';
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
                  <span
                    className="text-label-md"
                    style={{
                      overflow: 'hidden',
                      textOverflow: 'ellipsis',
                      whiteSpace: 'nowrap',
                      color: 'var(--color-on-surface)',
                    }}
                  >
                    {device.name}
                  </span>
                  <span className="font-headline text-label-md tabular-nums" style={{ flexShrink: 0 }}>
                    RM {device.monthlyCost.toFixed(2)} ({share}%)
                  </span>
                </div>
                <div className="meter-track" style={{ height: '8px' }}>
                  <div
                    className="meter-fill"
                    style={{
                      width: `${Math.max(4, share)}%`,
                      backgroundColor: 'var(--color-primary)',
                    }}
                  />
                </div>
              </button>
            );
          })}
        </div>
      )}
    </article>
  );
}
