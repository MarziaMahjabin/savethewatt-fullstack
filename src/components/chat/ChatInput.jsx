import React, { useState } from 'react';
import { Icon } from '../common/Icon';

/**
 * Chat message composer for Watt AI.
 */
export function ChatInput({ onSend, disabled }) {
  const [text, setText] = useState('');

  const handleSubmit = (e) => {
    e.preventDefault();
    const trimmed = text.trim();
    if (!trimmed || disabled) return;
    onSend(trimmed);
    setText('');
  };

  return (
    <form
      onSubmit={handleSubmit}
      style={{
        padding: '16px',
        borderTop: '1px solid var(--color-outline)',
        backgroundColor: 'var(--color-surface-card)',
        display: 'flex',
        alignItems: 'center',
        gap: '12px',
      }}
    >
      <textarea
        rows="2"
        maxLength="60000"
        value={text}
        onChange={(e) => setText(e.target.value)}
        placeholder="Ask Watt AI, update your weekly routine, or paste device JSON…"
        aria-label="Message Watt AI"
        className="input"
        style={{ backgroundColor: 'var(--color-surface)' }}
      />
      <button type="submit" disabled={disabled || !text.trim()} className="btn btn-primary">
        <span>Send</span>
        <Icon name="send" size={18} />
      </button>
    </form>
  );
}
