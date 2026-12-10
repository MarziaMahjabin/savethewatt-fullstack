package savethewatt.service;

/** Compares a Java-calculated bill estimate with the household budget. */
public class BudgetWarning {
    /** Classifies a projected bill as within budget, near its limit or over budget. */
    public String status(double cost, double budget) {
        if (cost > budget) return "OVER_BUDGET";
        if (cost >= budget * 0.8) return "NEAR_LIMIT";
        return "WITHIN_BUDGET";
    }
    /** Returns the difference between the household budget and estimated bill. */
    public double remaining(double cost, double budget) { return budget - cost; }
}
