package ru.jarvis.student;
import org.json.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.io.IOException;

final class RutApi {
 static final String BASE="https://rut-miit.ru/data-service/data/timetable/v2/group/193875";
 static JSONArray array(JSONObject o,String k){JSONArray a=o.optJSONArray(k);return a==null?new JSONArray():a;}
 static String names(JSONObject e,String key,String attr){JSONArray a=array(e,key);StringBuilder b=new StringBuilder();for(int i=0;i<a.length();i++){JSONObject x=a.optJSONObject(i);String s=x==null?a.optString(i):x.optString(attr);if(!s.isEmpty()){if(b.length()>0)b.append(", ");b.append(s);}}return b.toString();}
 static LocalDateTime dt(String s){try{return OffsetDateTime.parse(s).atZoneSameInstant(StudentData.ZONE).toLocalDateTime();}catch(Exception e){return LocalDateTime.parse(s);}}
 static LocalDate monday(LocalDate d){return d.minusDays(d.getDayOfWeek().getValue()-1);}
 static void add(ArrayList<JSONObject> out,Set<String> seen,JSONObject e,LocalDate day,LocalDateTime start,LocalDateTime end)throws Exception{
  String groups=names(e,"groups","name");if(!StudentData.forGroup(groups))return;
  String name=e.optString("name");if(name.isEmpty())return;
  String room=names(e,"rooms","name"),teacher=names(e,"lecturers","shortFio"),type=e.optString("typeName");
  String time=start.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"));String title=name+(room.isEmpty()?"":" · "+room)+(teacher.isEmpty()?"":" · "+teacher);
  String id=day+"|"+time+"|"+title;if(!seen.add(id))return;
  out.add(new JSONObject().put("date",day.toString()).put("time",time).put("end",end.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))).put("name",name).put("room",room).put("teacher",teacher).put("type",type).put("title",title));
 }
 static JSONArray load()throws Exception{
  LocalDate now=LocalDate.now(StudentData.ZONE),limit=now.plusDays(14);JSONArray list=new JSONObject(StudentData.get(BASE)).getJSONArray("timetables");ArrayList<JSONObject> out=new ArrayList<>();Set<String> seen=new HashSet<>();boolean covered=false;
  for(int i=0;i<list.length();i++){JSONObject t=list.getJSONObject(i);LocalDate start=LocalDate.parse(t.getString("startDate")),end=LocalDate.parse(t.getString("endDate"));if(end.isBefore(now)||start.isAfter(limit))continue;covered=true;
   JSONObject detail=new JSONObject(StudentData.get(BASE+"/"+android.net.Uri.encode(t.getString("id"))));
   JSONObject periodic=detail.optJSONObject("periodicContent"),non=detail.optJSONObject("nonPeriodicContent");
   if(periodic!=null){JSONObject recurrence=periodic.getJSONObject("recurrence");int current=recurrence.optInt("currentNumber",1),interval=recurrence.optInt("interval",2);if(interval<1)throw new IOException("Некорректный цикл расписания");
    JSONArray events=array(periodic,"events");for(int k=0;k<events.length();k++){JSONObject e=events.getJSONObject(k);LocalDateTime a=dt(e.getString("startDatetime")),b=dt(e.getString("endDatetime"));JSONObject rule=e.optJSONObject("recurrenceRule");int cycle=rule==null?interval:rule.optInt("interval",interval);if(cycle<1)continue;
     for(LocalDate day=now;!day.isAfter(limit);day=day.plusDays(1)){if(day.isBefore(start)||day.isAfter(end)||day.getDayOfWeek()!=a.getDayOfWeek())continue;long week=ChronoUnit.WEEKS.between(monday(start),monday(day));int number=(int)Math.floorMod(week-current+1,cycle)+1;if(number==e.optInt("periodNumber",1))add(out,seen,e,day,a,b);}
    }
   }
   if(non!=null){JSONArray events=array(non,"events");for(int k=0;k<events.length();k++){JSONObject e=events.getJSONObject(k);LocalDateTime a=dt(e.getString("startDatetime")),b=dt(e.getString("endDatetime"));if(!a.toLocalDate().isBefore(now)&&!a.toLocalDate().isAfter(limit))add(out,seen,e,a.toLocalDate(),a,b);}}
  }
  if(!covered)throw new IOException("Нет действующего расписания в API");
  if(out.isEmpty())throw new IOException("API не вернул занятия на ближайшие две недели");
  out.sort(Comparator.comparing(o->o.optString("date")+"T"+o.optString("time")));JSONArray result=new JSONArray();for(JSONObject o:out)result.put(o);return result;
 }
}
