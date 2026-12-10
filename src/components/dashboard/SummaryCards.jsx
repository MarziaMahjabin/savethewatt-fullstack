import React from 'react';
import { Icon } from '../common/Icon';

/**
 * Top 4-card KPI Bento row on the Overview dashboard:
 * Predicted Monthly Bill, Estimated Consumption, Monthly Budget, Potential Savings.
 */
export function SummaryCards({ prediction, settings, applianceCount }) {
  const {
    predictedMonthlyBill,
    estimatedMonthlyKwh,
    dailyAverageKwh,
    budgetUsedPercent,
    budgetStatus,
    previousBillReductionPercent,
    remainingBudget,
    potentialSavingsRm,
    potentialSavingsKwh,
  } = prediction;

  const prevBill = settings.previousMonthBill;
  let comparisonText = 'Calculated from registered appliances';
  if (previousBillReductionPercent != null) {
    const diffPct = previousBillReductionPercent;
    if (diffPct > 0) {
      comparisonText = `Down ${diffPct}% vs last month (RM ${prevBill.toFixed(2)})`;
    } else if (diffPct < 0) {
      comparisonText = `Up ${Math.abs(diffPct)}% vs last month (RM ${prevBill.toFixed(2)})`;
    } else {
      comparisonText = `Matches last month (RM ${prevBill.toFixed(2)})`;
    }
  }

  const isNearOrOverBudget = budgetStatus === 'NEAR_LIMIT' || budgetStatus === 'OVER_BUDGET';
  const barWidth = Math.min(100, Math.max(0, budgetUsedPercent));

  return (
    <div className="grid-bento-4">
      {/* KPI 1: Predicted Monthly Bill */}
      <article
        className="card-primary"
        style={{
          padding: '20px',
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'space-between',
          gap: '16px',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
          <span className="text-label-md" style={{ opacity: 0.85 }}>
            Predicted Monthly Bill
          </span>
          <span className="badge badge-accent">Estimate</span>
        </div>
        <div>
          <p className="text-display-lg tabular-nums">RM {predictedMonthlyBill.toFixed(2)}</p>
          <p className="text-body-sm tabular-nums" style={{ opacity: 0.82, marginTop: '4px' }}>
            {comparisonText}
          </p>
        </div>
      </article>

      {/* KPI 2: Estimated Consumption */}
      <article
        className="card"
        style={{
          padding: '20px',
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'space-between',
          gap: '16px',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
          <span className="text-label-md text-muted">Est. Consumption</span>
          <Icon name="bolt" size={20} className="text-muted" />
        </div>
        <div>
          <p className="text-display-lg tabular-nums">{estimatedMonthlyKwh.toFixed(1)} kWh</p>
          <p className="text-body-sm text-muted tabular-nums" style={{ marginTop: '4px' }}>
            Est. {dailyAverageKwh.toFixed(1)} kWh/day average
          </p>
        </div>
      </article>

      {/* KPI 3: Monthly Budget Progress */}
      <article
        className="card"
        style={{
          padding: '20px',
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'space-between',
          gap: '12px',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
          <span className="text-label-md text-muted">Monthly Budget</span>
          <span
            className={`badge tabular-nums ${
              isNearOrOverBudget ? 'badge-warning' : 'badge-primary'
            }`}
          >
            {budgetUsedPercent}% used
          </span>
        </div>
        <div>
          <p className="text-headline-md tabular-nums" style={{ marginBottom: '8px' }}>
            RM {Math.round(predictedMonthlyBill)} / RM {Math.round(settings.monthlyBudget)}
          </p>
          <div className="meter-track">
            <div
              className="meter-fill"
              style={{
                width: `${barWidth}%`,
                backgroundColor: isNearOrOverBudget
                  ? 'var(--color-warning)'
                  : 'var(--color-primary)',
              }}
            />
          </div>
          <p className="text-body-sm text-muted tabular-nums" style={{ marginTop: '8px' }}>
            {remainingBudget >= 0
              ? `RM ${remainingBudget.toFixed(2)} remaining headroom`
              : `RM ${Math.abs(remainingBudget).toFixed(2)} over monthly target`}
          </p>
        </div>
      </article>

      {/* KPI 4: Potential Savings */}
      <article
        className="card"
        style={{
          padding: '20px',
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'space-between',
          gap: '16px',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
          <span className="text-label-md text-muted">Potential Savings</span>
          <span className="badge badge-subtle tabular-nums">
            {applianceCount} {applianceCount === 1 ? 'device' : 'devices'}
          </span>
        </div>
        <div>
          <p className="text-display-lg text-primary tabular-nums">
            RM {potentialSavingsRm.toFixed(2)}
          </p>
          <p className="text-body-sm text-muted tabular-nums" style={{ marginTop: '4px' }}>
            ~{potentialSavingsKwh.toFixed(1)} kWh/mo illustrative estimate
          </p>
        </div>
      </article>
    </div>
  );
}
