package ru.jarvis.student;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.widget.*;
import android.view.View;
import java.time.*;
import java.time.format.*;
public class Widget extends AppWidgetProvider {
 public static class Schedule extends Widget {} public static class Route extends Widget {} public static class Tasks extends Widget {} public static class Alarm extends Widget {}
 static String compact(String s){String[] a=s.split("\n");StringBuilder b=new StringBuilder();for(int i=0;i<Math.min(a.length,4);i++){String l=a[i];if(l.length()>75)l=l.substring(0,72)+"…";if(i>0)b.append("\n");b.append(l);}return b.toString();}
 public void onUpdate(Context c,AppWidgetManager m,int[] ids){
  SharedPreferences p=c.getSharedPreferences("student",0);
  String plan=p.getString("plan","Маршрут не рассчитан"),schedule=p.getString("schedule_today","Расписание ещё не загружено");
  String updated="Ожидание синхронизации";
  try{ZonedDateTime stamp=ZonedDateTime.parse(p.getString("schedule_stamp",""));updated="РУТ · "+stamp.format(DateTimeFormatter.ofPattern("dd.MM HH:mm"));if(!stamp.toLocalDate().equals(LocalDate.now(StudentData.ZONE)))schedule="Расписание устарело · открой JARVIS";}catch(Exception ignored){}
  for(int id:ids){
   RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
   String title="JARVIS · ТСА-342",left="СЕГОДНЯ · П/Г 2",right="МЦД-2",info=compact(schedule),transport=plan;boolean dual=true;
   String trains=p.getString("next_trains","");long age=System.currentTimeMillis()-p.getLong("trains_stamp",0);if(!trains.isEmpty()&&age<3600000L)transport="Ближайшие\n"+trains+"\n"+plan;
   if(this instanceof Schedule){title="РАСПИСАНИЕ";info=schedule;dual=false;}
   else if(this instanceof Route){title="МЦД-2 · МАРШРУТ";left="Красный Балтиец → Дмитровская";info=transport;dual=false;}
   else if(this instanceof Tasks){title="ДЕДЛАЙНЫ";left="ЗАДАЧИ";info=p.getString("tasks","Нет задач").trim();dual=false;}
   else if(this instanceof Alarm){title="БУДИЛЬНИК";left="ПОДЪЁМ";info=plan.split("\n")[0];dual=false;}
   v.setTextViewText(R.id.title,title);v.setTextViewText(R.id.leftLabel,left);v.setTextViewText(R.id.info,info);v.setTextViewText(R.id.rightLabel,right);v.setTextViewText(R.id.transport,transport);v.setTextViewText(R.id.footer,updated);v.setViewVisibility(R.id.right,dual?View.VISIBLE:View.GONE);
   v.setOnClickPendingIntent(R.id.root,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));m.updateAppWidget(id,v);
  }
 }
 public static void refresh(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);for(Widget w:new Widget[]{new Widget(),new Schedule(),new Route(),new Tasks(),new Alarm()})w.onUpdate(c,m,m.getAppWidgetIds(new ComponentName(c,w.getClass())));}
}
