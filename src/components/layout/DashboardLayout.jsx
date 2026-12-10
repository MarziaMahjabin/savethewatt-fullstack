import React, { useState } from 'react';
import { Sidebar } from './Sidebar';
import { Header } from './Header';
import { Icon } from '../common/Icon';

const TAB_TITLES = {
  overview: 'Overview',
  devices: 'My Devices',
  ai: 'Watt AI',
  insights: 'Insights',
};

const MOBILE_TABS = [
  { id: 'overview', label: 'Overview', icon: 'dashboard' },
  { id: 'devices', label: 'Devices', icon: 'devices' },
  { id: 'ai', label: 'Watt AI', icon: 'auto_awesome' },
  { id: 'insights', label: 'Insights', icon: 'insights' },
];

/**
 * Shared dashboard frame wrapping the collapsible desktop sidebar,
 * sticky top header, active tab content, and responsive mobile bottom bar.
 */
export function DashboardLayout({
  activeTab,
  onSelectTab,
  settings,
  isDemoMode,
  unreadCount,
  onOpenAddModal,
  onOpenNotifications,
  onOpenSettings,
  onRevisitOnboarding,
  children,
}) {
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);

  return (
    <div className="app-shell">
      <Sidebar
        activeTab={activeTab}
        onSelectTab={onSelectTab}
        collapsed={sidebarCollapsed}
        onToggleCollapse={() => setSidebarCollapsed((prev) => !prev)}
        onRevisitOnboarding={onRevisitOnboarding}
      />

      <div className="workspace-col">
        <Header
          title={TAB_TITLES[activeTab] || 'Overview'}
          settings={settings}
          isDemoMode={isDemoMode}
          unreadCount={unreadCount}
          onOpenAddModal={onOpenAddModal}
          onOpenNotifications={onOpenNotifications}
          onOpenSettings={onOpenSettings}
        />

        <main className="main-content">{children}</main>
      </div>

      {/* Mobile Bottom Navigation */}
      <nav aria-label="Mobile navigation" className="mobile-bottom-nav">
        {MOBILE_TABS.map((tab) => {
          const isActive = activeTab === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => onSelectTab(tab.id)}
              className={`mobile-nav-btn ${isActive ? 'active' : ''}`}
              aria-current={isActive ? 'page' : undefined}
            >
              <Icon name={tab.icon} size={20} />
              <span>{tab.label}</span>
            </button>
          );
        })}
      </nav>
    </div>
  );
}
