import React, { useState, useMemo } from 'react';
import { Icon } from '../components/common/Icon';
import { ApplianceCard } from '../components/devices/ApplianceCard';
import { APPLIANCE_CATEGORIES } from '../data/mockData';

/**
 * My Devices page: search, category filter, group by (All / Room / Category),
 * high-consumption indicators, and empty states.
 */
export function MyDevices({ appliances, onOpenAddModal, onInspectDevice, onImportPhotos, onReviewSchedule }) {
  const [searchQuery, setSearchQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('All');
  const [groupBy, setGroupBy] = useState('none');

  const filteredAppliances = useMemo(() => {
    const query = searchQuery.trim().toLowerCase();
    return appliances.filter((device) => {
      const matchesCategory = categoryFilter === 'All' || device.category === categoryFilter;
      const matchesQuery =
        !query ||
        device.name.toLowerCase().includes(query) ||
        device.room.toLowerCase().includes(query) ||
        device.category.toLowerCase().includes(query);
      return matchesCategory && matchesQuery;
    });
  }, [appliances, searchQuery, categoryFilter]);

  const groupedEntries = useMemo(() => {
    if (groupBy === 'none') return null;
    const key = groupBy === 'room' ? 'room' : 'category';
    const groups = {};
    filteredAppliances.forEach((device) => {
      const label = device[key] || 'Other';
      if (!groups[label]) groups[label] = [];
      groups[label].push(device);
    });
    return Object.entries(groups);
  }, [filteredAppliances, groupBy]);

  const resetFilters = () => {
    setSearchQuery('');
    setCategoryFilter('All');
  };

  return (
    <section style={{ display: 'flex', flexDirection: 'column', gap: '24px' }}>
      {/* Header Row */}
      <div
        style={{
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: '16px',
        }}
      >
        <div>
          <h2 className="text-headline-md">My Registered Appliances</h2>
          <p className="text-body-sm text-muted">
            Manage wattage, daily hours, and inspect high-consumption devices.
          </p>
        </div>
        <button type="button" onClick={onOpenAddModal} className="btn btn-primary">
          <Icon name="add" size={18} />
          <span>Add Appliance</span>
        </button>
      </div>

      <div style={{display:'flex', gap:12, flexWrap:'wrap'}}>
        <button type="button" className="btn btn-secondary" onClick={onImportPhotos}><Icon name="photo_camera" size={18} />Import from photos</button>
        <button type="button" className="btn btn-secondary" onClick={onReviewSchedule}><Icon name="schedule" size={18} />Weekly usage schedule</button>
      </div>
      {/* Filter & Group Bar */}
      <div
        className="card"
        style={{
          padding: '16px',
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: '16px',
        }}
      >
        <div
          style={{
            display: 'flex',
            flexWrap: 'wrap',
            alignItems: 'center',
            gap: '12px',
            flex: '1 1 360px',
          }}
        >
          <div className="input-wrap" style={{ flex: '1 1 220px', maxWidth: '380px' }}>
            <span
              style={{
                position: 'absolute',
                left: '12px',
                color: 'var(--color-on-surface-muted)',
                display: 'flex',
                pointerEvents: 'none',
              }}
            >
              <Icon name="search" size={18} />
            </span>
            <input
              type="search"
              placeholder="Search devices or rooms..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="input"
              style={{ paddingLeft: '38px' }}
              aria-label="Search appliances"
            />
          </div>

          <select
            value={categoryFilter}
            onChange={(e) => setCategoryFilter(e.target.value)}
            className="select"
            style={{ width: 'auto', minWidth: '185px' }}
            aria-label="Filter by category"
          >
            <option value="All">All Categories</option>
            {APPLIANCE_CATEGORIES.map((cat) => (
              <option key={cat} value={cat}>
                {cat}
              </option>
            ))}
          </select>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
          <span className="text-body-sm text-muted">Group by:</span>
          <div className="segmented" role="group" aria-label="Group devices by">
            {[
              { id: 'none', label: 'All' },
              { id: 'room', label: 'Room' },
              { id: 'category', label: 'Category' },
            ].map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => setGroupBy(item.id)}
                className={`segmented-btn ${groupBy === item.id ? 'active' : ''}`}
              >
                {item.label}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* Empty States */}
      {appliances.length === 0 ? (
        <div
          className="card"
          style={{
            padding: '56px 24px',
            borderStyle: 'dashed',
            textAlign: 'center',
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            gap: '12px',
          }}
        >
          <span
            style={{
              width: '48px',
              height: '48px',
              borderRadius: 'var(--radius-full)',
              backgroundColor: 'var(--color-surface-subtle)',
              color: 'var(--color-on-surface-muted)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Icon name="devices" size={24} />
          </span>
          <h3 className="text-headline-sm">No appliances registered yet</h3>
          <p className="text-body-md text-muted" style={{ maxWidth: '420px' }}>
            Add your first household appliance to start estimating monthly kWh consumption and
            electricity bills.
          </p>
          <button type="button" onClick={onOpenAddModal} className="btn btn-primary">
            <Icon name="add" size={18} />
            <span>Add First Appliance</span>
          </button>
        </div>
      ) : filteredAppliances.length === 0 ? (
        <div
          className="card"
          style={{
            padding: '56px 24px',
            borderStyle: 'dashed',
            textAlign: 'center',
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            gap: '12px',
          }}
        >
          <span
            style={{
              width: '48px',
              height: '48px',
              borderRadius: 'var(--radius-full)',
              backgroundColor: 'var(--color-surface-subtle)',
              color: 'var(--color-on-surface-muted)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Icon name="search" size={24} />
          </span>
          <h3 className="text-headline-sm">No matching appliances found</h3>
          <p className="text-body-md text-muted" style={{ maxWidth: '420px' }}>
            Try clearing your search or category filter, or add a new household appliance to track
            its estimated cost.
          </p>
          <button type="button" onClick={resetFilters} className="btn btn-primary">
            Reset Filters
          </button>
        </div>
      ) : groupBy === 'none' ? (
        <div className="grid-devices">
          {filteredAppliances.map((device) => (
            <ApplianceCard key={device.id} appliance={device} onInspect={onInspectDevice} />
          ))}
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '24px' }}>
          {groupedEntries.map(([groupName, groupItems]) => (
            <div key={groupName} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
              <h3 className="text-title-md">
                {groupName} ({groupItems.length})
              </h3>
              <div className="grid-devices">
                {groupItems.map((device) => (
                  <ApplianceCard key={device.id} appliance={device} onInspect={onInspectDevice} />
                ))}
              </div>
            </div>
          ))}
        </div>
      )}
    </section>
  );
}
