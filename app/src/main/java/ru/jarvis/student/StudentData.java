package ru.jarvis.student;
import android.content.*;
import android.net.Uri;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.regex.*;
import java.net.*;
import java.io.*;
import org.json.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.*;
import org.jsoup.select.Elements;

public final class StudentData {
 public static final ZoneId ZONE=ZoneId.of("Europe/Moscow");
 public static final String SITE="https://miit.ru/timetable/193875";
 public static final String FROM="s9601947",TO="s9600901";
 private static final Pattern TIME=Pattern.compile("(?<!\\d)([01]?\\d|2[0-3]):[0-5]\\d(?!\\d)");
 private static final Pattern DAY=Pattern.compile("(?iu)\\b(\\d{1,2})\\s+(января|февраля|марта|апреля|мая|июня|июля|августа|сентября|октября|ноября|декабря)\\b");
 private static final String[] MONTHS={"января","февраля","марта","апреля","мая","июня","июля","августа","сентября","октября","ноября","декабря"};
 private static final Pattern LESSON=Pattern.compile("(?iu)лекция|практическое занятие|лабораторная работа|семинар|консультация|экзамен|зач[её]т|занятие");
 private static final Pattern GROUP1=Pattern.compile("(?iu)(?:п\\s*/\\s*гр\\.?|подгруппа|п/г)\\s*1(?!\\d)");
 private static final Pattern GROUP2=Pattern.compile("(?iu)(?:п\\s*/\\s*гр\\.?|подгруппа|п/г)\\s*2(?!\\d)");
 static LocalDate day(String t,LocalDate reference){Matcher m=DAY.matcher(t);if(!m.find())return null;int month=Arrays.asList(MONTHS).indexOf(m.group(2).toLowerCase(Locale.ROOT))+1;try{LocalDate d=LocalDate.of(reference.getYear(),month,Integer.parseInt(m.group(1)));if(d.isBefore(reference.minusMonths(6)))d=d.plusYears(1);if(d.isAfter(reference.plusMonths(6)))d=d.minusYears(1);return d;}catch(Exception e){return null;}}
 static String firstTime(String t){Matcher m=TIME.matcher(t);if(!m.find())return null;String s=m.group();return s.length()==4?"0"+s:s;}
 static String clean(String s){return s.replace('\u00a0',' ').replaceAll("[ \\t]+"," ").trim();}
 static boolean forGroup(String s){return !GROUP1.matcher(s).find()||GROUP2.matcher(s).find();}
 static void add(JSONArray a,Set<String> seen,LocalDate d,String time,String title)throws Exception{if(d==null||time==null||title==null)return;title=clean(title);if(!LESSON.matcher(title).find()||!forGroup(title)||title.length()>800)return;String id=d+"|"+time+"|"+title;if(!seen.add(id))return;a.put(new JSONObject().put("date",d.toString()).put("time",time).put("title",title));}
 public static JSONArray parse(Document doc,LocalDate reference)throws Exception{
  JSONArray a=new JSONArray();Set<String> seen=new HashSet<>();
  for(Element table:doc.select("table")){
   Map<Integer,LocalDate> columns=new HashMap<>();
   for(Element tr:table.select("tr")){
    Elements cells=tr.select("> th, > td");if(cells.isEmpty())continue;
    int pos=0;boolean header=false;
    for(Element c:cells){LocalDate d=day(c.text(),reference);int span=1;try{span=Math.max(1,Integer.parseInt(c.attr("colspan")));}catch(Exception ignored){}if(d!=null&&c.text().length()<100&&!LESSON.matcher(c.text()).find()){if(!header){columns.clear();header=true;}for(int k=0;k<span;k++)columns.put(pos+k,d);}pos+=span;}
    if(header)continue;
    String time=null;for(Element c:cells){if(!LESSON.matcher(c.text()).find()){time=firstTime(c.text());if(time!=null)break;}}
    if(time==null)continue;pos=0;
    for(Element c:cells){int span=1;try{span=Math.max(1,Integer.parseInt(c.attr("colspan")));}catch(Exception ignored){}LocalDate d=columns.get(pos);if(d!=null){String title=c.text();if(GROUP1.matcher(title).find()&&GROUP2.matcher(title).find()){for(Element ch:c.children())if(LESSON.matcher(ch.text()).find())add(a,seen,d,time,ch.text());}else add(a,seen,d,time,title);}pos+=span;}
   }
  }
  if(a.length()==0){
   LocalDate current=null;String time=null;
   for(Element e:doc.select("h2,h3,h4,h5,li,div,p,tr")){
    if(e.parents().stream().anyMatch(x->x.tagName().equals("nav")||x.tagName().equals("footer")))continue;
    String s=clean(e.text());if(s.isEmpty()||s.length()>800)continue;
    LocalDate d=day(s,reference);if(d!=null&&s.length()<80&&!LESSON.matcher(s).find()){current=d;time=null;continue;}
    if(current==null)continue;
    String t=firstTime(s);if(t!=null&&!LESSON.matcher(s).find()&&s.length()<60){time=t;continue;}
    if(LESSON.matcher(s).find()&&e.children().stream().noneMatch(ch->LESSON.matcher(ch.text()).find()&&firstTime(ch.text())!=null))add(a,seen,current,t==null?time:t,s);
   }
  }
  ArrayList<JSONObject> sorted=new ArrayList<>();for(int i=0;i<a.length();i++)sorted.add(a.getJSONObject(i));sorted.sort(Comparator.comparing(o->o.optString("date")+"T"+o.optString("time")));JSONArray result=new JSONArray();for(JSONObject o:sorted)result.put(o);return result;
 }
 public static JSONArray schedule(Context c)throws Exception{
  LocalDate now=LocalDate.now(ZONE);LocalDate start=now.minusDays(now.getDayOfWeek().getValue()-1);
  JSONArray out=new JSONArray();Set<String> ids=new HashSet<>();
  for(int week=0;week<2;week++){
   LocalDate ref=start.plusWeeks(week);Exception failure=null;JSONArray chunk=null;
   for(String host:new String[]{"https://miit.ru","https://www.miit.ru","https://rut-miit.ru"})try{
    Document doc=Jsoup.connect(host+"/timetable/193875?start="+ref+"&type=1").userAgent("Mozilla/5.0 (Android) JARVIS Student").timeout(12000).get();
    if(!doc.text().contains("ТСА-342"))throw new IOException("Не найдена группа ТСА-342");
    chunk=parse(doc,ref);if(chunk.length()>0)break;
   }catch(Exception e){failure=e;}
   if(chunk!=null)for(int i=0;i<chunk.length();i++){JSONObject o=chunk.getJSONObject(i);if(ids.add(o.toString()))out.put(o);}
   if(week==0&&out.length()==0&&failure!=null)throw failure;
  }
  if(out.length()==0)throw new IOException("Формат расписания не распознан");
  android.content.SharedPreferences p=c.getSharedPreferences("student",0);String today=now.toString(),tomorrow=now.plusDays(1).toString();
  StringBuilder a=new StringBuilder(),b=new StringBuilder();JSONObject next=null;
  for(int i=0;i<out.length();i++){JSONObject o=out.getJSONObject(i);String date=o.getString("date"),time=o.getString("time"),title=o.getString("title");if(date.equals(today))a.append(time).append("  ").append(title).append('\n');if(date.equals(tomorrow))b.append(time).append("  ").append(title).append('\n');if(date.compareTo(tomorrow)>=0&&(next==null||(date+"T"+time).compareTo(next.getString("date")+"T"+next.getString("time"))<0))next=o;}
  SharedPreferences.Editor ed=p.edit().putString("schedule_json",out.toString()).putString("schedule_today",a.length()==0?"На сегодня пары не найдены":a.toString()).putString("schedule_tomorrow",b.length()==0?"На завтра пары не найдены":b.toString()).putString("schedule_stamp",ZonedDateTime.now(ZONE).toString()).putString("schedule_error","");
  if(next!=null)ed.putString("date",next.getString("date")).putString("lesson",next.getString("time"));ed.apply();return out;
 }
 public static String get(String url)throws Exception{HttpURLConnection conn=(HttpURLConnection)new URL(url).openConnection();conn.setConnectTimeout(12000);conn.setReadTimeout(12000);try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return out.toString("UTF-8");}finally{conn.disconnect();}}
 public static double[] geocode(String key,String query)throws Exception{
  JSONObject o=new JSONObject(get("https://geocode-maps.yandex.ru/1.x/?format=json&results=1&apikey="+Uri.encode(key)+"&geocode="+Uri.encode(query)));
  String[] s=o.getJSONObject("response").getJSONObject("GeoObjectCollection").getJSONArray("featureMember").getJSONObject(0).getJSONObject("GeoObject").getJSONObject("Point").getString("pos").split(" ");
  return new double[]{Double.parseDouble(s[1]),Double.parseDouble(s[0])};
 }
 public static void refresh(Context c){try{schedule(c);}catch(Exception e){c.getSharedPreferences("student",0).edit().putString("schedule_error","Обновление не удалось. Показан последний сохранённый результат.").apply();}}
}
