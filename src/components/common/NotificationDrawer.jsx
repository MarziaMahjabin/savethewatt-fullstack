import React, { useEffect } from 'react';
import { Icon } from './Icon';

/**
 * Slide-over drawer showing budget alerts, high-draw appliance warnings,
 * and energy-saving reminders derived from current dashboard state.
 */
export function NotificationDrawer({
  isOpen,
  onClose,
  notifications,
  unreadCount,
  onMarkAllRead,
}) {
  useEffect(() => {
    if (!isOpen) return undefined;
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  const getCardStyle = (type) => {
    if (type === 'warning') {
      return {
        backgroundColor: 'var(--color-warning-container)',
        border: '1px solid rgba(244, 173, 73, 0.45)',
        color: 'var(--color-on-warning-container)',
      };
    }
    if (type === 'accent') {
      return {
        backgroundColor: 'var(--color-accent-container)',
        border: '1px solid rgba(16, 46, 42, 0.25)',
        color: 'var(--color-on-surface)',
      };
    }
    return {
      backgroundColor: 'var(--color-surface-subtle)',
      border: '1px solid var(--color-outline)',
      color: 'var(--color-on-surface)',
    };
  };

  return (
    <div
      className="drawer-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label="Notifications"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="drawer-panel">
        <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              paddingBottom: '16px',
              borderBottom: '1px solid var(--color-outline)',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
              <h2 className="text-headline-sm">Notifications</h2>
              {unreadCount > 0 && (
                <span className="badge badge-warning tabular-nums">{unreadCount} new</span>
              )}
            </div>
            <button
              type="button"
              onClick={onClose}
              aria-label="Close notifications"
              className="icon-btn icon-btn-ghost"
            >
              <Icon name="close" size={20} />
            </button>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
            {notifications.map((item) => (
              <div
                key={item.id}
                style={{
                  ...getCardStyle(item.type),
                  padding: '14px',
                  borderRadius: 'var(--radius-md)',
                  display: 'flex',
                  gap: '12px',
                  alignItems: 'flex-start',
                }}
              >
                <Icon name={item.icon} size={20} />
                <div>
                  <p className="font-headline text-label-md">{item.title}</p>
                  <p
                    className="text-body-sm"
                    style={{
                      marginTop: '2px',
                      opacity: item.type === 'warning' ? 0.95 : 0.8,
                    }}
                  >
                    {item.message}
                  </p>
                  {item.onAction && <button type="button" className="btn btn-primary btn-sm" onClick={item.onAction}>{item.actionLabel}</button>}
                </div>
              </div>
            ))}
          </div>
        </div>

        <button
          type="button"
          onClick={onMarkAllRead}
          className="btn btn-primary"
          style={{ width: '100%', marginTop: '24px' }}
        >
          Mark All as Read
        </button>
      </div>
    </div>
  );
}
