package savethewatt.service;

import savethewatt.model.*;
import savethewatt.server.JsonHelper;

/** Builds calculation results. Meter-derived and appliance-derived figures are separate. */
public class ReportGenerator {
    private final BillCalculator bill = new BillCalculator();
    private final UsagePrediction prediction = new UsagePrediction();
    private final BudgetWarning budget = new BudgetWarning();
    public static final int ESTIMATE_DAYS = 30;

    /** Combines current settings, forecasts, usage history and schedule-derived chart data. */
    public JsonHelper dashboard(EnergyManager manager) {
        synchronized (manager) {
            Appliance[] appliances = manager.getAppliances();
            Room[] rooms = manager.getRooms();
            MeterReading[] readings = manager.getReadings();
            UserSettings s = manager.getSettings();
            double monthly=0; Appliance highest=null; double max=-1;
            for(Appliance a:appliances) {
                double energy=manager.forecastEnergy(a.getId(),ESTIMATE_DAYS); monthly+=energy;
                if(energy>max) { highest=a; max=energy; }
            }
            double daily=monthly/ESTIMATE_DAYS;
            double cost = bill.calculateCost(monthly, s.getElectricityRate());
            Double measured = prediction.predictFromMeter(readings, readings.length, ESTIMATE_DAYS);

            JsonHelper roomBreakdown = JsonHelper.array();
            for (Room r : rooms) {
                double roomMonthly=0;
                for(Appliance a:appliances) if(a.getRoomId().equals(r.getId())) roomMonthly+=manager.forecastEnergy(a.getId(),ESTIMATE_DAYS);
                double roomEnergy=roomMonthly/ESTIMATE_DAYS;
                roomBreakdown.add(JsonHelper.object().put("id", r.getId()).put("name", r.getName())
                        .put("dailyKwh", roomEnergy).put("monthlyKwh", roomEnergy * ESTIMATE_DAYS)
                        .put("monthlyCost", roomEnergy * ESTIMATE_DAYS * s.getElectricityRate()));
            }
            return JsonHelper.object().put("mode", "MANUAL").put("estimateDays", ESTIMATE_DAYS)
                    .put("dailyKwh", daily).put("monthlyKwh", monthly).put("monthlyCost", cost)
                    .put("electricityRate", s.getElectricityRate()).put("monthlyBudget", s.getMonthlyBudget())
                    .put("budgetStatus", budget.status(cost, s.getMonthlyBudget()))
                    .put("budgetRemaining", budget.remaining(cost, s.getMonthlyBudget()))
                    .put("applianceCount", appliances.length).put("roomCount", rooms.length)
                    .put("meterReadingCount", readings.length).put("measuredKwh", prediction.measuredEnergy(readings, readings.length))
                    .put("measuredDays", prediction.measuredDays(readings, readings.length))
                    .put("meterPredictedMonthlyKwh", measured)
                    .put("meterPredictedMonthlyCost", measured == null ? null : measured * s.getElectricityRate())
                    .put("highestConsumer", highest == null ? null : applianceJson(highest, s, manager))
                    .put("rooms", roomBreakdown).put("estimateNote", "Next 30 days from recurring weekly schedules and date exceptions at your flat rate. Meter prediction is separate.");
        }
    }

    /** Builds the generated household report and any required persistent archive. */
    public JsonHelper report(EnergyManager manager) {
        synchronized (manager) {
            JsonHelper applianceList = JsonHelper.array(), history = JsonHelper.array();
            UserSettings settings = manager.getSettings();
            for (Appliance a : manager.getAppliances()) applianceList.add(applianceJson(a, settings, manager));
            MeterReading[] readings = manager.getReadings();
            for (int i = 1; i < readings.length; i++) {
                history.add(JsonHelper.object().put("from", readings[i-1].getDate().toString())
                        .put("to", readings[i].getDate().toString())
                        .put("kwh", readings[i].getReadingKwh() - readings[i-1].getReadingKwh()));
            }
            return JsonHelper.object().put("summary", dashboard(manager))
                    .put("appliances", applianceList).put("meterHistory", history);
        }
    }
    /** Validates or serializes the Monday-first daily-hour values for a device. */
    private JsonHelper weeklyHours(Appliance a) { JsonHelper out=JsonHelper.array(); for(double h:a.getWeeklyHours()) out.add(h); return out; }
    /** Serializes calculated device information for the native Java HTTP API. */
    public JsonHelper applianceJson(Appliance a, UserSettings settings, EnergyManager manager) {
        double monthly=manager.forecastEnergy(a.getId(),ESTIMATE_DAYS);
        return applianceJson(a,settings).put("dailyKwh",monthly/ESTIMATE_DAYS).put("monthlyKwh",monthly)
            .put("monthlyCost",monthly*settings.getElectricityRate());
    }
    /** Serializes calculated device information for the native Java HTTP API. */
    public JsonHelper applianceJson(Appliance a, UserSettings settings) {
        double daily = a.calculateEnergy();
        return JsonHelper.object().put("id", a.getId()).put("type", a.getType()).put("name", a.getName())
                .put("roomId", a.getRoomId()).put("wattage", a.getWattage()).put("hoursPerDay", a.getHoursPerDay())
                .put("quantity", a.getQuantity()).put("dutyCycle", a.getDutyCycle()).put("alwaysOn",a.isAlwaysOn())
                .put("weeklyHours",weeklyHours(a)).put("dailyKwh", daily)
                .put("monthlyKwh", daily * ESTIMATE_DAYS).put("monthlyCost", daily * ESTIMATE_DAYS * settings.getElectricityRate());
    }
}
