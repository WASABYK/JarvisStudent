package ru.jarvis.student;
import android.app.*;
import android.content.*;
import android.location.*;
import android.os.*;
import android.widget.*;
import android.graphics.Color;
import com.yandex.mapkit.*;
import com.yandex.mapkit.geometry.Point;
import com.yandex.mapkit.map.CameraPosition;
import com.yandex.mapkit.map.MapObjectCollection;
import com.yandex.mapkit.mapview.MapView;
import com.yandex.mapkit.transport.TransportFactory;
import com.yandex.mapkit.transport.masstransit.*;
import java.util.*;

public class TravelMap {
 private static boolean initialized=false;
 private final MainActivity a;
 private final android.content.SharedPreferences prefs;
 private MapView view;
 private AlertDialog dialog;
 private TextView status;
 private PedestrianRouter pedestrian;
 private MasstransitRouter transit;
 private final List<Session> sessions=new ArrayList<>();
 private final List<Session.RouteListener> listeners=new ArrayList<>();
 private boolean active;
 private TimeOptions cityTime(){try{long target=java.time.LocalDateTime.of(java.time.LocalDate.parse(a.val(a.date)),java.time.LocalTime.parse(a.val(a.lesson))).atZone(StudentData.ZONE).minusMinutes(a.num(a.buffer)).toInstant().getEpochSecond();return new TimeOptions(null,target);}catch(Exception e){return new TimeOptions();}}
 private int walk=-1,city=-1;
 public TravelMap(MainActivity a){this.a=a;prefs=a.getSharedPreferences("student",0);}
 static Point point(double[] v){return new Point(v[0],v[1]);}
 public void open(){
  String mapKey=prefs.getString("mapkey",""), geo=prefs.getString("geokey","");
  if(mapKey.trim().isEmpty()){Toast.makeText(a,"Сохрани ключ MapKit в настройках",1).show();return;}
  if(a.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=0&&a.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=0){a.requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},7);return;}
  try{
   if(!initialized){MapKitFactory.setApiKey(mapKey.trim());MapKitFactory.initialize(a);initialized=true;}
   view=new MapView(a);status=new TextView(a);status.setTextColor(Color.WHITE);status.setPadding(20,18,20,18);status.setText("Получаем геопозицию и строим маршруты…");
   LinearLayout panel=new LinearLayout(a);panel.setOrientation(1);panel.setBackgroundColor(0xff141e2b);panel.addView(status);panel.addView(view,new LinearLayout.LayoutParams(-1,a.dp(420)));
   dialog=new AlertDialog.Builder(a).setTitle("МЦД-2 · путь до университета").setView(panel).setPositiveButton("Закрыть",null).create();
   dialog.setOnDismissListener(d->stop());dialog.show();MapKitFactory.getInstance().onStart();view.onStart();active=true;view.getMapWindow().getMap().setNightModeEnabled(true);
   view.getMapWindow().getMap().move(new CameraPosition(new Point(55.80,37.57),12f,0f,0f));
   pedestrian=TransportFactory.getInstance().createPedestrianRouter();transit=TransportFactory.getInstance().createMasstransitRouter();
   LocationManager lm=(LocationManager)a.getSystemService(Context.LOCATION_SERVICE);Location loc=null;
   for(String provider:lm.getProviders(true)){Location v=lm.getLastKnownLocation(provider);if(v!=null&&(loc==null||v.getTime()>loc.getTime()))loc=v;}
   final Location last=loc;
   if(last==null||System.currentTimeMillis()-last.getTime()>120000){
    String provider=lm.isProviderEnabled(LocationManager.GPS_PROVIDER)&&a.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==0?LocationManager.GPS_PROVIDER:LocationManager.NETWORK_PROVIDER;
    if(android.os.Build.VERSION.SDK_INT>=30&&lm.isProviderEnabled(provider)){
     lm.getCurrentLocation(provider,null,a.getMainExecutor(),l->resolve(geo,l==null?last:l));
    }else resolve(geo,last);
   }else resolve(geo,last);
  }catch(Exception e){if(status!=null)status.setText("MapKit недоступен: проверь ключ и тариф");else Toast.makeText(a,"Не удалось открыть карту",1).show();}
 }
 private void resolve(String geo,Location loc){
  if(!active)return;
  new java.lang.Thread(()->{try{
   Point station=new Point(55.8155,37.5264);
   Point exit=new Point(55.807903,37.578220);
   String address=prefs.getString("campus","Москва, улица Образцова, 9 стр 9");
   Point target;
   if(address.equals("Москва, улица Образцова, 9 стр 9"))target=new Point(55.788066,37.605997);
   else target=point(StudentData.geocode(geo,address));
   final Point uni=target;
   a.runOnUiThread(()->{
    if(!active)return;
    view.getMapWindow().getMap().move(new CameraPosition(station,13f,0f,0f));
    if(loc!=null){Point origin=new Point(loc.getLatitude(),loc.getLongitude());request(origin,station,true);}
    else status.setText("GPS не получен. Показываем маршрут от Дмитровской.");
    request(exit,uni,false);
   });
  }catch(Exception e){a.runOnUiThread(()->{if(active)status.setText("Не удалось определить изменённый адрес корпуса: "+e.getClass().getSimpleName());});}}).start();
 }
 private void request(Point start,Point end,boolean foot){
  List<RequestPoint> points=Arrays.asList(new RequestPoint(start,RequestPointType.WAYPOINT,null,null,null),new RequestPoint(end,RequestPointType.WAYPOINT,null,null,null));
  Session.RouteListener listener=new Session.RouteListener(){
   public void onMasstransitRoutes(List<Route> routes){
    if(!active)return;if(routes.isEmpty()){status.setText("Сервис не нашёл маршрут");return;}
    Route route=routes.get(0);MapObjectCollection objects=view.getMapWindow().getMap().getMapObjects();
    com.yandex.mapkit.map.PolylineMapObject line=objects.addPolyline(route.getGeometry());
    line.setStrokeColor(foot?0xff61dfff:0xff59de96);line.setStrokeWidth(5f);
    try{
     int mins=(int)Math.ceil(route.getMetadata().getWeight().getTime().getValue()/60d);
     if(foot){walk=mins;prefs.edit().putString("walk",String.valueOf(mins)).apply();a.walk.setText(String.valueOf(mins));}else{city=mins;prefs.edit().putString("city",String.valueOf(mins)).apply();a.city.setText(String.valueOf(mins));}
     status.setText("До станции: "+(walk<0?"—":walk+" мин")+"   ·   До вуза: "+(city<0?"—":city+" мин"));
     if(walk>=0&&city>=0){prefs.edit().putBoolean("route_measured",true).putLong("route_stamp",System.currentTimeMillis()).apply();a.calculate();}
    }catch(Exception e){status.setText("Маршрут построен; время недоступно");}
   }
   public void onMasstransitRoutesError(com.yandex.runtime.Error error){if(active)status.setText((foot?"Пеший":"Городской")+" маршрут: "+error.getClass().getSimpleName()+" · проверь сеть и доступ MapKit.");}
  };
  listeners.add(listener);
  try{Session session=foot?pedestrian.requestRoutes(points,new TimeOptions(),new RouteOptions(new FitnessOptions(false,false)),listener):transit.requestRoutes(points,new TransitOptions(0,cityTime()),new RouteOptions(new FitnessOptions(false,false)),listener);sessions.add(session);}
  catch(Exception e){status.setText("Маршрутизация недоступна на текущем тарифе");}
 }
 public void stop(){if(!active)return;active=false;for(Session s:sessions)try{s.cancel();}catch(Exception ignored){}sessions.clear();listeners.clear();view.onStop();MapKitFactory.getInstance().onStop();}
}
