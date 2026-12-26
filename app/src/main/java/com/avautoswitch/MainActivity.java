package com.avautoswitch;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 设置页：选择「AV 信号结束后 / 开机无 AV 时」打开哪个应用。 */
public class MainActivity extends Activity {
    static final String PREFS = "cfg";
    static final String KEY_PKG = "target_pkg";
    static final String KEY_CLS = "target_cls";

    private static class Entry {
        String label;
        String pkg;
        String cls;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        final String curPkg = sp.getString(KEY_PKG, WatchService.DEFAULT_FALLBACK_PKG);

        TextView title = new TextView(this);
        title.setText("选择「AV 结束后」打开的应用（当前：" + curPkg + "）");
        title.setTextSize(18);
        title.setPadding(60, 40, 60, 20);

        final List<Entry> entries = new ArrayList<>();
        load(entries, Intent.CATEGORY_LAUNCHER);
        load(entries, Intent.CATEGORY_LEANBACK_LAUNCHER);
        load(entries, Intent.CATEGORY_HOME);

        Map<String, Entry> uniq = new LinkedHashMap<>();
        for (Entry e : entries) {
            if (!uniq.containsKey(e.pkg)) uniq.put(e.pkg, e);
        }
        entries.clear();
        entries.addAll(uniq.values());
        Collections.sort(entries, new Comparator<Entry>() {
            @Override
            public int compare(Entry a, Entry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });

        final ListView list = new ListView(this);
        ArrayAdapter<Entry> adapter = new ArrayAdapter<Entry>(this,
                android.R.layout.simple_list_item_1, entries) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                Entry e = entries.get(position);
                tv.setText(e.label + "  ·  " + e.pkg + (e.pkg.equals(curPkg) ? "  [当前]" : ""));
                tv.setTextSize(16);
                tv.setPadding(60, 30, 60, 30);
                return tv;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int pos, long id) {
                Entry e = entries.get(pos);
                SharedPreferences.Editor ed = sp.edit();
                ed.putString(KEY_PKG, e.pkg);
                ed.putString(KEY_CLS, e.cls);
                ed.apply();
                Toast.makeText(MainActivity.this, "已选择：" + e.label, Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(title);
        root.addView(list, new LinearLayout.LayoutParams(-1, -1));
        setContentView(root);

        try {
            startService(new Intent(this, WatchService.class));
        } catch (Throwable ignored) {
        }
    }

    private void load(List<Entry> out, String category) {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(category);
        List<ResolveInfo> ris = getPackageManager().queryIntentActivities(intent, 0);
        if (ris == null) return;
        for (ResolveInfo ri : ris) {
            Entry e = new Entry();
            e.label = ri.loadLabel(getPackageManager()).toString();
            e.pkg = ri.activityInfo.packageName;
            e.cls = ri.activityInfo.name;
            if (!e.pkg.equals(getPackageName())) {
                out.add(e);
            }
        }
    }
}
