
package com.vexoic.broadcast;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.util.HashMap;
import java.util.Map;

public class FloatingControlService extends Service {

    private static final String ADMIN_UID =
        "m3fZtpCcXibxOwCQK7sgXURSvFz2";

    private static final String DB_URL =
        "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private WindowManager wm;
    private LinearLayout root, rows;
    private ScrollView scroll;
    private boolean expanded = true;

    private DatabaseReference teamsRef;
    private ValueEventListener listener;

    private int dp(int n) {
        return (int)(n * getResources()
            .getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable bg(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(12));
        d.setStroke(dp(1), Color.RED);
        return d;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        if (FirebaseAuth.getInstance().getCurrentUser() == null ||
            !ADMIN_UID.equals(
                FirebaseAuth.getInstance().getCurrentUser().getUid())) {
            stopSelf();
            return;
        }

        wm = (WindowManager)getSystemService(WINDOW_SERVICE);

        teamsRef = FirebaseDatabase.getInstance(DB_URL)
            .getReference("broadcast/state/teams");

        createPanel();
        loadTeams();
    }

    private TextView text(String value) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(Color.WHITE);
        t.setTextSize(13);
        t.setTypeface(null, Typeface.BOLD);
        t.setPadding(dp(5), dp(5), dp(5), dp(5));
        return t;
    }

    private Button btn(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextColor(Color.WHITE);
        b.setTextSize(11);
        b.setAllCaps(false);
        b.setPadding(0, 0, 0, 0);
        b.setBackground(bg(Color.rgb(40, 40, 50)));
        b.setMinWidth(dp(38));
        return b;
    }

    private void createPanel() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(8), dp(8), dp(8), dp(8));
        root.setBackground(bg(Color.rgb(12, 12, 18)));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("♛ VEXOIC");
        top.addView(title,
            new LinearLayout.LayoutParams(0, -2, 1));

        Button hide = btn("−");
        hide.setOnClickListener(v -> {
            expanded = !expanded;
            scroll.setVisibility(
                expanded ? View.VISIBLE : View.GONE);
        });
        top.addView(hide);

        Button close = btn("×");
        close.setOnClickListener(v -> stopSelf());
        top.addView(close);

        root.addView(top);

        scroll = new ScrollView(this);
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(rows);

        root.addView(scroll,
            new LinearLayout.LayoutParams(-1, dp(330)));

        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params =
            new WindowManager.LayoutParams(
                dp(285),
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                WindowManager.LayoutParams.FLAG_SECURE,
                PixelFormat.TRANSLUCENT
            );

        params.gravity = Gravity.TOP | Gravity.RIGHT;
        params.x = dp(8);
        params.y = dp(100);

        try {
            wm.addView(root, params);
        } catch (Exception e) {
            Toast.makeText(this,
                "Overlay permission প্রয়োজন",
                Toast.LENGTH_LONG).show();
            stopSelf();
        }
    }

    private void loadTeams() {
        listener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snap) {
                if (rows == null) return;

                rows.removeAllViews();

                for (int i = 0; i < 12; i++) {
                    final int index = i;

                    DataSnapshot item =
                        snap.child(String.valueOf(i));

                    String name =
                        item.child("name").getValue(String.class);

                    Long k =
                        item.child("kills").getValue(Long.class);

                    Boolean out =
                        item.child("eliminated").getValue(Boolean.class);

                    final int kills = k == null ? 0 : k.intValue();
                    final boolean eliminated =
                        out != null && out;

                    LinearLayout line = new LinearLayout(
                        FloatingControlService.this);

                    line.setGravity(Gravity.CENTER_VERTICAL);
                    line.setPadding(dp(3), dp(3), dp(3), dp(3));
                    line.setBackground(bg(Color.rgb(28, 28, 38)));

                    LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(-1, -2);
                    lp.topMargin = dp(4);
                    rows.addView(line, lp);

                    String teamName = name == null
                        ? "TEAM " + (i + 1) : name;

                    TextView info = text(
                        teamName + "\nKILLS: " + kills +
                        (eliminated ? " • OUT" : ""));

                    line.addView(info,
                        new LinearLayout.LayoutParams(0, -2, 1));

                    Button minus = btn("−");
                    minus.setOnClickListener(v ->
                        update(index, Math.max(0, kills - 1),
                            eliminated));
                    line.addView(minus);

                    Button plus = btn("+");
                    plus.setOnClickListener(v -> {
                        if (!eliminated)
                            update(index, kills + 1, false);
                    });
                    line.addView(plus);

                    Button outBtn = btn(
                        eliminated ? "BACK" : "OUT");

                    outBtn.setOnClickListener(v ->
                        update(index, kills, !eliminated));

                    line.addView(outBtn);
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(
                    FloatingControlService.this,
                    error.getMessage(),
                    Toast.LENGTH_LONG).show();
            }
        };

        teamsRef.addValueEventListener(listener);
    }

    private void update(int index, int kills, boolean out) {
        Map<String, Object> values = new HashMap<>();
        values.put("kills", kills);
        values.put("eliminated", out);

        teamsRef.child(String.valueOf(index))
            .updateChildren(values);
    }

    @Override
    public void onDestroy() {
        if (teamsRef != null && listener != null) {
            teamsRef.removeEventListener(listener);
        }

        if (root != null && wm != null) {
            try {
                wm.removeView(root);
            } catch (Exception ignored) {}
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
