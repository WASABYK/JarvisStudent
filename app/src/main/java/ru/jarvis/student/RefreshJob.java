package ru.jarvis.student;
import android.app.job.*;
import android.content.*;
public class RefreshJob extends JobService {
 private Thread worker;
 public static void register(Context c){
  JobScheduler scheduler=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
  scheduler.cancel(342);if(scheduler.getPendingJob(343)==null)scheduler.schedule(new JobInfo.Builder(343,new ComponentName(c,RefreshJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15*60*1000L).setPersisted(true).build());
 }
 @Override public boolean onStartJob(JobParameters args){
  worker=new Thread(()->{
   try{android.location.Location loc=Nearby.last(this);if(loc!=null&&System.currentTimeMillis()-loc.getTime()<900000L)Nearby.update(this,loc);else if(Nearby.fresh(getSharedPreferences("student",0)))Nearby.board(this);}catch(Exception ignored){}
   try{StudentData.nextTrains(this);}catch(Exception ignored){getSharedPreferences("student",0).edit().remove("trains_stamp").apply();}
   try{StudentData.schedule(this);if(State.routeFresh(getSharedPreferences("student",0))){try{StudentData.plan(this);WakeAlarm.schedule(this);}catch(Exception e){State.clearPlan(this);}}else State.clearPlan(this);}catch(Exception ignored){State.scheduleError(this);State.clearPlan(this);}
   Widget.refresh(this);jobFinished(args,false);
  });worker.start();return true;
 }
 @Override public boolean onStopJob(JobParameters args){if(worker!=null)worker.interrupt();return true;}
}
