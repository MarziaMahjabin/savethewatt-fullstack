import React from 'react';
import { BrandLogo, Icon } from '../common/Icon';

/**
 * Top bar showing current tab title, billing rate summary,
 * Demo/Java mode badge, Add Device CTA, notifications, and settings.
 */
export function Header({
  title,
  settings,
  isDemoMode,
  unreadCount,
  onOpenAddModal,
  onOpenNotifications,
  onOpenSettings,
}) {
  const shortPeriod = settings.billingPeriod.replace(' of every month', '').replace(' of next month', '');

  return (
    <header className="topbar">
      <div className="topbar-inner">
        <div style={{ display: 'flex', alignItems: 'center', gap: '12px', minWidth: 0 }}>
          {/* Mobile Brand Icon */}
          <div
            className="mobile-only"
            style={{
              width: '32px',
              height: '32px',
              borderRadius: 'var(--radius-md)',
              backgroundColor: 'var(--color-primary)',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <BrandLogo size={18} />
          </div>

          <div style={{ minWidth: 0 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
              <h1 className="text-headline-sm">{title}</h1>
              <span
                className={`badge ${isDemoMode ? 'badge-subtle' : 'badge-primary'}`}
                title={
                  isDemoMode
                    ? 'Previewing with temporary in-memory demo responses'
                    : 'Connected to Core Java HttpServer API'
                }
              >
                {isDemoMode ? 'Demo Mode' : 'Java API'}
              </span>
            </div>
            <p className="text-body-sm text-muted sm-block">
              Billing cycle: {shortPeriod} · Rate: RM {Number(settings.ratePerKwh).toLocaleString('en-MY', {minimumFractionDigits: 2, maximumFractionDigits: 20})}/kWh (Estimate)
            </p>
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: '10px', flexShrink: 0 }}>
          <button
            type="button"
            onClick={onOpenAddModal}
            className="btn btn-accent btn-sm sm-inline-flex"
            style={{ padding: '8px 14px' }}
          >
            <Icon name="add" size={18} />
            <span>Add Device</span>
          </button>

          <button
            type="button"
            onClick={onOpenNotifications}
            aria-label="Open notifications"
            className="icon-btn"
          >
            <Icon name="notifications" size={20} />
            {unreadCount > 0 && (
              <span
                className="tabular-nums"
                style={{
                  position: 'absolute',
                  top: '-4px',
                  right: '-4px',
                  minWidth: '16px',
                  height: '16px',
                  padding: '0 4px',
                  borderRadius: 'var(--radius-full)',
                  backgroundColor: 'var(--color-warning)',
                  color: 'var(--color-on-warning)',
                  fontSize: '11px',
                  fontWeight: 700,
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                }}
              >
                {unreadCount}
              </span>
            )}
          </button>

          <button
            type="button"
            onClick={onOpenSettings}
            aria-label="Open settings"
            className="icon-btn"
          >
            <Icon name="settings" size={20} />
          </button>
        </div>
      </div>
    </header>
  );
}
