import React, { useEffect } from 'react';
import { Icon } from './Icon';

/**
 * Reusable accessible modal dialog wrapper.
 * Supports closing via Escape key or clicking outside the panel.
 */
export function Modal({ isOpen, onClose, title, subtitle, size = 'md', children }) {
  useEffect(() => {
    if (!isOpen) return undefined;
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  return (
    <div
      className="overlay-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="modal-title"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className={`modal-panel ${size === 'sm' ? 'modal-panel-sm' : ''}`}>
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            paddingBottom: '12px',
            borderBottom: '1px solid var(--color-outline)',
            gap: '12px',
          }}
        >
          <div>
            <h2 id="modal-title" className="text-headline-sm">
              {title}
            </h2>
            {subtitle && (
              <p className="text-body-sm text-muted" style={{ marginTop: '2px' }}>
                {subtitle}
              </p>
            )}
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close dialog"
            className="icon-btn icon-btn-ghost"
          >
            <Icon name="close" size={20} />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}

/**
 * Confirmation dialog shown before deleting an appliance.
 */
export function DeleteConfirmDialog({ isOpen, appliance, onCancel, onConfirm }) {
  return (
    <Modal isOpen={isOpen} onClose={onCancel} title="Delete appliance?" size="sm">
      <p className="text-body-md text-muted">
        {appliance
          ? `Remove "${appliance.name}"? This will recalculate your estimated monthly electricity bill.`
          : 'This will remove the device and recalculate your estimated monthly bill.'}
      </p>
      <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '12px', paddingTop: '8px' }}>
        <button type="button" onClick={onCancel} className="btn btn-secondary">
          Cancel
        </button>
        <button type="button" onClick={onConfirm} className="btn btn-danger">
          Delete Device
        </button>
      </div>
    </Modal>
  );
}
