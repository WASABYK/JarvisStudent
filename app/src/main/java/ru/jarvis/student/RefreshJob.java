package ru.jarvis.student;
import android.app.job.*;
import android.content.*;
public class RefreshJob extends JobService {
 private Thread worker;
 public static void register(Context c){
  JobScheduler scheduler=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
  if(scheduler.getPendingJob(342)==null)scheduler.schedule(new JobInfo.Builder(342,new ComponentName(c,RefreshJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(30*60*1000L).setPersisted(true).build());
 }
 @Override public boolean onStartJob(JobParameters args){
  worker=new Thread(()->{
   try{StudentData.nextTrains(this);}catch(Exception ignored){}
   try{StudentData.schedule(this);if(getSharedPreferences("student",0).getBoolean("route_measured",false)){StudentData.plan(this);WakeAlarm.schedule(this);}}catch(Exception ignored){}
   Widget.refresh(this);jobFinished(args,false);
  });worker.start();return true;
 }
 @Override public boolean onStopJob(JobParameters args){if(worker!=null)worker.interrupt();return true;}
}
