package com.autostart.brasiliptv;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
public class AppsActivity extends Activity {
    static final String TAG = "BrasilTVApps";
    List<ResolveInfo> apps;
    final Map<ResolveInfo, String> labels = new HashMap<>();
    PackageManager pm;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.apps);
        pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN, null);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        apps = new ArrayList<>(pm.queryIntentActivities(main, 0));
        Intent lb = new Intent(Intent.ACTION_MAIN, null);
        lb.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(lb, 0)) {
            boolean dup = false;
            for (ResolveInfo x : apps) if (x.activityInfo.packageName.equals(r.activityInfo.packageName)) { dup = true; break; }
            if (!dup) apps.add(r);
        }
        String self = getPackageName();
        List<ResolveInfo> keep = new ArrayList<>();
        for (ResolveInfo r : apps) if (!r.activityInfo.packageName.equals(self)) keep.add(r);
        apps = keep;
        for (ResolveInfo r : apps) labels.put(r, r.loadLabel(pm).toString());
        Collections.sort(apps, new Comparator<ResolveInfo>(){
            public int compare(ResolveInfo a, ResolveInfo b){
                return labels.get(a).compareToIgnoreCase(labels.get(b));
            }
        });
        final GridView grid = findViewById(R.id.grid);
        grid.setAdapter(new BaseAdapter(){
            public int getCount(){ return apps.size(); }
            public Object getItem(int p){ return apps.get(p); }
            public long getItemId(int p){ return p; }
            public View getView(int p, View c, ViewGroup parent) {
                if (c == null) c = LayoutInflater.from(AppsActivity.this).inflate(R.layout.app_cell, parent, false);
                ResolveInfo r = apps.get(p);
                ((ImageView)c.findViewById(R.id.icon)).setImageDrawable(r.loadIcon(pm));
                ((TextView)c.findViewById(R.id.label)).setText(labels.get(r));
                final int pos = p;
                c.setOnClickListener(new View.OnClickListener(){
                    public void onClick(View v){ launch(apps.get(pos)); }
                });
                final GridView g = grid;
                c.setOnFocusChangeListener(new View.OnFocusChangeListener(){
                    public void onFocusChange(View v, boolean f){
                        if (!f) return;
                        int gridH = g.getHeight();
                        int itemBottom = v.getBottom();
                        int itemTop = v.getTop();
                        int margin = v.getHeight() / 2;
                        if (itemBottom + margin > gridH) {
                            g.smoothScrollBy(itemBottom + margin - gridH, 200);
                        } else if (itemTop - margin < 0) {
                            g.smoothScrollBy(itemTop - margin, 200);
                        }
                    }
                });
                return c;
            }
        });
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener(){
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                launch(apps.get(pos));
            }
        });
        grid.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (v == null) return;
                int first = grid.getFirstVisiblePosition();
                int last = grid.getLastVisiblePosition();
                int numCols = grid.getNumColumns();
                if (numCols <= 0) numCols = 5;
                int curRow = pos / numCols;
                int firstRow = first / numCols;
                int lastRow = last / numCols;
                int spacing = (int)(16 * getResources().getDisplayMetrics().density);
                int rowH = v.getHeight() + spacing;
                if (curRow >= lastRow) {
                    grid.smoothScrollBy(rowH, 220);
                } else if (curRow <= firstRow && firstRow > 0) {
                    grid.smoothScrollBy(-rowH, 220);
                }
            }
            public void onNothingSelected(AdapterView<?> p) {}
        });
        grid.setSelection(0);
        grid.post(new Runnable(){ public void run(){ grid.requestFocus(); }});
    }
    void launch(ResolveInfo r){
        String pkg = r.activityInfo.packageName;
        Log.i(TAG, "launch " + pkg + " / " + r.activityInfo.name);
        Intent i = pm.getLaunchIntentForPackage(pkg);
        if (i == null) i = pm.getLeanbackLaunchIntentForPackage(pkg);
        if (i == null) {
            i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            i.setClassName(pkg, r.activityInfo.name);
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(i); }
        catch (Exception e) {
            Log.e(TAG, "launch failed", e);
            Toast.makeText(AppsActivity.this, getString(R.string.open_failed, labels.get(r)), Toast.LENGTH_SHORT).show();
        }
    }
}
