package ru.jarvis.student;
import android.app.*; import android.appwidget.*; import android.content.*; import android.widget.*;
public class Widget extends AppWidgetProvider {
 public void onUpdate(Context c, AppWidgetManager m,int[] ids){ for(int id:ids){ RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget); v.setTextViewText(R.id.info,c.getSharedPreferences("student",0).getString("plan","Открой приложение для расчёта")); v.setOnClickPendingIntent(R.id.root,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE)); m.updateAppWidget(id,v); }}
 public static void refresh(Context c){ AppWidgetManager m=AppWidgetManager.getInstance(c); new Widget().onUpdate(c,m,m.getAppWidgetIds(new ComponentName(c,Widget.class))); }
}