package ua.wifimonitor;
import android.Manifest;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.content.pm.PackageManager;
import android.net.wifi.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
 int bg=0xff101827, panel=0xff1b2739, fg=0xfff1f5f9, muted=0xffa5b4c8, accent=0xff63e6be;
 LinearLayout root, list; TextView status, value, db, name; Meter meter; WifiManager wifi;
 Handler handler=new Handler(); String selected=null; ArrayList<Integer> history=new ArrayList<>(); boolean active=false;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
 TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
 void pad(View v,int n){v.setPadding(dp(n),dp(n),dp(n),dp(n));}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 void add(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(-1,-2));}
 void gap(LinearLayout p,int n){p.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
 public void onCreate(Bundle b){super.onCreate(b);wifi=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
 ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(bg);root=column();pad(root,18);scroll.addView(root);setContentView(scroll);
 add(root,label("Wi-Fi Monitor",28,fg));add(root,label("Сканер беспроводных сетей",14,muted));gap(root,18);
 LinearLayout hero=column();hero.setBackground(shape(panel,22));pad(hero,14);add(root,hero);
 name=label("Выберите сеть ниже",16,muted);name.setGravity(17);add(hero,name);meter=new Meter();hero.addView(meter,new LinearLayout.LayoutParams(-1,dp(145)));
 value=label("—",38,accent);value.setGravity(17);add(hero,value);db=label("Нет данных",16,muted);db.setGravity(17);add(hero,db);gap(root,16);
 status=label("Для поиска сетей нужен доступ к геолокации",14,muted);add(root,status);gap(root,8);
 Button btn=new Button(this);btn.setText("Разрешить / обновить");btn.setTextColor(fg);btn.setBackground(shape(0xff30445b,12));add(root,btn);btn.setOnClickListener(v->{if(!allowed())requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},1);else scan();});
 gap(root,16);add(root,label("Доступные сети",21,fg));gap(root,8);list=column();add(root,list);
 }
 boolean allowed(){return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
 public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(allowed())scan();else status.setText("Разрешите точную геолокацию в настройках приложения.");}
 BroadcastReceiver receiver=new BroadcastReceiver();
 class BroadcastReceiver extends android.content.BroadcastReceiver {public void onReceive(android.content.Context c,android.content.Intent i){if(i.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED,false))show();else status.setText("Новые замеры пока недоступны; показаны последние данные.");}}
 Runnable tick=new Runnable(){public void run(){if(active){scan();handler.postDelayed(this,15000);}}};
 protected void onResume(){super.onResume();active=true;registerReceiver(receiver,new android.content.IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION));handler.post(tick);}
 protected void onPause(){active=false;handler.removeCallbacks(tick);unregisterReceiver(receiver);super.onPause();}
 void scan(){if(!allowed()){status.setText("Разрешите точную геолокацию для сканирования.");return;}try{if(!wifi.isWifiEnabled()){status.setText("Включите Wi-Fi.");return;}android.location.LocationManager lm=(android.location.LocationManager)getSystemService(LOCATION_SERVICE);if(!lm.isLocationEnabled()){status.setText("Включите геолокацию Android.");return;}boolean ok=wifi.startScan();show();if(!ok)status.setText("Android ограничил сканирование. Показаны последние данные.");}catch(SecurityException e){status.setText("Нет разрешения на сканирование.");}}
 int pct(int r){return Math.max(0,Math.min(100,(r+100)*2));}
 int color(int r){return r>=-65?accent:r>=-75?0xffffc66d:0xffff7777;}
 void show(){if(!allowed())return;try{List<ScanResult> results=new ArrayList<>(wifi.getScanResults());results.sort((a,b)->Integer.compare(b.level,a.level));list.removeAllViews();status.setText("Сетей: "+results.size()+" · "+new java.text.SimpleDateFormat("HH:mm:ss",Locale.getDefault()).format(new Date())+" (время проверки)");
 for(ScanResult s:results){String ss=s.SSID==null||s.SSID.isEmpty()?"Скрытая сеть":s.SSID;String id=s.BSSID;LinearLayout item=column();item.setBackground(shape(panel,14));pad(item,12);add(list,item);gap(list,8);TextView title=label(ss+"   ·   "+pct(s.level)+"%",18,color(s.level));add(item,title);add(item,label(s.level+" dBm  ·  "+s.frequency+" МГц",13,muted));add(item,label(id,11,muted));item.setOnClickListener(v->{selected=id;history.clear();show();});
 if(selected==null)selected=id;
 if(id!=null&&id.equals(selected)){name.setText(ss);value.setText(pct(s.level)+"%");value.setTextColor(color(s.level));db.setText(s.level+" dBm");meter.level=pct(s.level);meter.invalidate();}
 }
 boolean found=false;for(ScanResult s:results)if(s.BSSID!=null&&s.BSSID.equals(selected))found=true;
 if(!found){value.setText("—");db.setText("Сеть не найдена");meter.level=0;meter.invalidate();}
 }catch(SecurityException e){status.setText("Нет доступа к результатам.");}}
 class Meter extends View {int level=0;Paint p=new Paint(1);Meter(){super(MainActivity.this);}protected void onDraw(Canvas c){float w=getWidth(),h=getHeight(),r=Math.min(w*.38f,h*.78f),cx=w/2,cy=h*.85f;RectF rect=new RectF(cx-r,cy-r,cx+r,cy+r);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(10));p.setStrokeCap(Paint.Cap.ROUND);p.setColor(0xff304056);c.drawArc(rect,180,180,false,p);p.setColor(accent);if(level>0)c.drawArc(rect,180,180*level/100f,false,p);}}
}
