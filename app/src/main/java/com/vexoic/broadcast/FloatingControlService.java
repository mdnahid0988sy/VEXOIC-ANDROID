
package com.vexoic.broadcast;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class FloatingControlService extends Service {

    private static final String DB_URL =
        "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private WindowManager wm;
    private View overlay;
    private Spinner selector;
    private EditText nameInput, logoInput;
    private TextView killsText, statusText;
    private Button eliminatedButton;
    private DatabaseReference teamsRef;
    private ValueEventListener teamListener;

    private final ArrayList<Map<String,Object>> teams = new ArrayList<>();
    private int selected = 0;

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable background(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(12));
        d.setStroke(dp(1), 0xffd71935);
        return d;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(null, Typeface.BOLD);
        t.setPadding(dp(5), dp(5), dp(5), dp(5));
        return t;
    }

    private Button button(String value, int color) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextSize(11);
        b.setAllCaps(false);
        b.setTextColor(color == 0xffffc52b ? Color.BLACK : Color.WHITE);
        b.setBackground(background(color));
        return b;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            stopSelf();
            return;
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        teamsRef = FirebaseDatabase.getInstance(DB_URL)
            .getReference("users")
            .child(uid)
            .child("broadcast")
            .child("teams");

        wm = (WindowManager)getSystemService(WINDOW_SERVICE);

        createPanel();
        loadTeams();
    }

    private void createPanel() {

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(10), dp(8), dp(10), dp(8));
        panel.setBackground(background(0xee15151d));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("♛ VEXOIC CONTROL", 14, Color.WHITE);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        header.addView(title);

        Button close = button("X", 0xffd71935);
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(40)));
        panel.addView(header);

        selector = new Spinner(this);

        String[] teamNames = new String[12];
        for (int i = 0; i < 12; i++) {
            teamNames[i] = "TEAM " + (i + 1);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            teamNames
        );

        selector.setAdapter(adapter);
        panel.addView(selector, new LinearLayout.LayoutParams(-1, dp(42)));

        nameInput = new EditText(this);
        nameInput.setSingleLine(true);
        nameInput.setTextColor(Color.WHITE);
        nameInput.setHintTextColor(Color.LTGRAY);
        nameInput.setHint("Team Name");
        nameInput.setBackground(background(0xff292b35));
        panel.addView(nameInput, new LinearLayout.LayoutParams(-1, dp(43)));

        logoInput = new EditText(this);
        logoInput.setSingleLine(true);
        logoInput.setTextColor(Color.WHITE);
        logoInput.setHintTextColor(Color.LTGRAY);
        logoInput.setHint("Team Logo URL");
        logoInput.setTextSize(12);
        logoInput.setBackground(background(0xff292b35));
        panel.addView(logoInput, new LinearLayout.LayoutParams(-1, dp(42)));

        LinearLayout killRow = new LinearLayout(this);
        killRow.setOrientation(LinearLayout.HORIZONTAL);
        killRow.setGravity(Gravity.CENTER_VERTICAL);

        Button minus = button("−", 0xff414654);
        killsText = text("KILLS: 0", 15, 0xffffc52b);
        killsText.setGravity(Gravity.CENTER);
        killsText.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1));

        Button plus = button("+ KILL", 0xffffc52b);

        killRow.addView(minus, new LinearLayout.LayoutParams(dp(55), dp(42)));
        killRow.addView(killsText);
        killRow.addView(plus, new LinearLayout.LayoutParams(dp(80), dp(42)));

        panel.addView(killRow);

        eliminatedButton = button("MARK ELIMINATED", 0xffd71935);
        panel.addView(eliminatedButton, new LinearLayout.LayoutParams(-1, dp(42)));

        Button save = button("SAVE & UPDATE", 0xffffc52b);
        panel.addView(save, new LinearLayout.LayoutParams(-1, dp(44)));

        statusText = text("Loading team data...", 10, Color.WHITE);
        panel.addView(statusText);

        overlay = panel;

        int overlayType = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            dp(275),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.RIGHT;
        params.x = dp(10);
        params.y = dp(100);

        try {
            wm.addView(overlay, params);
        } catch (Exception e) {
            Toast.makeText(this, "Panel open failed", Toast.LENGTH_LONG).show();
            stopSelf();
            return;
        }

        close.setOnClickListener(v -> stopSelf());

        selector.setOnItemSelectedListener(
            new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                    selected = pos;
                    showTeam();
                }

                @Override
                public void onNothingSelected(AdapterView<?> p) {}
            }
        );

        minus.setOnClickListener(v -> changeKills(-1));
        plus.setOnClickListener(v -> changeKills(1));

        eliminatedButton.setOnClickListener(v -> {
            Map<String,Object> team = currentTeam();
            if (team == null) return;

            boolean old = Boolean.TRUE.equals(team.get("eliminated"));
            team.put("eliminated", !old);
            showTeam();
        });

        save.setOnClickListener(v -> saveTeam());

        title.setOnTouchListener(new View.OnTouchListener() {
            int startX, startY;
            float touchX, touchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    WindowManager.LayoutParams lp =
                        (WindowManager.LayoutParams)overlay.getLayoutParams();

                    startX = lp.x;
                    startY = lp.y;
                    touchX = event.getRawX();
                    touchY = event.getRawY();
                    return true;
                }

                if (event.getAction() == MotionEvent.ACTION_MOVE) {
                    WindowManager.LayoutParams lp =
                        (WindowManager.LayoutParams)overlay.getLayoutParams();

                    lp.x = startX + (int)(touchX - event.getRawX());
                    lp.y = startY + (int)(event.getRawY() - touchY);

                    wm.updateViewLayout(overlay, lp);
                    return true;
                }

                return false;
            }
        });
    }

    private void loadTeams() {
        teamListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {

                teams.clear();

                for (int i = 0; i < 12; i++) {
                    DataSnapshot s = snapshot.child(String.valueOf(i));

                    Map<String,Object> team = new HashMap<>();

                    String name = s.child("name").getValue(String.class);
                    String logo = s.child("logo").getValue(String.class);
                    Long kills = s.child("kills").getValue(Long.class);
                    Boolean eliminated = s.child("eliminated").getValue(Boolean.class);

                    team.put("name", name == null ? "TEAM " + (i+1) : name);
                    team.put("logo", logo == null ? "" : logo);
                    team.put("kills", kills == null ? 0 : kills.intValue());
                    team.put("eliminated", eliminated != null && eliminated);

                    teams.add(team);
                }

                showTeam();
                statusText.setText("12 Teams Loaded");
            }

            @Override
            public void onCancelled(DatabaseError error) {
                statusText.setText("Database: " + error.getMessage());
            }
        };

        teamsRef.addValueEventListener(teamListener);
    }

    private Map<String,Object> currentTeam() {
        if (selected < 0 || selected >= teams.size()) return null;
        return teams.get(selected);
    }

    private void showTeam() {
        Map<String,Object> team = currentTeam();

        if (team == null || nameInput == null) return;

        nameInput.setText(String.valueOf(team.get("name")));
        logoInput.setText(String.valueOf(team.get("logo")));

        int kills = ((Number)team.get("kills")).intValue();
        boolean eliminated = Boolean.TRUE.equals(team.get("eliminated"));

        killsText.setText("KILLS: " + kills);
        eliminatedButton.setText(
            eliminated ? "REACTIVATE TEAM" : "MARK ELIMINATED"
        );
    }

    private void changeKills(int amount) {
        Map<String,Object> team = currentTeam();
        if (team == null) return;

        int kills = ((Number)team.get("kills")).intValue();
        team.put("kills", Math.max(0, kills + amount));

        showTeam();
    }

    private void saveTeam() {
        Map<String,Object> team = currentTeam();
        if (team == null) return;

        team.put("name", nameInput.getText().toString().trim());
        team.put("logo", logoInput.getText().toString().trim());

        statusText.setText("Saving...");

        teamsRef.child(String.valueOf(selected))
            .setValue(team)
            .addOnSuccessListener(v -> {
                statusText.setText("Saved Successfully!");
                Toast.makeText(this, "Team Updated", Toast.LENGTH_SHORT).show();
            })
            .addOnFailureListener(e -> {
                statusText.setText("Save Failed: " + e.getMessage());
            });
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (teamsRef != null && teamListener != null) {
            teamsRef.removeEventListener(teamListener);
        }

        if (wm != null && overlay != null) {
            try {
                wm.removeView(overlay);
            } catch (Exception ignored) {}
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
