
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
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
    private TextView collapsedView;
    private WindowManager.LayoutParams panelParams;

    private LinearLayout teamContainer;
    private TextView statusText;

    private DatabaseReference teamsRef;
    private DatabaseReference publicTeamsRef;
    private ValueEventListener teamListener;

    private final ArrayList<Map<String,Object>> teams =
        new ArrayList<>();

    private int dp(float n) {
        return (int)(n * getResources()
            .getDisplayMetrics().density + .5f);
    }

    private GradientDrawable bg(int color,int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(12));

        if (stroke != 0) {
            d.setStroke(dp(1),stroke);
        }

        return d;
    }

    private TextView text(String s,int size,int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(null,Typeface.BOLD);
        t.setPadding(dp(5),dp(5),dp(5),dp(5));
        return t;
    }

    private Button button(String s,int color) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(11);
        b.setAllCaps(false);
        b.setTypeface(null,Typeface.BOLD);
        b.setTextColor(color == 0xffffc52b
            ? Color.BLACK : Color.WHITE);
        b.setBackground(bg(color,0xffd71935));
        return b;
    }

    private EditText input(String hint,String value) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setText(value);
        e.setHint(hint);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(Color.LTGRAY);
        e.setTextSize(13);
        e.setPadding(dp(9),0,dp(9),0);
        e.setBackground(bg(0xff292b35,0));
        return e;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        if (FirebaseAuth.getInstance().getCurrentUser() == null ||
            !Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }

        String uid = FirebaseAuth.getInstance()
            .getCurrentUser().getUid();

        DatabaseReference root =
            FirebaseDatabase.getInstance(DB_URL).getReference();

        teamsRef = root.child("users")
            .child(uid)
            .child("broadcast")
            .child("teams");

        // PUBLIC SCOREBOARD PATH
        publicTeamsRef = root.child("publicBroadcast")
            .child(uid)
            .child("teams");

        wm = (WindowManager)getSystemService(WINDOW_SERVICE);

        createPanel();
        loadTeams();
    }

    private void createPanel() {

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(1);
        panel.setPadding(dp(7),dp(6),dp(7),dp(6));
        panel.setBackground(bg(0xf015151d,0xffd71935));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text(
            "♛ VEXOIC • 12 TEAM",12,Color.WHITE);

        header.addView(title,
            new LinearLayout.LayoutParams(0,-2,1));

        Button collapse = button("−",0xff414654);
        header.addView(collapse,
            new LinearLayout.LayoutParams(dp(35),dp(35)));

        Button close = button("X",0xffd71935);
        header.addView(close,
            new LinearLayout.LayoutParams(dp(35),dp(35)));

        panel.addView(header);

        statusText = text(
            "Loading teams...",10,0xffffc52b);

        panel.addView(statusText);

        ScrollView scroll = new ScrollView(this);

        teamContainer = new LinearLayout(this);
        teamContainer.setOrientation(1);

        scroll.addView(teamContainer);

        panel.addView(scroll,
            new LinearLayout.LayoutParams(-1,0,1));

        overlay = panel;

        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        int screenHeight =
            getResources().getDisplayMetrics().heightPixels;

        int screenWidth =
            getResources().getDisplayMetrics().widthPixels;

        int panelWidth = Math.min(
            screenWidth - dp(32),
            dp(300)
        );

        int panelHeight = Math.min(
            (int)(screenHeight * 0.60f),
            dp(520)
        );

        panelParams = new WindowManager.LayoutParams(
            panelWidth,
            panelHeight,
            type,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        );

        panelParams.gravity = Gravity.TOP | Gravity.RIGHT;
        panelParams.x = dp(8);
        panelParams.y = dp(65);

        panelParams.softInputMode =
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;

        try {
            wm.addView(overlay,panelParams);
        } catch (Exception e) {
            Toast.makeText(this,
                "Panel open failed: "+e.getMessage(),
                Toast.LENGTH_LONG).show();
            stopSelf();
            return;
        }

        close.setOnClickListener(v -> stopSelf());

        collapse.setOnClickListener(v -> collapsePanel());

        title.setOnTouchListener(new View.OnTouchListener() {
            int startX,startY;
            float touchX,touchY;

            @Override
            public boolean onTouch(View v,MotionEvent event) {

                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    WindowManager.LayoutParams p =
                        (WindowManager.LayoutParams)
                            overlay.getLayoutParams();

                    startX = p.x;
                    startY = p.y;
                    touchX = event.getRawX();
                    touchY = event.getRawY();
                    return true;
                }

                if (event.getAction() == MotionEvent.ACTION_MOVE) {
                    WindowManager.LayoutParams p =
                        (WindowManager.LayoutParams)
                            overlay.getLayoutParams();

                    p.x = startX +
                        (int)(touchX-event.getRawX());

                    p.y = startY +
                        (int)(event.getRawY()-touchY);

                    wm.updateViewLayout(overlay,p);
                    return true;
                }

                return false;
            }
        });
    }

    private void collapsePanel() {
        if (overlay == null || collapsedView != null) return;

        try {
            wm.removeView(overlay);

            collapsedView = new TextView(this);
            collapsedView.setText("V");
            collapsedView.setTextColor(Color.WHITE);
            collapsedView.setTextSize(18);
            collapsedView.setTypeface(null,Typeface.BOLD);
            collapsedView.setGravity(Gravity.CENTER);
            collapsedView.setBackground(
                bg(0xffd71935,0xffffc52b));

            int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

            WindowManager.LayoutParams mini =
                new WindowManager.LayoutParams(
                    dp(48),
                    dp(48),
                    type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                );

            mini.gravity = Gravity.TOP | Gravity.RIGHT;
            mini.x = dp(8);
            mini.y = dp(75);

            wm.addView(collapsedView,mini);

            collapsedView.setOnClickListener(
                v -> expandPanel());

        } catch (Exception e) {
            Toast.makeText(this,
                "Panel minimize failed",
                Toast.LENGTH_SHORT).show();
        }
    }

    private void expandPanel() {
        if (collapsedView == null || overlay == null) return;

        try {
            wm.removeView(collapsedView);
            collapsedView = null;

            wm.addView(overlay,panelParams);

        } catch (Exception e) {
            Toast.makeText(this,
                "Panel restore failed",
                Toast.LENGTH_SHORT).show();
        }
    }

    private void loadTeams() {

        teamListener = new ValueEventListener() {

            @Override
            public void onDataChange(DataSnapshot snapshot) {

                teams.clear();

                for (int i=0;i<12;i++) {

                    DataSnapshot s =
                        snapshot.child(String.valueOf(i));

                    Map<String,Object> team = new HashMap<>();

                    String name =
                        s.child("name").getValue(String.class);

                    String logo =
                        s.child("logo").getValue(String.class);

                    Long kills =
                        s.child("kills").getValue(Long.class);

                    Boolean eliminated =
                        s.child("eliminated").getValue(Boolean.class);

                    team.put("name",
                        name == null ? "TEAM "+(i+1) : name);

                    team.put("logo",logo == null ? "" : logo);

                    team.put("kills",
                        kills == null ? 0 : kills.intValue());

                    team.put("eliminated",
                        eliminated != null && eliminated);

                    teams.add(team);
                }

                renderTeams();
                statusText.setText("12 Teams Loaded");
            }

            @Override
            public void onCancelled(DatabaseError error) {
                statusText.setText(
                    "Database Error: "+error.getMessage());
            }
        };

        teamsRef.addValueEventListener(teamListener);
    }

    private void renderTeams() {

        teamContainer.removeAllViews();

        for (int i=0;i<12;i++) {

            final int index = i;
            Map<String,Object> team = teams.get(i);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(1);
            card.setPadding(dp(7),dp(6),dp(7),dp(6));
            card.setBackground(bg(0xff24242e,0xffffc52b));

            LinearLayout.LayoutParams cp =
                new LinearLayout.LayoutParams(-1,-2);

            cp.setMargins(0,dp(4),0,dp(4));
            teamContainer.addView(card,cp);

            card.addView(text(
                "TEAM "+(i+1),12,0xffffc52b));

            EditText name = input(
                "Team Name",
                String.valueOf(team.get("name"))
            );

            card.addView(name,
                new LinearLayout.LayoutParams(-1,dp(39)));

            EditText logo = input(
                "Team Logo URL",
                String.valueOf(team.get("logo"))
            );

            card.addView(logo,
                new LinearLayout.LayoutParams(-1,dp(39)));

            TextView killsText = text(
                "KILLS: "+team.get("kills"),13,Color.WHITE);

            card.addView(killsText);

            LinearLayout actions = new LinearLayout(this);
            actions.setGravity(Gravity.CENTER_VERTICAL);
            card.addView(actions);

            Button minus = button("−",0xff414654);
            Button plus = button("+ KILL",0xffffc52b);

            Button eliminated = button(
                Boolean.TRUE.equals(team.get("eliminated"))
                    ? "REACTIVATE" : "ELIMINATED",
                0xffd71935
            );

            actions.addView(minus,
                new LinearLayout.LayoutParams(0,dp(38),1));

            actions.addView(plus,
                new LinearLayout.LayoutParams(0,dp(38),1));

            actions.addView(eliminated,
                new LinearLayout.LayoutParams(0,dp(38),1));

            minus.setOnClickListener(v -> {

                int k = ((Number)teams.get(index)
                    .get("kills")).intValue();

                teams.get(index).put("kills",Math.max(0,k-1));

                killsText.setText(
                    "KILLS: "+teams.get(index).get("kills"));
            });

            plus.setOnClickListener(v -> {

                if (Boolean.TRUE.equals(
                    teams.get(index).get("eliminated"))) return;

                int k = ((Number)teams.get(index)
                    .get("kills")).intValue();

                teams.get(index).put("kills",k+1);

                killsText.setText(
                    "KILLS: "+(k+1));
            });

            eliminated.setOnClickListener(v -> {

                boolean old = Boolean.TRUE.equals(
                    teams.get(index).get("eliminated"));

                teams.get(index).put("eliminated",!old);

                eliminated.setText(
                    old ? "ELIMINATED" : "REACTIVATE");
            });

            Button save = button(
                "SAVE TEAM "+(i+1),0xffffc52b);

            card.addView(save,
                new LinearLayout.LayoutParams(-1,dp(38)));

            save.setOnClickListener(v ->
                saveTeam(index,name,logo,save));
        }
    }

    // SAVE TO PRIVATE AND PUBLIC SCOREBOARD
    private void saveTeam(
        int index,
        EditText name,
        EditText logo,
        Button save
    ) {

        Map<String,Object> team = teams.get(index);

        team.put("name",name.getText().toString().trim());
        team.put("logo",logo.getText().toString().trim());

        // Only publish the four scoreboard fields
        Map<String,Object> publicTeam = new HashMap<>();
        publicTeam.put("name",team.get("name"));
        publicTeam.put("logo",team.get("logo"));
        publicTeam.put("kills",team.get("kills"));
        publicTeam.put("eliminated",team.get("eliminated"));

        save.setText("SAVING...");
        save.setEnabled(false);

        teamsRef.child(String.valueOf(index))
            .setValue(publicTeam)
            .addOnSuccessListener(v -> {

                publicTeamsRef.child(String.valueOf(index))
                    .setValue(publicTeam)
                    .addOnSuccessListener(publicResult -> {

                        save.setEnabled(true);
                        save.setText("SAVED ✓");

                        statusText.setText(
                            "TEAM "+(index+1)+" Saved to Scoreboard");

                        Toast.makeText(this,
                            "Team "+(index+1)+" Updated",
                            Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> {

                        save.setEnabled(true);
                        save.setText("PUBLIC SAVE FAILED");

                        statusText.setText(
                            "Public save failed: "+e.getMessage());
                    });
            })
            .addOnFailureListener(e -> {

                save.setEnabled(true);
                save.setText("SAVE FAILED");

                statusText.setText(
                    "Private save failed: "+e.getMessage());
            });
    }

    @Override
    public int onStartCommand(
        Intent intent,int flags,int startId) {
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

        if (wm != null && collapsedView != null) {
            try {
                wm.removeView(collapsedView);
            } catch (Exception ignored) {}
            collapsedView = null;
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
