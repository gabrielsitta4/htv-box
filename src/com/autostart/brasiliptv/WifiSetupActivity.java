package com.autostart.brasiliptv;
import android.app.Activity;
import android.content.Context;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.util.Log;
public class WifiSetupActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String ssid = getIntent().getStringExtra("ssid");
        String psk = getIntent().getStringExtra("psk");
        if (ssid != null && psk != null) {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            WifiConfiguration c = new WifiConfiguration();
            c.SSID = "\"" + ssid + "\"";
            c.preSharedKey = "\"" + psk + "\"";
            c.hiddenSSID = true;
            c.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_PSK);
            int id = wm.addNetwork(c);
            boolean enabled = id != -1 && wm.enableNetwork(id, true);
            Log.i("BrasilTVHome", "wifi setup " + ssid + " id=" + id + " enabled=" + enabled);
        }
        finish();
    }
}
