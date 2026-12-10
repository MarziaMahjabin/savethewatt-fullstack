import React from 'react';

// SaveTheWatt minimalist brand logo (leaf/shield + lightning bolt)
export function BrandLogo({ size = 22 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <path
        d="M12 2.5C7.5 2.5 4 6.2 4 10.8C4 16.4 9.5 20.6 12 21.5C14.5 20.6 20 16.4 20 10.8C20 6.2 16.5 2.5 12 2.5Z"
        stroke="#C8F36B"
        strokeWidth="1.8"
        strokeLinejoin="round"
      />
      <path d="M13.2 6.8L8.8 12.6H12.2L10.8 17.2L15.2 11.4H11.8L13.2 6.8Z" fill="#C8F36B" />
    </svg>
  );
}

// Helper to map an appliance category name to an icon key
export function getCategoryIconName(category) {
  const map = {
    'Air Conditioner': 'ac_unit',
    'Washing Machine': 'local_laundry_service',
    'Cooking Appliance': 'cooking',
    Refrigerator: 'kitchen',
    'Water Heater': 'water_heater',
    Fan: 'mode_fan',
    Lights: 'lightbulb',
  };
  return map[category] || 'electrical_services';
}

// Lightweight inline SVG icon component so icons render reliably offline
export function Icon({ name, size = 20, className = '' }) {
  const props = {
    width: size,
    height: size,
    viewBox: '0 0 24 24',
    fill: 'none',
    stroke: 'currentColor',
    strokeWidth: '1.9',
    strokeLinecap: 'round',
    strokeLinejoin: 'round',
    'aria-hidden': 'true',
    className,
    style: { flexShrink: 0, display: 'inline-block', verticalAlign: 'middle' },
  };

  switch (name) {
    case 'dashboard':
      return (
        <svg {...props}>
          <rect x="3" y="3" width="8" height="8" rx="1.5" />
          <rect x="13" y="3" width="8" height="5" rx="1.5" />
          <rect x="13" y="10" width="8" height="11" rx="1.5" />
          <rect x="3" y="13" width="8" height="8" rx="1.5" />
        </svg>
      );
    case 'devices':
      return (
        <svg {...props}>
          <rect x="3" y="4" width="14" height="11" rx="2" />
          <path d="M7 19h6M10 15v4" />
          <rect x="17" y="9" width="4" height="10" rx="1" />
        </svg>
      );
    case 'auto_awesome':
      return (
        <svg {...props}>
          <path d="M12 3l1.9 4.6L18.5 9.5l-4.6 1.9L12 16l-1.9-4.6L5.5 9.5l4.6-1.9L12 3z" />
          <path d="M19 16l.9 2.1L22 19l-2.1.9L19 22l-.9-2.1L16 19l2.1-.9L19 16z" />
        </svg>
      );
    case 'insights':
      return (
        <svg {...props}>
          <path d="M3 17l6-6 4 4 8-8" />
          <path d="M16 7h5v5" />
        </svg>
      );
    case 'bolt':
      return (
        <svg {...props}>
          <path d="M13 2L4 14h7l-1 8 9-12h-7l1-8z" />
        </svg>
      );
    case 'eco':
      return (
        <svg {...props}>
          <path d="M11 20A7 7 0 0 1 9.8 6.1C15.5 5 17 4.4 19 2c1 2 2 4.2 2 8 0 5.5-4.7 10-10 10z" />
          <path d="M2 21c0-3 1.8-5.5 5-6" />
        </svg>
      );
    case 'ac_unit':
      return (
        <svg {...props}>
          <path d="M12 2v20M4.9 6l14.2 12M19.1 6L4.9 18" />
          <path d="M9.5 4.5L12 7l2.5-2.5M9.5 19.5L12 17l2.5 2.5" />
        </svg>
      );
    case 'local_laundry_service':
      return (
        <svg {...props}>
          <rect x="4" y="2" width="16" height="20" rx="2" />
          <path d="M4 7h16" />
          <circle cx="12" cy="14" r="4.5" />
          <circle cx="8" cy="4.5" r="0.7" fill="currentColor" />
        </svg>
      );
    case 'cooking':
      return (
        <svg {...props}>
          <path d="M4 11h16v5a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4v-5z" />
          <path d="M7 11V9a5 5 0 0 1 10 0v2M12 4v2M2 12h2M20 12h2" />
        </svg>
      );
    case 'kitchen':
      return (
        <svg {...props}>
          <rect x="5" y="2" width="14" height="20" rx="2" />
          <path d="M5 10h14M8 6v2M8 13v3" />
        </svg>
      );
    case 'water_heater':
      return (
        <svg {...props}>
          <rect x="6" y="3" width="12" height="16" rx="3" />
          <path d="M12 8c-1.5 1.8-2 2.8-2 3.8a2 2 0 0 0 4 0c0-1-.5-2-2-3.8z" />
          <path d="M9 19v3M15 19v3" />
        </svg>
      );
    case 'mode_fan':
      return (
        <svg {...props}>
          <circle cx="12" cy="12" r="2" />
          <path d="M12 10c0-4 3-6 5-5s1 4-3 5M14 12c4 0 6 3 5 5s-4 1-5-3M12 14c0 4-3 6-5 5s-1-4 3-5M10 12c-4 0-6-3-5-5s4-1 5 3" />
        </svg>
      );
    case 'lightbulb':
      return (
        <svg {...props}>
          <path d="M9 18h6M10 21h4M15 14c1.2-1 2-2.5 2-4.2a5 5 0 0 0-10 0c0 1.7.8 3.2 2 4.2.5.4.8 1 .9 1.6h4.2c.1-.6.4-1.2.9-1.6z" />
        </svg>
      );
    case 'electrical_services':
      return (
        <svg {...props}>
          <path d="M9 3v4M15 3v4M7 7h10v4a5 5 0 0 1-10 0V7zM12 16v5" />
        </svg>
      );
    case 'add':
      return (
        <svg {...props}>
          <path d="M12 5v14M5 12h14" />
        </svg>
      );
    case 'delete':
      return (
        <svg {...props}>
          <path d="M3 6h18M8 6V4h8v2M6 6l1 14h10l1-14" />
        </svg>
      );
    case 'edit':
    case 'edit_note':
      return (
        <svg {...props}>
          <path d="M12 20h9M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z" />
        </svg>
      );
    case 'notifications':
      return (
        <svg {...props}>
          <path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.7 21a2 2 0 0 1-3.4 0" />
        </svg>
      );
    case 'settings':
      return (
        <svg {...props}>
          <circle cx="12" cy="12" r="3" />
          <path d="M19.4 15a1.6 1.6 0 0 0 .3 1.8l.1.1a2 2 0 0 1-2.8 2.8l-.1-.1a1.6 1.6 0 0 0-1.8-.3 1.6 1.6 0 0 0-1 1.5V21a2 2 0 0 1-4 0v-.1a1.6 1.6 0 0 0-1-1.5 1.6 1.6 0 0 0-1.8.3l-.1.1a2 2 0 0 1-2.8-2.8l.1-.1a1.6 1.6 0 0 0 .3-1.8 1.6 1.6 0 0 0-1.5-1H3a2 2 0 0 1 0-4h.1a1.6 1.6 0 0 0 1.5-1 1.6 1.6 0 0 0-.3-1.8l-.1-.1a2 2 0 0 1 2.8-2.8l.1.1a1.6 1.6 0 0 0 1.8.3h.1a1.6 1.6 0 0 0 1-1.5V3a2 2 0 0 1 4 0v.1a1.6 1.6 0 0 0 1 1.5 1.6 1.6 0 0 0 1.8-.3l.1-.1a2 2 0 0 1 2.8 2.8l-.1.1a1.6 1.6 0 0 0-.3 1.8v.1a1.6 1.6 0 0 0 1.5 1H21a2 2 0 0 1 0 4h-.1a1.6 1.6 0 0 0-1.5 1z" />
        </svg>
      );
    case 'search':
      return (
        <svg {...props}>
          <circle cx="11" cy="11" r="7" />
          <path d="M21 21l-4.3-4.3" />
        </svg>
      );
    case 'check':
      return (
        <svg {...props}>
          <path d="M20 6L9 17l-5-5" />
        </svg>
      );
    case 'check_circle':
      return (
        <svg {...props}>
          <circle cx="12" cy="12" r="9" />
          <path d="M9 12l2 2 4-4" />
        </svg>
      );
    case 'schedule':
      return (
        <svg {...props}>
          <circle cx="12" cy="12" r="9" />
          <path d="M12 7v5l3 2" />
        </svg>
      );
    case 'lock':
      return (
        <svg {...props}>
          <rect x="5" y="11" width="14" height="10" rx="2" />
          <path d="M8 11V7a4 4 0 0 1 8 0v4" />
        </svg>
      );
    case 'photo_camera':
      return (
        <svg {...props}>
          <path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z" />
          <circle cx="12" cy="13" r="4" />
        </svg>
      );
    case 'sensors':
      return (
        <svg {...props}>
          <circle cx="12" cy="12" r="2" />
          <path d="M16.2 7.8a6 6 0 0 1 0 8.4M7.8 16.2a6 6 0 0 1 0-8.4M19.1 4.9a10 10 0 0 1 0 14.2M4.9 19.1a10 10 0 0 1 0-14.2" />
        </svg>
      );
    case 'arrow_forward':
      return (
        <svg {...props}>
          <path d="M5 12h14M13 6l6 6-6 6" />
        </svg>
      );
    case 'arrow_back':
      return (
        <svg {...props}>
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      );
    case 'help':
      return (
        <svg {...props}>
          <circle cx="12" cy="12" r="9" />
          <path d="M9.5 9a2.5 2.5 0 0 1 5 0c0 2-2.5 2-2.5 4M12 17h.01" />
        </svg>
      );
    case 'info':
      return (
        <svg {...props}>
          <circle cx="12" cy="12" r="9" />
          <path d="M12 16v-4M12 8h.01" />
        </svg>
      );
    case 'warning':
      return (
        <svg {...props}>
          <path d="M10.3 3.9L1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z" />
          <path d="M12 9v4M12 17h.01" />
        </svg>
      );
    case 'close':
      return (
        <svg {...props}>
          <path d="M18 6L6 18M6 6l12 12" />
        </svg>
      );
    case 'wb_sunny':
      return (
        <svg {...props}>
          <circle cx="12" cy="12" r="4" />
          <path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" />
        </svg>
      );
    case 'rainy':
      return (
        <svg {...props}>
          <path d="M17.5 15H7a4 4 0 1 1 .8-7.9A5.5 5.5 0 0 1 18.4 9 3.5 3.5 0 0 1 17.5 15z" />
          <path d="M8 19v2M12 19v2M16 19v2" />
        </svg>
      );
    case 'cloud':
      return (
        <svg {...props}>
          <path d="M17.5 18H7a4.5 4.5 0 1 1 .9-8.9A5.5 5.5 0 0 1 18.5 11a3.5 3.5 0 0 1-1 7z" />
        </svg>
      );
    case 'send':
      return (
        <svg {...props}>
          <path d="M22 2L11 13M22 2l-7 20-4-9-9-4 20-7z" />
        </svg>
      );
    case 'download':
      return (
        <svg {...props}>
          <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3" />
        </svg>
      );
    case 'restart_alt':
      return (
        <svg {...props}>
          <path d="M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5" />
        </svg>
      );
    case 'dock_to_right':
      return (
        <svg {...props}>
          <rect x="3" y="4" width="18" height="16" rx="2" />
          <path d="M9 4v16" />
        </svg>
      );
    case 'progress_activity':
      return (
        <svg {...props} className={`spin ${className}`}>
          <circle cx="12" cy="12" r="9" strokeOpacity="0.25" />
          <path d="M21 12a9 9 0 0 0-9-9" />
        </svg>
      );
    default:
      return (
        <svg {...props}>
          <circle cx="12" cy="12" r="8" />
        </svg>
      );
  }
}
