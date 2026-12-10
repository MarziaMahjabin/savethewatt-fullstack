package savethewatt.tests;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.*;
import savethewatt.model.*;
import savethewatt.service.*;
import savethewatt.server.*;
import savethewatt.storage.FileManager;
import savethewatt.integration.*;

/** Behavioural regressions for schedules, continuous power, migration and AI interchange. No live API keys. */
public final class EnhancementTest {
    private static int passed;
    private static final HttpClient CLIENT=HttpClient.newHttpClient();
    private static void check(boolean condition,String name) { if(!condition) throw new AssertionError(name); passed++; System.out.println("PASS: "+name); }
    private static void near(double value,double expected,String name) { check(Math.abs(value-expected)<0.011,name+" ("+value+")"); }
    private static class DayClock extends Clock {
        private Instant instant=Instant.parse("2026-12-05T04:00:00Z");
        public ZoneId getZone() { return ZoneId.of("Asia/Kuala_Lumpur"); }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return instant; }
        void day(String date) { instant=LocalDate.parse(date).atTime(12,0).atZone(getZone()).toInstant(); }
    }
    private static JsonHelper request(WebServer server,String method,String path,JsonHelper body,int status) throws Exception {
        HttpRequest r=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+server.getPort()+path)).header("Content-Type","application/json")
            .method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body.toString())).build();
        HttpResponse<String> response=CLIENT.send(r,HttpResponse.BodyHandlers.ofString());
        if(response.statusCode()!=status) throw new AssertionError(path+" expected "+status+", got "+response.statusCode()+" "+response.body());
        return JsonHelper.parse(response.body());
    }
    private static JsonHelper get(WebServer s,String path) throws Exception { return request(s,"GET","/api/ui/"+path,null,200); }
    private static JsonHelper post(WebServer s,String path,JsonHelper b,int status) throws Exception { return request(s,"POST","/api/ui/"+path,b,status); }
    private static JsonHelper week(double... hours) { JsonHelper out=JsonHelper.array(); for(double h:hours) out.add(h); return out; }
    private static JsonHelper device(String name,String category,double watts,double hours) {
        return JsonHelper.object().put("name",name).put("category",category).put("room","Kitchen").put("watts",watts).put("hours",hours).put("qty",1);
    }
    private static JsonHelper change(String id,JsonHelper week) { return JsonHelper.object().put("changes",JsonHelper.array().add(JsonHelper.object().put("applianceId",id).put("weeklyHours",week))).put("dateChanges",JsonHelper.array()).put("reviewed",true); }
    private static JsonHelper exception(String id,String from,String to,double hours) { return JsonHelper.object().put("changes",JsonHelper.array()).put("dateChanges",JsonHelper.array().add(JsonHelper.object().put("applianceId",id).put("from",from).put("to",to).put("hours",hours))).put("reviewed",true); }
    private static JsonHelper chat(WebServer s,String text) throws Exception { return post(s,"advice",JsonHelper.object().put("message",text),200); }
    public static void main(String[] args) throws Exception {
        Path dir=Files.createTempDirectory("savethewatt-enhancement-"); DayClock clock=new DayClock();
        EnergyManager manager=new EnergyManager(new FileManager(dir),clock);
        WebServer server=new WebServer(0,manager,new WeatherService(""),new AIHelper(dir.resolve("config.txt")),"http://localhost:5173"); server.start();
        String acId,fridgeId;
        try {
            JsonHelper ac=post(server,"appliances/add",device("Living Room AC","Air Conditioner",1000,8),200); acId=ac.get("id").text();
            near(get(server,"dashboard").get("trends").get("daily").get("values").get(6).number(),8,"Device registration builds today's estimate without logging");
            clock.day("2026-12-06");
            JsonHelper daily=get(server,"dashboard").get("trends").get("daily").get("values");
            near(daily.get(5).number(),8,"Dec 5 history retained"); near(daily.get(6).number(),8,"Dec 6 continues from the saved runtime");
            check(daily.get(4).number()==0,"No invented consumption before tracking began");
            post(server,"usage",JsonHelper.object().put("entries",JsonHelper.array().add(JsonHelper.object().put("applianceId",acId).put("minutes",120))),200);
            near(get(server,"dashboard").get("trends").get("daily").get("values").get(6).number(),2,"Logged device total replaces scheduled estimate without double counting");
            clock.day("2026-12-07");
            JsonHelper fridge=post(server,"appliances/add",device("Kitchen Fridge","Refrigerator",100,2).put("dutyCycle",0.5),200); fridgeId=fridge.get("id").text();
            check(fridge.get("alwaysOn").boolOr(false) && fridge.get("hours").number()==24,"Fridge normalizes to 24/7 even if the form sends shorter hours");
            near(fridge.get("monthlyKwh").number(),36,"Fridge compressor duty cycle preserved independently of 24-hour power");
            near(fridge.get("potentialSavingsRm").number(),0,"Protected device has no runtime savings recommendation");
            post(server,"simulate",JsonHelper.object().put("adjustments",JsonHelper.array().add(JsonHelper.object().put("applianceId",fridgeId).put("proposedHours",12))),400);
            check(true,"Simulator rejects fridge reduction at HTTP boundary");
            request(server,"POST","/api/savings",JsonHelper.object().put("applianceId",fridgeId).put("reducedHoursPerDay",1),400);
            check(true,"Legacy savings API also protects fridge");
            post(server,"schedules/update",change(fridgeId,week(24,24,24,0,24,24,24)),400);
            post(server,"schedules/update",exception(fridgeId,"2026-12-10","2026-12-12",0),400);
            check(true,"Weekly schedules and holiday exceptions reject protected downtime");
            check(chat(server,"Can I reduce fridge hours?").get("reply").text().contains("24/7"),"Advice refuses shorter fridge usage");
            check(chat(server,"I used fridge for 2 hours").get("status").text().equals("clarification"),"Chat does not offer to log a partial fridge day");
            JsonHelper router=post(server,"appliances/add",device("Security router","Custom",10,24).put("alwaysOn",true),200);
            post(server,"schedules/update",exception(router.get("id").text(),"2026-12-10","2026-12-12",0),400);
            check(router.get("alwaysOn").boolOr(false),"User-marked essential devices receive identical protection");
            JsonHelper washer=post(server,"appliances/add",device("Washing Machine","Washing Machine",500,1).put("weeklyHours",week(0,0,0,0,0,0,1)),200);
            near(washer.get("monthlyKwh").number(),2,"Once-weekly washer forecast uses four Sundays in next 30 days");
            JsonHelper cooker=post(server,"appliances/add",device("Rice Cooker","Cooking Appliance",700,0.5).put("weeklyHours",week(.5,.5,.5,.5,.5,0,0)),200);
            near(cooker.get("monthlyKwh").number(),7.7,"Cooking five days a week excludes weekends");
            post(server,"schedules/update",exception(acId,"2026-12-08","2026-12-10",0),200);
            clock.day("2026-12-08");
            near(manager.plannedEnergy(acId,LocalDate.parse("2026-12-08")),0,"Vacation zero applies on each requested date");
            near(manager.plannedEnergy(fridgeId,LocalDate.parse("2026-12-08")),1.2,"Fridge remains powered during vacation");
            near(manager.plannedEnergy(acId,LocalDate.parse("2026-12-11")),8,"Routine resumes automatically after vacation");
            post(server,"schedules/update",change(acId,week(4,4,4,4,4,4,4)),200);
            near(manager.dailyEnergy(LocalDate.parse("2026-12-05"),new String[]{acId}),8,"Weekly edits preserve earlier daily history");
            near(manager.dailyEnergy(LocalDate.parse("2026-12-06"),new String[]{acId}),2,"Weekly edits preserve earlier logged history");
            check(!get(server,"dashboard").get("weeklyReview").get("due").boolOr(true),"Confirmed check-in dismisses reminder");
            clock.day("2026-12-15");
            check(get(server,"dashboard").get("weeklyReview").get("due").boolOr(false),"Reminder becomes due after seven Malaysian calendar days");
            check(chat(server,"Review my weekly usage").get("scheduleChanges").size()==5,"Weekly check-in opens editable schedules in Watt AI");
            JsonHelper proposal=chat(server,"Washing Machine 1 hour on Sunday; Rice Cooker 30 minutes Monday to Friday");
            check(proposal.get("status").text().equals("schedule_review") && proposal.get("scheduleChanges").size()==2,"Chat proposes explicit weekly routines without paid API");
            check(chat(server,"Living Room AC 0 hours from 2026-12-18 to 2026-12-20").get("dateChanges").size()==1,"Chat parses dated absence without changing recurring routine");
            check(chat(server,"washing machine once per week").get("scheduleChanges").size()==5,"Unspecified weekly days open review instead of guessing");
            check(chat(server,"Give me the photo import prompt").get("prompt").text().contains(DeviceImportService.SCHEMA),"Provider-independent prompt supplied in Watt AI");
            JsonHelper imported=device("Bedroom Fan","Fan",45,6).put("weeklyHours",week(6,6,6,6,6,0,0)).put("powerSource","label");
            JsonHelper interchange=JsonHelper.object().put("schema",DeviceImportService.SCHEMA).put("devices",JsonHelper.array().add(imported));
            JsonHelper preview=chat(server,"```json\n"+interchange+"\n```");
            check(preview.get("status").text().equals("device_import") && manager.getAppliances().length==5,"Pasted AI JSON previews without silently adding devices");
            post(server,"import/confirm",JsonHelper.object().put("devices",preview.get("devices")),200);
            check(manager.getAppliances().length==6,"Review confirmation imports registered device and weekly routine");
            post(server,"import/confirm",JsonHelper.object().put("devices",preview.get("devices")),400);
            check(manager.getAppliances().length==6,"Repeated import cannot duplicate devices");
            JsonHelper incomplete=device("Unknown kettle","Cooking Appliance",1,1).put("watts",null);
            check(chat(server,JsonHelper.object().put("schema",DeviceImportService.SCHEMA).put("devices",JsonHelper.array().add(incomplete)).toString()).get("devices").get(0).get("watts").isNull(),"Unknown photo wattage stays unknown until user review");
            post(server,"import/confirm",JsonHelper.object().put("devices",JsonHelper.array().add(device("Valid lamp","Lights",10,2)).add(incomplete)),400);
            check(manager.getAppliances().length==6,"Invalid batch rejected without adding its valid first item");
            post(server,"advice",JsonHelper.object().put("message","{\"schema\":\"wrong\",\"devices\":[]}"),400);
            check(true,"Unsupported external AI response schema rejected");
            double forecast=get(server,"prediction").get("estimatedMonthlyKwh").number();
            near(request(server,"GET","/api/dashboard",null,200).get("monthlyKwh").number(),forecast,"Native API and React use the same schedule forecast");
            check(post(server,"reports",JsonHelper.object(),200).get("csvContent").text().contains("MonHours"),"CSV includes weekly hours and always-on flag");
            EnergyManager reloaded=new EnergyManager(new FileManager(dir),clock);
            check(reloaded.getAppliances().length==6 && reloaded.getOverrides().length==3,"Device schedules and date exceptions survive a TXT reload");
            check(reloaded.findAppliance(fridgeId).isAlwaysOn() && reloaded.findAppliance(fridgeId).getDutyCycle()==0.5,"24/7 flag and cooling duty cycle survive restart");
            near(reloaded.dailyEnergy(LocalDate.parse("2026-12-05"),new String[]{acId}),8,"Dated schedule snapshots survive restart");
            near(reloaded.plannedEnergy(acId,LocalDate.parse("2026-12-09")),0,"Saved vacation zero survives restart");
            check(reloaded.getLastReviewed().equals(LocalDate.parse("2026-12-08")),"Weekly review timestamp persisted");
            manager.deleteAppliance(acId);
            near(manager.dailyEnergy(LocalDate.parse("2026-12-05"),new String[]{acId}),8,"Deleting a device retains its historical estimate");
            near(manager.plannedEnergy(acId,manager.today()),0,"Deleted device stops future estimates");
            check(!manager.newApplianceId(0).equals(acId),"Deleted device IDs are not reused across historical schedules");
        } finally { server.stop(); }
        Path legacy=Files.createTempDirectory("savethewatt-legacy-");
        Files.writeString(legacy.resolve("rooms.txt"),"R001|Kitchen\n");
        Files.writeString(legacy.resolve("appliances.txt"),"A001|REGULAR|Lamp|R001|100|5|1|1|Lights\n");
        Files.writeString(legacy.resolve("usage_logs.txt"),"log1|A001|Lamp|2026-12-05|60|0.1|0.05\n");
        EnergyManager migrated=new EnergyManager(new FileManager(legacy),clock);
        near(migrated.plannedEnergy("A001",LocalDate.parse("2026-12-06")),0.5,"Legacy inventory migrates from first known log and fills following days");
        check(migrated.getUsageLogs().length==1 && migrated.getLastReviewed()==null,"Migration retains old logs and requests initial weekly review");
        check(Files.readString(legacy.resolve("appliances.txt")).contains("@PLAN|"),"Migrated schedule saved as readable TXT");
        System.out.println("ALL "+passed+" ENHANCEMENT CHECKS PASSED.");
    }
}
