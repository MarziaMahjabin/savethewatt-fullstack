import React, { useState } from 'react';
import { Icon } from '../common/Icon';
import { BILLING_PERIOD_OPTIONS, ILLUSTRATIVE_RATE_PRESETS } from '../../data/mockData';

/**
 * Onboarding Step 2: Household Energy Setup.
 * Captures electricity rate (RM/kWh), monthly budget, optional previous bill,
 * and billing period with validation and plain-language electricity explanations.
 */
export function EnergySetup({ settings, onChangeSettings, onBack, onContinue }) {
  const [errors, setErrors] = useState({});

  const validateAndProceed = () => {
    const nextErrors = {};
    const rate = parseFloat(settings.ratePerKwh);
    const budget = parseFloat(settings.monthlyBudget);
    const prevBill =
      settings.previousMonthBill === '' || settings.previousMonthBill === null
        ? null
        : parseFloat(settings.previousMonthBill);

    if (Number.isNaN(rate) || rate <= 0) {
      nextErrors.ratePerKwh = 'Please enter a valid electricity rate greater than RM 0.00.';
    }
    if (Number.isNaN(budget) || budget < 10) {
      nextErrors.monthlyBudget = 'Please enter a monthly budget of at least RM 10.';
    }
    if (prevBill !== null && (Number.isNaN(prevBill) || prevBill < 0)) {
      nextErrors.previousMonthBill = 'Previous bill must be RM 0.00 or higher.';
    }

    setErrors(nextErrors);
    if (Object.keys(nextErrors).length === 0) {
      onContinue();
    }
  };

  return (
    <section style={{ display: 'flex', flexDirection: 'column', gap: '32px' }}>
      <div style={{ maxWidth: '672px', display: 'flex', flexDirection: 'column', gap: '8px' }}>
        <h1 className="text-display-lg">Set your electricity rate &amp; monthly budget</h1>
        <p className="text-body-lg text-muted">
          SaveTheWatt uses these numbers to estimate your monthly bill and alert you before you
          cross your budget.
        </p>
      </div>

      <div className="grid-12" style={{ alignItems: 'start' }}>
        {/* Main Form Card */}
        <div
          className="card col-span-7"
          style={{ padding: '24px', display: 'flex', flexDirection: 'column', gap: '24px' }}
        >
          {/* Electricity Rate */}
          <div className="form-field">
            <label
              htmlFor="onboarding-rate"
              style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}
            >
              <span className="text-label-md">Electricity Rate (RM / kWh) *</span>
              <span className="text-body-sm text-muted">Illustrative presets</span>
            </label>

            <div className="input-wrap">
              <span className="input-prefix">RM</span>
              <input
                id="onboarding-rate"
                type="number"
                step="any"
                min="0"
                value={settings.ratePerKwh}
                onChange={(e) => {
                  onChangeSettings({ ratePerKwh: e.target.value });
                  if (errors.ratePerKwh) setErrors((prev) => ({ ...prev, ratePerKwh: '' }));
                }}
                className={`input input-with-prefix input-with-suffix tabular-nums ${
                  errors.ratePerKwh ? 'input-error' : ''
                }`}
              />
              <span className="input-suffix">/ kWh</span>
            </div>

            <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: '8px', paddingTop: '4px' }}>
              <span className="text-body-sm text-muted">Quick examples:</span>
              {ILLUSTRATIVE_RATE_PRESETS.map((preset) => {
                const isSelected = Number(settings.ratePerKwh) === preset.value;
                return (
                  <button
                    key={preset.value}
                    type="button"
                    onClick={() => {
                      onChangeSettings({ ratePerKwh: preset.value });
                      setErrors((prev) => ({ ...prev, ratePerKwh: '' }));
                    }}
                    className={`badge tabular-nums ${isSelected ? 'badge-accent' : 'badge-subtle'}`}
                    style={{ padding: '5px 10px', border: isSelected ? 'none' : undefined }}
                  >
                    {preset.label}
                  </button>
                );
              })}
            </div>
            <p className="text-body-sm text-muted">
              Note: Quick examples are illustrative placeholders only, not verified official utility tariffs.
            </p>
            {errors.ratePerKwh && (
              <p className="text-body-sm text-error" role="alert">
                {errors.ratePerKwh}
              </p>
            )}
          </div>

          {/* Monthly Budget & Previous Bill */}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))', gap: '16px' }}>
            <div className="form-field">
              <label htmlFor="onboarding-budget" className="text-label-md">
                Monthly Budget (RM) *
              </label>
              <div className="input-wrap">
                <span className="input-prefix">RM</span>
                <input
                  id="onboarding-budget"
                  type="number"
                  step="5"
                  min="10"
                  value={settings.monthlyBudget}
                  onChange={(e) => {
                    onChangeSettings({ monthlyBudget: e.target.value });
                    if (errors.monthlyBudget) setErrors((prev) => ({ ...prev, monthlyBudget: '' }));
                  }}
                  className={`input input-with-prefix tabular-nums ${
                    errors.monthlyBudget ? 'input-error' : ''
                  }`}
                />
              </div>
              <span className="text-body-sm text-muted">We warn you at 80% of this target.</span>
              {errors.monthlyBudget && (
                <p className="text-body-sm text-error" role="alert">
                  {errors.monthlyBudget}
                </p>
              )}
            </div>

            <div className="form-field">
              <label htmlFor="onboarding-prev-bill" className="text-label-md">
                Previous Month&apos;s Bill (Optional)
              </label>
              <div className="input-wrap">
                <span className="input-prefix">RM</span>
                <input
                  id="onboarding-prev-bill"
                  type="number"
                  step="0.10"
                  min="0"
                  placeholder="e.g. 196.40"
                  value={settings.previousMonthBill ?? ''}
                  onChange={(e) => {
                    onChangeSettings({ previousMonthBill: e.target.value });
                    if (errors.previousMonthBill) {
                      setErrors((prev) => ({ ...prev, previousMonthBill: '' }));
                    }
                  }}
                  className={`input input-with-prefix tabular-nums ${
                    errors.previousMonthBill ? 'input-error' : ''
                  }`}
                />
              </div>
              <span className="text-body-sm text-muted">Helps benchmark your savings.</span>
              {errors.previousMonthBill && (
                <p className="text-body-sm text-error" role="alert">
                  {errors.previousMonthBill}
                </p>
              )}
            </div>
          </div>

          {/* Billing Period */}
          <div className="form-field">
            <label htmlFor="onboarding-billing-period" className="text-label-md">
              Billing Period
            </label>
            <select
              id="onboarding-billing-period"
              value={settings.billingPeriod}
              onChange={(e) => onChangeSettings({ billingPeriod: e.target.value })}
              className="select"
            >
              {BILLING_PERIOD_OPTIONS.map((period) => (
                <option key={period} value={period}>
                  {period}
                </option>
              ))}
            </select>
          </div>
        </div>

        {/* Helpful Terminology Sidebar */}
        <aside
          className="card col-span-5"
          style={{ padding: '24px', display: 'flex', flexDirection: 'column', gap: '16px' }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
            <span
              style={{
                width: '32px',
                height: '32px',
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--color-accent-container)',
                border: '1px solid var(--color-outline)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                color: 'var(--color-on-accent-container)',
              }}
            >
              <Icon name="help" size={18} />
            </span>
            <h2 className="text-title-md">Electricity terms, simplified</h2>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
            <div
              style={{
                padding: '14px',
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--color-surface-subtle)',
                border: '1px solid var(--color-outline-variant)',
              }}
            >
              <p className="text-label-md">What is a kWh (kilowatt-hour)?</p>
              <p className="text-body-sm text-muted" style={{ marginTop: '4px' }}>
                One kWh is the energy used by a 1,000-watt appliance running for 1 hour—like running
                a 1.5HP air conditioner for about 50 minutes.
              </p>
            </div>

            <div
              style={{
                padding: '14px',
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--color-surface-subtle)',
                border: '1px solid var(--color-outline-variant)',
              }}
            >
              <p className="text-label-md">Where do I find RM/kWh?</p>
              <p className="text-body-sm text-muted" style={{ marginTop: '4px' }}>
                Check the tariff block table on your monthly electricity bill, or use RM 0.43 as an
                illustrative starting estimate—you can update it anytime in Settings.
              </p>
            </div>

            <div
              style={{
                padding: '14px',
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--color-surface-subtle)',
                border: '1px solid var(--color-outline-variant)',
              }}
            >
              <p className="text-label-md">Why are numbers estimates?</p>
              <p className="text-body-sm text-muted" style={{ marginTop: '4px' }}>
                Manual tracking calculates your projected bill from appliance wattage and logged
                hours rather than live smart-meter telemetry.
              </p>
            </div>
          </div>
        </aside>
      </div>

      {/* Footer Actions */}
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          paddingTop: '16px',
          borderTop: '1px solid var(--color-outline)',
        }}
      >
        <button type="button" onClick={onBack} className="btn btn-secondary">
          <Icon name="arrow_back" size={18} />
          <span>Back</span>
        </button>
        <button type="button" onClick={validateAndProceed} className="btn btn-primary btn-lg">
          <span>Continue to Appliances</span>
          <Icon name="arrow_forward" size={18} />
        </button>
      </div>
    </section>
  );
}
