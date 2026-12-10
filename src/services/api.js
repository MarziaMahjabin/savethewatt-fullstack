// Base URL comes from VITE_API_BASE_URL. When blank in dev, Vite proxies /api to http://localhost:8080.
const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '');

/**
 * Sends an HTTP request using fetch() to the Core Java HttpServer backend.
 * Throws a clear error if the Java server is offline or returns a non-OK status.
 */
async function requestJavaBackend(endpoint, options = {}) {
  const url = `${API_BASE_URL}${endpoint}`;
  const config = {
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    },
    ...options,
  };

  let response;
  try {
    response = await fetch(url, config);
  } catch (networkError) {
    const err = new Error(
      'Unable to reach the Java backend server. Start the Java HttpServer on port 8080.'
    );
    err.isOffline = true;
    throw err;
  }

  if (!response.ok) {
    const text = await response.text().catch(() => '');
    let message = text;
    try { message = JSON.parse(text).message || text; } catch {}
    throw new Error(message || `Backend request failed with status ${response.status}`);
  }

  return response.json();
}

/**
 * Routes every application calculation and mutation to the Core Java backend.
 */
export const api = {
  async importDevices(devices) {
    return requestJavaBackend('/api/ui/import/confirm', { method: 'POST', body: JSON.stringify({ devices }) });
  },
  async updateSchedule(payload) {
    return requestJavaBackend('/api/ui/schedules/update', { method: 'POST', body: JSON.stringify(payload) });
  },

  async completeOnboarding(settings) {
    return requestJavaBackend('/api/ui/onboarding/complete', { method: 'POST', body: JSON.stringify(settings) });
  },
  async getWeather() {
    return requestJavaBackend('/api/ui/weather');
  },
  // GET /api/dashboard
  async getDashboard() {
    return requestJavaBackend('/api/ui/dashboard', { method: 'GET' });
  },

  // GET /api/appliances
  async getAppliances() {
    return requestJavaBackend('/api/ui/appliances', { method: 'GET' });
  },

  // POST /api/appliances/add
  async addAppliance(appliance) {
    return requestJavaBackend('/api/ui/appliances/add', {
      method: 'POST',
      body: JSON.stringify(appliance),
    });
  },

  // POST /api/appliances/update
  async updateAppliance(appliance) {
    return requestJavaBackend('/api/ui/appliances/update', {
      method: 'POST',
      body: JSON.stringify(appliance),
    });
  },

  // POST /api/appliances/delete
  async deleteAppliance(id) {
    return requestJavaBackend('/api/ui/appliances/delete', {
      method: 'POST',
      body: JSON.stringify({ id }),
    });
  },

  // GET /api/prediction
  async getPrediction() {
    return requestJavaBackend('/api/ui/prediction', { method: 'GET' });
  },

  // GET /api/settings
  async getSettings() {
    return requestJavaBackend('/api/ui/settings', { method: 'GET' });
  },

  // POST /api/settings
  async saveSettings(settings) {
    return requestJavaBackend('/api/ui/settings', {
      method: 'POST',
      body: JSON.stringify(settings),
    });
  },

  // POST /api/usage
  async logUsage(entries) {
    return requestJavaBackend('/api/ui/usage', {
      method: 'POST',
      body: JSON.stringify({ entries }),
    });
  },

  // POST /api/simulate
  async simulateSavings(adjustments) {
    return requestJavaBackend('/api/ui/simulate', {
      method: 'POST',
      body: JSON.stringify({ adjustments }),
    });
  },

  // POST /api/advice
  async askAdvice(payload) {
    return requestJavaBackend('/api/ui/advice', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  // POST /api/reports
  async generateReport(payload = {}) {
    return requestJavaBackend('/api/ui/reports', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },
};
