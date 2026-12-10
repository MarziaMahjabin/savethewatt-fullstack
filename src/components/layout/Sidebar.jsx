import React from 'react';
import { BrandLogo, Icon } from '../common/Icon';

const NAV_ITEMS = [
  { id: 'overview', label: 'Overview', icon: 'dashboard' },
  { id: 'devices', label: 'My Devices', icon: 'devices' },
  { id: 'ai', label: 'Watt AI', icon: 'auto_awesome' },
  { id: 'insights', label: 'Insights', icon: 'insights' },
];

/**
 * Collapsible desktop sidebar with the four main SaveTheWatt navigation tabs,
 * manual estimate disclaimer, and link to revisit onboarding.
 */
export function Sidebar({
  activeTab,
  onSelectTab,
  collapsed,
  onToggleCollapse,
  onRevisitOnboarding,
}) {
  return (
    <aside className={`desktop-sidebar ${collapsed ? 'collapsed' : ''}`}>
      <div className="sidebar-top">
        {/* Brand Header */}
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: collapsed ? 'center' : 'space-between',
            gap: '8px',
          }}
        >
          <button
            type="button"
            onClick={() => onSelectTab('overview')}
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: '12px',
              background: 'none',
              border: 'none',
              padding: 0,
              textAlign: 'left',
              minWidth: 0,
            }}
          >
            <div
              style={{
                width: '36px',
                height: '36px',
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--color-primary)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                flexShrink: 0,
              }}
            >
              <BrandLogo size={22} />
            </div>
            {!collapsed && (
              <div style={{ minWidth: 0 }}>
                <p className="text-title-md" style={{ color: 'var(--color-on-surface)' }}>
                  SaveTheWatt
                </p>
                <p className="text-body-sm text-muted">Every Watt Matters.</p>
              </div>
            )}
          </button>

          {!collapsed && (
            <button
              type="button"
              onClick={onToggleCollapse}
              aria-label="Collapse sidebar"
              className="icon-btn icon-btn-ghost"
            >
              <Icon name="dock_to_right" size={18} />
            </button>
          )}
        </div>

        {collapsed && (
          <button
            type="button"
            onClick={onToggleCollapse}
            aria-label="Expand sidebar"
            className="icon-btn icon-btn-ghost"
            style={{ alignSelf: 'center' }}
          >
            <Icon name="dock_to_right" size={18} />
          </button>
        )}

        {/* Primary Navigation Links */}
        <nav aria-label="Primary dashboard navigation" className="sidebar-nav">
          {NAV_ITEMS.map((item) => {
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => onSelectTab(item.id)}
                className={`nav-item ${isActive ? 'active' : ''}`}
                aria-current={isActive ? 'page' : undefined}
                title={collapsed ? item.label : undefined}
              >
                <Icon name={item.icon} size={20} />
                {!collapsed && <span>{item.label}</span>}
              </button>
            );
          })}
        </nav>
      </div>

      {/* Sidebar Footer */}
      {!collapsed && (
        <div className="sidebar-footer">
          <div
            style={{
              padding: '12px',
              borderRadius: 'var(--radius-md)',
              backgroundColor: 'var(--color-surface-subtle)',
              border: '1px solid var(--color-outline-variant)',
              display: 'flex',
              flexDirection: 'column',
              gap: '4px',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
              <Icon name="info" size={16} className="text-primary" />
              <span className="text-label-sm">Manual Estimate Mode</span>
            </div>
            <p className="text-body-sm text-muted">
              Estimates use saved weekly schedules and usage updates.
            </p>
          </div>

          <button
            type="button"
            onClick={onRevisitOnboarding}
            className="btn btn-secondary"
            style={{
              justifyContent: 'flex-start',
              borderColor: 'transparent',
              padding: '8px 12px',
              color: 'var(--color-on-surface-muted)',
              fontSize: '12px',
            }}
          >
            <Icon name="restart_alt" size={16} />
            <span>Revisit Onboarding</span>
          </button>
        </div>
      )}
    </aside>
  );
}
