package ru.jarvis.student;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.widget.*;
import android.view.View;
import java.time.*;
import org.json.*;
public class Widget extends AppWidgetProvider {
 public static class Schedule extends Widget {} public static class Route extends Widget {} public static class Tasks extends Widget {} public static class Alarm extends Widget {}
 static String compact(String s,int max){return s.length()>max?s.substring(0,max-1)+"…":s;}
 public void onUpdate(Context c,AppWidgetManager m,int[] ids){
  SharedPreferences p=c.getSharedPreferences("student",0);String status=State.scheduleStatus(p);
  for(int id:ids){
   RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
   String title="JARVIS",left="СЕГОДНЯ · П/Г 2",right="МЦД-2 · МСК",info=State.today(p,4),transport=State.train(p),footer=status;boolean dual=true;
   if(State.planValid(p))transport+="\n\nПодъём "+State.wake(p);else transport+="\n\nПодъём —";
   if(this instanceof Schedule){title="Следующая пара";dual=false;JSONObject n=State.next(p);left="ТСА-342 · П/Г 2";info=n==null?(State.scheduleFresh(p)?"Нет предстоящих пар":"Расписание не получено"):n.optString("time")+" · "+n.optString("date")+"\n"+n.optString("name",n.optString("title"))+"\n"+n.optString("room");}
   else if(this instanceof Route){title="Маршрут";left="Красный Балтиец → Дмитровская";info=State.train(p)+"\n"+State.plan(p);dual=false;footer="Рейсы по расписанию · МСК";}
   else if(this instanceof Tasks){title="Дедлайны";left="МОИ ЗАДАЧИ";info=p.getString("tasks","").trim();if(info.isEmpty())info="Нет задач";dual=false;footer="JARVIS · STUDENT";}
   else if(this instanceof Alarm){title="Подъём";left=p.getBoolean("auto_alarm",false)?"АВТОСИГНАЛ":"АВТОСИГНАЛ ВЫКЛЮЧЕН";info=State.wake(p);dual=false;footer=State.planValid(p)&&p.contains("alarm_scheduled")?"Сигнал установлен":State.planValid(p)?"План рассчитан":"Нет подтверждённого плана";}
   v.setTextViewText(R.id.title,title);v.setTextViewText(R.id.leftLabel,left);v.setTextViewText(R.id.info,compact(info,260));v.setTextViewText(R.id.rightLabel,right);v.setTextViewText(R.id.transport,transport);v.setTextViewText(R.id.footer,footer);v.setViewVisibility(R.id.right,dual?View.VISIBLE:View.GONE);
   v.setOnClickPendingIntent(R.id.root,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));m.updateAppWidget(id,v);
  }
 }
 public static void refresh(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);for(Widget w:new Widget[]{new Widget(),new Schedule(),new Route(),new Tasks(),new Alarm()})w.onUpdate(c,m,m.getAppWidgetIds(new ComponentName(c,w.getClass())));}
}
