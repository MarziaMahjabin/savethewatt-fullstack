import React from 'react';
import { Icon } from '../common/Icon';
import { UsageConfirmation } from './UsageConfirmation';
import { PhotoPrompt, PhotoImportReview } from './PhotoImportReview';
import { ScheduleReview } from './ScheduleReview';

/**
 * Single message bubble inside the Watt AI chat thread.
 * Handles user bubbles, standard AI advice, loading, clarification, error,
 * offline fallback, and structured usage confirmation cards.
 */
export function ChatMessage({
  message,
  ratePerKwh,
  onConfirmUsage,
  onConfirmAction,
  appliances,
  onRetry,
  onOpenManualUsage,
}) {
  if (message.sender === 'user') {
    return (
      <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
        <div
          style={{
            backgroundColor: 'var(--color-primary)',
            color: 'var(--color-on-primary)',
            borderRadius: 'var(--radius-lg)',
            padding: '12px 16px',
            maxWidth: '560px', overflowWrap: 'anywhere', minWidth: 0,
          }}
        >
          <p className="text-body-md">{message.text}</p>
        </div>
      </div>
    );
  }

  return (
    <div style={{ display: 'flex', alignItems: 'flex-start', gap: '12px', maxWidth: '672px' }}>
      <span
        style={{
          width: '32px',
          height: '32px',
          borderRadius: 'var(--radius-md)',
          backgroundColor: 'var(--color-primary)',
          color: 'var(--color-accent)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          flexShrink: 0,
          marginTop: '2px',
        }}
      >
        <Icon name="auto_awesome" size={16} />
      </span>

      <div
        className="card"
        style={{
          padding: '16px',
          flex: 1, minWidth: 0,
          display: 'flex',
          flexDirection: 'column',
          gap: '12px',
        }}
      >
        {message.status === 'loading' && (
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }} className="text-muted">
            <Icon name="progress_activity" size={18} />
            <span className="text-body-sm">Analyzing your appliance wattage and tariff...</span>
          </div>
        )}

        {message.status === 'error' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            <div
              style={{
                padding: '12px',
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--color-error-container)',
                color: 'var(--color-on-error-container)',
              }}
            >
              <p className="text-body-sm">{message.text}</p>
            </div>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
              {message.retryText && (
                <button
                  type="button"
                  onClick={() => onRetry(message.retryText)}
                  className="btn btn-secondary btn-sm"
                >
                  Retry
                </button>
              )}
              <button type="button" onClick={onOpenManualUsage} className="btn btn-subtle">
                Log Usage Manually
              </button>
            </div>
          </div>
        )}

        {message.status === 'offline' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            <div
              style={{
                padding: '12px',
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--color-warning-container)',
                color: 'var(--color-on-warning-container)',
              }}
            >
              <p className="text-body-sm">{message.text}</p>
            </div>
            <div>
              <button type="button" onClick={onOpenManualUsage} className="btn btn-primary btn-sm">
                <Icon name="edit_note" size={16} />
                <span>Log Usage Manually</span>
              </button>
            </div>
          </div>
        )}

        {(message.status === 'advice' ||
          message.status === 'clarification' ||
          message.status === 'welcome') && (
          <>
            <p className="text-body-md">{message.text}</p>
            {message.subtext && <p className="text-body-sm text-muted">{message.subtext}</p>}
          </>
        )}

        {['photo_prompt', 'device_import', 'schedule_review'].includes(message.status) && <p className="text-body-md">{message.text}</p>}
        {message.status === 'photo_prompt' && <PhotoPrompt prompt={message.prompt} />}
        {message.status === 'device_import' && <PhotoImportReview message={message} onConfirm={onConfirmAction} />}
        {message.status === 'schedule_review' && <ScheduleReview message={message} appliances={appliances} onConfirm={onConfirmAction} />}
        {message.status === 'confirmation'  && (
          <>
            <p className="text-body-md">{message.text}</p>
            <UsageConfirmation
              messageId={message.id}
              items={message.parsedItems || []}
              ratePerKwh={ratePerKwh}
              confirmedSummary={message.confirmedSummary}
              onConfirm={onConfirmUsage}
            />
          </>
        )}
      </div>
    </div>
  );
}
