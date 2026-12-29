package com.vexoic.broadcast;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.util.*;

public class FloatingControlService extends Service {

    private static final String ADMIN_UID = "m3fZtpCcXibxOwCQK7sgXURSvFz2";
    private static final String DB_URL =
        "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private static final String CHANNEL = "vexoic_floating";
    private static final int NOTIFICATION_ID = 2001;

    private WindowManager wm;
    private View overlay;
    private ImageView collapsedView;
    private TextView statusText;
    private WindowManager.LayoutParams panelParams;
    private LinearLayout teamContainer;

    private DatabaseReference root, teamsRef, screenModeRef;
    private ValueEventListener teamListener;

    private final ArrayList<Map<String,Object>> teams = new ArrayList<>();

    private int dp(float n) {
        return (int)(n * getResources().getDisplayMetrics().density + .5f);
    }

    private GradientDrawable bg(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(12));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(null, Typeface.BOLD);
        t.setPadding(dp(5),dp(5),dp(5),dp(5));
        return t;
    }

    private Button button(String s, int color) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(11);
        b.setAllCaps(false);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(color == 0xffffc52b ? Color.BLACK : Color.WHITE);
        b.setBackground(bg(color,0xffd71935));
        return b;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        createNotificationChannel();

        Notification notification = new Notification.Builder(this, CHANNEL)
            .setContentTitle("VEXOIC Floating Control")
            .setContentText("Broadcast panel is running")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build();

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        if (!isAdmin() || !Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }

        root = FirebaseDatabase.getInstance(DB_URL).getReference();

        teamsRef = root.child("users").child(ADMIN_UID)
            .child("broadcast").child("teams");

        screenModeRef = root.child("publicBroadcast")
            .child(ADMIN_UID).child("screenMode");

        wm = (WindowManager)getSystemService(WINDOW_SERVICE);

        createPanel();
        loadTeams();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL,
                "VEXOIC Floating Panel",
                NotificationManager.IMPORTANCE_LOW
            );

            channel.setDescription("VEXOIC controller service");
            channel.setShowBadge(false);

            NotificationManager manager =
                getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void createPanel() {

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(1);
        panel.setPadding(dp(7),dp(6),dp(7),dp(6));
        panel.setBackground(bg(0xf015151d,0xffd71935));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("♛ VEXOIC • LIVE CONTROL",12,Color.WHITE);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));

        Button collapse = button("−",0xff414654);
        header.addView(collapse,new LinearLayout.LayoutParams(dp(35),dp(35)));

        Button close = button("X",0xffd71935);
        header.addView(close,new LinearLayout.LayoutParams(dp(35),dp(35)));

        panel.addView(header);

        statusText = text("CONNECTING...",10,0xffffc52b);
        panel.addView(statusText);

        Button casterDesk = button("CASTER DESK",0xffd71935);
        panel.addView(casterDesk,new LinearLayout.LayoutParams(-1,dp(42)));

        casterDesk.setOnClickListener(v -> setLiveScreenMode("CASTER"));

        Button backMatch = button("BACK TO MATCH",0xffffc52b);
        panel.addView(backMatch,new LinearLayout.LayoutParams(-1,dp(42)));

        backMatch.setOnClickListener(v -> {
            setLiveScreenMode("MATCH");
            openFreeFire();
        });

        TextView section = text("12 TEAM ELIMINATION CONTROL",
            12,0xffffc52b);
        section.setGravity(Gravity.CENTER);
        panel.addView(section);

        ScrollView scroll = new ScrollView(this);

        teamContainer = new LinearLayout(this);
        teamContainer.setOrientation(1);
        scroll.addView(teamContainer);

        panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        overlay = panel;

        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;

        int w = Math.min(sw-dp(32),dp(300));
        int h = Math.min((int)(sh*.72f),dp(650));

        panelParams = new WindowManager.LayoutParams(
            w,h,
            overlayType(),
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
                    startX = panelParams.x;
                    startY = panelParams.y;
                    touchX = event.getRawX();
                    touchY = event.getRawY();
                    return true;
                }

                if (event.getAction() == MotionEvent.ACTION_MOVE) {
                    panelParams.x =
                        startX + (int)(touchX-event.getRawX());

                    panelParams.y =
                        startY + (int)(event.getRawY()-touchY);

                    wm.updateViewLayout(overlay,panelParams);
                    return true;
                }

                return event.getAction() == MotionEvent.ACTION_UP;
            }
        });
    }

    private boolean isAdmin() {
        return FirebaseAuth.getInstance().getCurrentUser() != null &&
            ADMIN_UID.equals(
                FirebaseAuth.getInstance().getCurrentUser().getUid()
            );
    }

    private void setLiveScreenMode(String mode) {
        if (screenModeRef == null) return;

        screenModeRef.setValue(mode)
            .addOnSuccessListener(v -> {
                statusText.setText(mode+" LIVE");
                Toast.makeText(this,mode+" LIVE",
                    Toast.LENGTH_SHORT).show();
            })
            .addOnFailureListener(e ->
                statusText.setText("SCENE CHANGE FAILED"));
    }

    private void openFreeFire() {
        try {
            Intent launch = getPackageManager()
                .getLaunchIntentForPackage("com.dts.freefireth");

            if (launch == null) {
                Toast.makeText(this,
                    "Free Fire ইনস্টল পাওয়া যায়নি",
                    Toast.LENGTH_SHORT).show();
                return;
            }

            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);

        } catch (Exception e) {
            Toast.makeText(this,"Free Fire চালু হয়নি",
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

                    Map<String,Object> t = new HashMap<>();

                    String name = s.child("name")
                        .getValue(String.class);

                    Boolean eliminated = s.child("eliminated")
                        .getValue(Boolean.class);

                    t.put("name",name == null ? "" : name);
                    t.put("eliminated",
                        eliminated != null && eliminated);

                    teams.add(t);
                }

                renderTeams();

                if (statusText != null) {
                    statusText.setText("12 TEAMS CONNECTED");
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                if (statusText != null) {
                    statusText.setText("DATABASE ERROR");
                }
            }
        };

        teamsRef.addValueEventListener(teamListener);
    }

    private void renderTeams() {
        if (teamContainer == null) return;

        teamContainer.removeAllViews();

        for (int i=0;i<12;i++) {
            final int index = i;

            Map<String,Object> team = teams.get(i);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(0);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(8),dp(7),dp(8),dp(7));
            card.setBackground(bg(0xff24242e,0xff555565));

            LinearLayout.LayoutParams cp =
                new LinearLayout.LayoutParams(-1,dp(58));

            cp.setMargins(0,dp(4),0,dp(4));
            teamContainer.addView(card,cp);

            String name = String.valueOf(team.get("name"));

            if (name.trim().isEmpty()) {
                name = "TEAM "+(i+1);
            }

            TextView teamName = text(
                String.format(Locale.US,"%02d  %s",i+1,name),
                12,Color.WHITE
            );

            card.addView(teamName,
                new LinearLayout.LayoutParams(0,-2,1));

            boolean isOut =
                Boolean.TRUE.equals(team.get("eliminated"));

            Button action = button(
                isOut ? "REACTIVATE" : "ELIMINATE",
                isOut ? 0xff087b48 : 0xffd71935
            );

            card.addView(action,
                new LinearLayout.LayoutParams(dp(112),dp(42)));

            action.setOnClickListener(v -> {
                boolean newState =
                    !Boolean.TRUE.equals(
                        teams.get(index).get("eliminated")
                    );

                action.setEnabled(false);
                action.setText("SAVING...");

                saveElimination(index,newState,action);
            });
        }
    }

    private void saveElimination(
        int index, boolean eliminated, Button action
    ) {
        if (!isAdmin() || root == null) return;

        Map<String,Object> updates = new HashMap<>();

        String privatePath =
            "users/"+ADMIN_UID+"/broadcast/teams/"+index+"/eliminated";

        String publicPath =
            "publicBroadcast/"+ADMIN_UID+"/teams/"+index+"/eliminated";

        updates.put(privatePath,eliminated);
        updates.put(publicPath,eliminated);

        root.updateChildren(updates)
            .addOnSuccessListener(v -> {
                teams.get(index).put("eliminated",eliminated);

                action.setEnabled(true);
                action.setText(
                    eliminated ? "REACTIVATE" : "ELIMINATE"
                );

                action.setBackground(bg(
                    eliminated ? 0xff087b48 : 0xffd71935,
                    0xffd71935
                ));

                statusText.setText(
                    "TEAM "+(index+1)+
                    (eliminated ? " ELIMINATED" : " REACTIVATED")
                );
            })
            .addOnFailureListener(e -> {
                action.setEnabled(true);
                action.setText("RETRY");

                statusText.setText("SAVE FAILED");
            });
    }

    private void collapsePanel() {
        if (overlay == null || collapsedView != null) return;

        try {
            wm.removeView(overlay);

            collapsedView = new ImageView(this);
            collapsedView.setImageDrawable(
                getPackageManager().getApplicationIcon(getPackageName())
            );

            collapsedView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            collapsedView.setPadding(dp(7),dp(7),dp(7),dp(7));
            collapsedView.setBackground(bg(0xffd71935,0xffffc52b));

            WindowManager.LayoutParams p =
                new WindowManager.LayoutParams(
                    dp(48),dp(48),
                    overlayType(),
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                );

            p.gravity = Gravity.TOP | Gravity.RIGHT;
            p.x = dp(8);
            p.y = dp(75);

            wm.addView(collapsedView,p);

            collapsedView.setOnClickListener(v -> expandPanel());

        } catch (Exception e) {
            Toast.makeText(this,"Minimize failed",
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
            Toast.makeText(this,"Restore failed",
                Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public int onStartCommand(Intent intent,int flags,int startId) {
        return START_STICKY;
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
        }

        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
