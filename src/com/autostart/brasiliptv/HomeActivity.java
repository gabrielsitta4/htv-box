package com.autostart.brasiliptv;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
public class HomeActivity extends Activity {
    TextView clock, date;
    View offline, card;
    Handler h = new Handler();
    BroadcastReceiver timeRx = new BroadcastReceiver(){ public void onReceive(Context c, Intent i){ updateClock(); }};
    ConnectivityManager.NetworkCallback netCb = new ConnectivityManager.NetworkCallback(){
        @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities nc){ h.post(new Runnable(){ public void run(){ updateNetwork(); }}); }
        @Override public void onLost(Network n){ h.post(new Runnable(){ public void run(){ updateNetwork(); }}); }
    };
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.home);
        startForegroundService(new Intent(this, OpenService.class));
        clock = findViewById(R.id.clock);
        date = findViewById(R.id.date);
        offline = findViewById(R.id.offline);
        card = findViewById(R.id.btnBrasilTV);
        card.setClipToOutline(true);
        card.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ openBrasilTV(); }});
        findViewById(R.id.btnApps).setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ openApps(); }});
        findViewById(R.id.btnSettings).setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ openSettings(); }});
        card.requestFocus();
    }
    @Override protected void onResume(){
        super.onResume();
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(timeRx, f);
        updateClock();
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        try { cm.registerDefaultNetworkCallback(netCb); } catch (Exception e) {}
        updateNetwork();
    }
    @Override protected void onPause(){
        super.onPause();
        try { unregisterReceiver(timeRx); } catch (Exception e) {}
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        try { cm.unregisterNetworkCallback(netCb); } catch (Exception e) {}
    }
    @Override protected void onNewIntent(Intent i){
        super.onNewIntent(i);
        card.requestFocus();
    }
    @Override public void onBackPressed(){}
    void updateNetwork(){
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        Network n = cm.getActiveNetwork();
        NetworkCapabilities nc = n == null ? null : cm.getNetworkCapabilities(n);
        boolean online = nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        offline.setVisibility(online ? View.GONE : View.VISIBLE);
    }
    void updateClock(){
        Date n = new Date();
        clock.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(n));
        String d = new SimpleDateFormat(getString(R.string.date_pattern), Locale.getDefault()).format(n).replace("-feira", "");
        date.setText(d.substring(0, 1).toUpperCase() + d.substring(1));
    }
    void openBrasilTV(){
        if (!OpenService.openBrasilTV(this)) Toast.makeText(this, getString(R.string.open_failed, getString(R.string.brasil_tv)), Toast.LENGTH_SHORT).show();
    }
    void openApps(){
        startActivity(new Intent(this, AppsActivity.class));
    }
    void openSettings(){
        try {
            Intent i = new Intent(Settings.ACTION_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {}
    }
}
