package ru.jarvis.student;
import android.content.*;
import android.location.*;
import android.net.Uri;
import java.time.*;
import java.util.*;
import org.json.*;
final class Nearby {
 static final String API="https://api.rasp.yandex-net.ru/v3.0/";
 static Location last(Context c){try{LocationManager m=(LocationManager)c.getSystemService(Context.LOCATION_SERVICE);Location best=null;for(String s:m.getProviders(true)){Location l=m.getLastKnownLocation(s);if(l!=null&&(best==null||l.getTime()>best.getTime()))best=l;}return best;}catch(Exception e){return null;}}
 static synchronized void update(Context c,Location l)throws Exception{
  SharedPreferences p=c.getSharedPreferences("student",0);String key=p.getString("key","");if(key.isEmpty()||l==null||System.currentTimeMillis()-l.getTime()>900000L)return;
  String base="apikey="+Uri.encode(key)+"&format=json&lang=ru_RU";
  JSONArray a=new JSONObject(StudentData.get(API+"nearest_stations/?"+base+"&lat="+l.getLatitude()+"&lng="+l.getLongitude()+"&distance=12&transport_types=suburban&limit=10")).getJSONArray("stations");
  JSONObject best=null;double dist=Double.MAX_VALUE;for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);double d=o.optDouble("distance",Double.MAX_VALUE);if(d<dist&&!o.optString("code").isEmpty()){best=o;dist=d;}}
  if(best==null)throw new java.io.IOException("Нет станций в радиусе 12 км");
  String code=best.getString("code"),title=best.getString("title");double lat=best.optDouble("lat"),lon=best.optDouble("lng");
  if(Double.isNaN(lat)||Double.isNaN(lon)){double[] g=StudentData.geocode(p.getString("geokey",""),"Москва, железнодорожная станция "+title);lat=g[0];lon=g[1];}
  int mins=-1;boolean estimated=false;
  try{String url="https://routing.openstreetmap.de/routed-foot/route/v1/foot/"+l.getLongitude()+","+l.getLatitude()+";"+lon+","+lat+"?overview=false&steps=false";JSONObject route=new JSONObject(StudentData.get(url)).getJSONArray("routes").getJSONObject(0);mins=(int)Math.ceil(route.getDouble("duration")/60d);}catch(Exception e){float[] d=new float[1];Location.distanceBetween(l.getLatitude(),l.getLongitude(),lat,lon,d);mins=(int)Math.ceil(d[0]/75d*1.35);estimated=true;}
  p.edit().putString("near_code",code).putString("near_title",title).putString("near_lat",String.valueOf(lat)).putString("near_lon",String.valueOf(lon)).putInt("near_walk",mins).putBoolean("near_estimate",estimated).putLong("near_stamp",System.currentTimeMillis()).putLong("near_location_stamp",l.getTime()).apply();
  board(c);
 }
 static synchronized void board(Context c)throws Exception{
  SharedPreferences p=c.getSharedPreferences("student",0);String key=p.getString("key",""),code=p.getString("near_code","");if(key.isEmpty()||code.isEmpty())return;
  ZonedDateTime now=State.now();TreeMap<String,JSONObject> times=new TreeMap<>();
  for(int off=0;off<500;off+=100){JSONObject o=new JSONObject(StudentData.get(API+"schedule/?apikey="+Uri.encode(key)+"&station="+Uri.encode(code)+"&date="+now.toLocalDate()+"&transport_types=suburban&event=departure&format=json&limit=100&offset="+off));JSONArray a=o.getJSONArray("schedule");for(int i=0;i<a.length();i++){JSONObject r=a.getJSONObject(i);try{ZonedDateTime t=OffsetDateTime.parse(r.getString("departure")).atZoneSameInstant(StudentData.ZONE);if(!t.isAfter(now))continue;JSONObject th=r.optJSONObject("thread");String dest=th==null?"":th.optString("title");times.put(t.toString()+"|"+dest,new JSONObject().put("time",t.toString()).put("title",dest));}catch(Exception ignored){}}JSONObject pg=o.optJSONObject("pagination");if(a.length()<100||pg==null||off+100>=pg.optInt("total",0))break;}
  JSONArray result=new JSONArray();for(JSONObject o:times.values())result.put(o);p.edit().putString("near_departures",result.toString()).putString("near_board_code",code).putLong("near_board_stamp",System.currentTimeMillis()).apply();
 }
 static boolean fresh(SharedPreferences p){long age=System.currentTimeMillis()-p.getLong("near_location_stamp",0);return age>=0&&age<900000L&&p.contains("near_code");}
 static String walk(SharedPreferences p){if(!fresh(p))return "GPS —";return (p.getBoolean("near_estimate",false)?"≈ ":"")+p.getInt("near_walk",0)+" мин";}
 static String trains(SharedPreferences p){if(!fresh(p))return "Обнови GPS";if(!p.getString("near_code","").equals(p.getString("near_board_code",""))||System.currentTimeMillis()-p.getLong("near_board_stamp",0)>1800000L)return "Обновляем рейсы";try{JSONArray a=new JSONArray(p.getString("near_departures","[]"));StringBuilder b=new StringBuilder();int n=0;ZonedDateTime min=State.now().plusMinutes(p.getInt("near_walk",0)+2);for(int i=0;i<a.length()&&n<3;i++){JSONObject o=a.getJSONObject(i);ZonedDateTime t=ZonedDateTime.parse(o.getString("time"));if(t.isBefore(min))continue;if(n++>0)b.append("\n");String name=o.optString("title");int idx=name.lastIndexOf(" — ");if(idx>=0)name=name.substring(idx+3);b.append(t.format(State.HM));if(!name.isEmpty())b.append("  ").append(name);}return n==0?"Нет доступных рейсов":b.toString();}catch(Exception e){return "Рейсы недоступны";}}
}
