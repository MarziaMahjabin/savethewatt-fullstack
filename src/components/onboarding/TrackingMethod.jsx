import React from 'react';
import { Icon } from '../common/Icon';

/**
 * Onboarding Step 1: Choose electricity tracking method.
 * Manual Tracking is active and selectable; AI Meter Scanning and Smart Meter
 * Connection are clearly marked Coming Soon and disabled.
 */
export function TrackingMethod({ selectedMethod, onSelectMethod, onContinue }) {
  return (
    <section style={{ display: 'flex', flexDirection: 'column', gap: '32px' }}>
      <div style={{ maxWidth: '672px', display: 'flex', flexDirection: 'column', gap: '8px' }}>
        <h1 className="text-display-lg">How would you like to track your electricity?</h1>
        <p className="text-body-lg text-muted">
          Start with manual tracking today—no hardware required. Automated meter scanning and smart
          meter sync are arriving soon.
        </p>
      </div>

      <div className="grid-3" style={{ alignItems: 'stretch' }}>
        {/* Card 1: Manual Tracking (Available Now) */}
        <div
          role="button"
          tabIndex={0}
          aria-pressed={selectedMethod === 'Manual Tracking'}
          onClick={() => onSelectMethod('Manual Tracking')}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              onSelectMethod('Manual Tracking');
            }
          }}
          className="card-highlight"
          style={{
            padding: '20px',
            display: 'flex',
            flexDirection: 'column',
            justifyContent: 'space-between',
            gap: '16px',
            cursor: 'pointer',
          }}
        >
          <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
              <span className="badge badge-accent">
                <Icon name="check_circle" size={14} />
                <span>Available Now</span>
              </span>
              <span
                style={{
                  width: '24px',
                  height: '24px',
                  borderRadius: 'var(--radius-full)',
                  backgroundColor: 'var(--color-primary)',
                  color: 'var(--color-on-primary)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                }}
              >
                <Icon name="check" size={15} />
              </span>
            </div>

            <div
              style={{
                width: '100%',
                aspectRatio: '4 / 3',
                borderRadius: 'var(--radius-md)',
                overflow: 'hidden',
                backgroundColor: 'var(--color-surface-subtle)',
                border: '1px solid var(--color-outline-variant)',
              }}
            >
              <img
                src="/assets/manual-tracking.png"
                alt="Manual electricity tracking illustration"
                style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
              />
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
              <h2 className="text-headline-sm">Manual Tracking</h2>
              <p className="text-body-md text-muted">
                Enter your electricity rate in RM/kWh and log appliance usage manually or with Watt AI.
              </p>
            </div>
          </div>

          <div
            style={{
              paddingTop: '12px',
              borderTop: '1px solid var(--color-outline-variant)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
            }}
          >
            <span className="text-label-md text-primary">Selected method</span>
            <Icon name="bolt" size={18} className="text-primary" />
          </div>
        </div>

        {/* Card 2: AI Meter Scanning (Coming Soon) */}
        <div
          aria-disabled="true"
          className="card"
          style={{
            padding: '20px',
            borderStyle: 'dashed',
            cursor: 'not-allowed',
            display: 'flex',
            flexDirection: 'column',
            justifyContent: 'space-between',
            gap: '16px',
            userSelect: 'none',
          }}
        >
          <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
              <span className="badge badge-subtle">
                <Icon name="schedule" size={14} />
                <span>Coming Soon</span>
              </span>
              <Icon name="lock" size={18} className="text-muted" />
            </div>

            <div
              style={{
                width: '100%',
                aspectRatio: '4 / 3',
                borderRadius: 'var(--radius-md)',
                overflow: 'hidden',
                backgroundColor: 'var(--color-surface-subtle)',
                border: '1px solid var(--color-outline-variant)',
              }}
            >
              <img
                src="/assets/ai-meter-scanning.svg"
                alt="AI electricity meter photo scanning illustration"
                style={{
                  width: '100%',
                  height: '100%',
                  objectFit: 'cover',
                  filter: 'grayscale(1)',
                  opacity: 0.75,
                  display: 'block',
                }}
              />
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
              <h2 className="text-headline-sm">AI Meter Scanning</h2>
              <p className="text-body-md text-subtle">
                Snap a photo of your household electricity meter to extract kWh readings automatically.
              </p>
            </div>
          </div>

          <div
            style={{
              paddingTop: '12px',
              borderTop: '1px solid var(--color-outline-variant)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
            }}
          >
            <span className="text-body-sm text-subtle">In development</span>
            <Icon name="photo_camera" size={18} className="text-muted" />
          </div>
        </div>

        {/* Card 3: Smart Meter Connection (Coming Soon) */}
        <div
          aria-disabled="true"
          className="card"
          style={{
            padding: '20px',
            borderStyle: 'dashed',
            cursor: 'not-allowed',
            display: 'flex',
            flexDirection: 'column',
            justifyContent: 'space-between',
            gap: '16px',
            userSelect: 'none',
          }}
        >
          <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
              <span className="badge badge-subtle">
                <Icon name="schedule" size={14} />
                <span>Coming Soon</span>
              </span>
              <Icon name="lock" size={18} className="text-muted" />
            </div>

            <div
              style={{
                width: '100%',
                aspectRatio: '4 / 3',
                borderRadius: 'var(--radius-md)',
                overflow: 'hidden',
                backgroundColor: 'var(--color-surface-subtle)',
                border: '1px solid var(--color-outline-variant)',
              }}
            >
              <img
                src="/assets/smart-meter-connection.svg"
                alt="Smart IoT electricity meter connection illustration"
                style={{
                  width: '100%',
                  height: '100%',
                  objectFit: 'cover',
                  filter: 'grayscale(1)',
                  opacity: 0.75,
                  display: 'block',
                }}
              />
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
              <h2 className="text-headline-sm">Smart Meter Connection</h2>
              <p className="text-body-md text-subtle">
                Connect a compatible IoT electricity monitor for real-time wattage and circuit alerts.
              </p>
            </div>
          </div>

          <div
            style={{
              paddingTop: '12px',
              borderTop: '1px solid var(--color-outline-variant)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
            }}
          >
            <span className="text-body-sm text-subtle">Hardware partner beta</span>
            <Icon name="sensors" size={18} className="text-muted" />
          </div>
        </div>
      </div>

      <div
        style={{
          display: 'flex',
          justifyContent: 'flex-end',
          paddingTop: '16px',
          borderTop: '1px solid var(--color-outline)',
        }}
      >
        <button type="button" onClick={onContinue} className="btn btn-primary btn-lg">
          <span>Continue to Energy Setup</span>
          <Icon name="arrow_forward" size={18} />
        </button>
      </div>
    </section>
  );
}
