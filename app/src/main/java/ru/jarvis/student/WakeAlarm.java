package ru.jarvis.student;
import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import java.time.*;
public class WakeAlarm extends BroadcastReceiver {
 static PendingIntent signal(Context c){return PendingIntent.getBroadcast(c,342,new Intent(c,WakeAlarm.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
 static PendingIntent launch(Context c){return PendingIntent.getActivity(c,343,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
 public static void cancel(Context c){((AlarmManager)c.getSystemService(Context.ALARM_SERVICE)).cancel(signal(c));c.getSharedPreferences("student",0).edit().remove("alarm_scheduled").apply();}
 public static boolean schedule(Context c){
  SharedPreferences p=c.getSharedPreferences("student",0);if(!p.getBoolean("auto_alarm",false))return false;if(!State.planValid(p)){cancel(c);return false;}
  try{
   ZonedDateTime wake=ZonedDateTime.parse(p.getString("wake_iso",""));long when=wake.toInstant().toEpochMilli();if(when<=System.currentTimeMillis())return false;
   AlarmManager m=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
   if(Build.VERSION.SDK_INT>=31&&!m.canScheduleExactAlarms())return false;
   if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0)return false;
   m.setAlarmClock(new AlarmManager.AlarmClockInfo(when,launch(c)),signal(c));p.edit().putString("alarm_scheduled",wake.toString()).apply();return true;
  }catch(Exception e){return false;}
 }
 @Override public void onReceive(Context c,Intent intent){
  if(!c.getSharedPreferences("student",0).getBoolean("auto_alarm",false)||!State.planValid(c.getSharedPreferences("student",0)))return;
  NotificationManager n=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
  NotificationChannel channel=new NotificationChannel("wake","Подъём JARVIS",NotificationManager.IMPORTANCE_HIGH);
  channel.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());channel.enableVibration(true);n.createNotificationChannel(channel);
  Notification note=new Notification.Builder(c,"wake").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("J.A.R.V.I.S. · пора вставать").setContentText("До первой пары: проверь маршрут и время выхода.").setCategory(Notification.CATEGORY_ALARM).setContentIntent(launch(c)).setAutoCancel(true).build();
  if(Build.VERSION.SDK_INT<33||c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)==0)n.notify(342,note);
  c.getSharedPreferences("student",0).edit().remove("alarm_scheduled").apply();
 }
}
