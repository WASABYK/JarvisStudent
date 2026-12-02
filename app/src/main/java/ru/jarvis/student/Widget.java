package ru.jarvis.student;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.widget.*;
import android.view.View;
import java.time.*;
import java.time.format.*;
import java.util.*;
import org.json.*;
public class Widget extends AppWidgetProvider {
 public static class Schedule extends Widget {} public static class Route extends Widget {} public static class Tasks extends Widget {} public static class Alarm extends Widget {}
 static final String TURN="ru.jarvis.student.WIDGET_DAY";
 @Override public void onReceive(Context c,Intent intent){super.onReceive(c,intent);if(TURN.equals(intent.getAction())){int id=intent.getIntExtra("widget",-1);if(id<0)return;SharedPreferences p=c.getSharedPreferences("student",0);String k="widget_day_"+id;int d=p.getInt(k,defaultDay(p));p.edit().putInt(k,Math.max(0,Math.min(14,d+intent.getIntExtra("step",0)))).apply();onUpdate(c,AppWidgetManager.getInstance(c),new int[]{id});}}
 static int defaultDay(SharedPreferences p){JSONObject n=State.next(p);if(n==null)return 0;try{return (int)Math.max(0,Math.min(14,java.time.temporal.ChronoUnit.DAYS.between(State.now().toLocalDate(),LocalDate.parse(n.getString("date")))));}catch(Exception e){return 0;}}
 static String dayLessons(SharedPreferences p,LocalDate day){StringBuilder b=new StringBuilder();try{JSONArray a=new JSONArray(p.getString("schedule_json","[]"));int n=0;for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);if(!day.toString().equals(o.optString("date")))continue;if(n++>=4){b.append("\n…");break;}if(b.length()>0)b.append("\n\n");String title=o.optString("name",o.optString("title")).replace("Теория линейных электрических цепей","ТЛЭЦ");if(title.length()>38)title=title.substring(0,35)+"…";b.append(o.optString("time")).append("  ").append(title);String room=o.optString("room").replace("Аудитория ","");if(!room.isEmpty())b.append("\nауд. ").append(room);}}catch(Exception ignored){}return b.length()==0?(State.scheduleFresh(p)?"Нет занятий в данных":"Расписание не получено"):b.toString();}
 PendingIntent dayAction(Context c,int id,int step){Intent i=new Intent(c,getClass()).setAction(TURN).putExtra("widget",id).putExtra("step",step);return PendingIntent.getBroadcast(c,id*10+(step<0?1:2),i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
 static String compact(String s,int max){return s.length()>max?s.substring(0,max-1)+"…":s;}
 public void onUpdate(Context c,AppWidgetManager m,int[] ids){
  SharedPreferences p=c.getSharedPreferences("student",0);String status=State.scheduleStatus(p);
  for(int id:ids){
   RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
   LocalDate day=State.now().toLocalDate().plusDays(p.getInt("widget_day_"+id,defaultDay(p)));String title=day.format(DateTimeFormatter.ofPattern("EEE, d MMM",new Locale("ru"))),left="ТСА-342 · П/Г 2",right=Nearby.fresh(p)?p.getString("near_title","Станция"):"Ближайшая станция",info=dayLessons(p,day),transport=Nearby.trains(p),footer=status;boolean dual=true;
   if(this instanceof Schedule){title="Следующая пара";dual=false;JSONObject n=State.next(p);left="ТСА-342 · П/Г 2";info=n==null?(State.scheduleFresh(p)?"Нет предстоящих пар":"Расписание не получено"):n.optString("time")+" · "+n.optString("date")+"\n"+n.optString("name",n.optString("title"))+"\n"+n.optString("room");}
   else if(this instanceof Route){title="Транспорт";left=Nearby.fresh(p)?p.getString("near_title","Станция"):"Ближайшая станция";info=Nearby.walk(p)+"\n"+Nearby.trains(p);dual=false;footer="Рейсы по расписанию · МСК";}
   else if(this instanceof Tasks){title="Дедлайны";left="МОИ ЗАДАЧИ";info=p.getString("tasks","").trim();if(info.isEmpty())info="Нет задач";dual=false;footer="JARVIS · STUDENT";}
   else if(this instanceof Alarm){title="Подъём";left=p.getBoolean("auto_alarm",false)?"АВТОСИГНАЛ":"АВТОСИГНАЛ ВЫКЛЮЧЕН";info=State.wake(p);dual=false;footer=State.planValid(p)&&p.contains("alarm_scheduled")?"Сигнал установлен":State.planValid(p)?"План рассчитан":"Нет подтверждённого плана";}
   v.setTextViewText(R.id.title,title);v.setTextViewText(R.id.leftLabel,left);v.setTextViewText(R.id.info,compact(info,260));v.setTextViewText(R.id.rightLabel,right);v.setTextViewText(R.id.transport,transport);v.setTextViewText(R.id.footer,footer);v.setViewVisibility(R.id.right,dual?View.VISIBLE:View.GONE);v.setTextViewText(R.id.walkValue,Nearby.walk(p));v.setViewVisibility(R.id.previous,dual?View.VISIBLE:View.GONE);v.setViewVisibility(R.id.next,dual?View.VISIBLE:View.GONE);if(dual){v.setOnClickPendingIntent(R.id.previous,dayAction(c,id,-1));v.setOnClickPendingIntent(R.id.next,dayAction(c,id,1));}
   v.setOnClickPendingIntent(R.id.root,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));m.updateAppWidget(id,v);
  }
 }
 public static void refresh(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);for(Widget w:new Widget[]{new Widget(),new Schedule(),new Route(),new Tasks(),new Alarm()})w.onUpdate(c,m,m.getAppWidgetIds(new ComponentName(c,w.getClass())));}
}
