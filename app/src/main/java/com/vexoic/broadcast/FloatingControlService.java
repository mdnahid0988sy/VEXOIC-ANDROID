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

    private GradientDrawable bg(int color,int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(12));
        if (stroke != 0) d.setStroke(dp(1),stroke);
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
        b.setTextColor(color == 0xffffc52b ? Color.BLACK : Color.WHITE);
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
        createNotificationChannel();

        Notification notification = new Notification.Builder(this,CHANNEL)
            .setContentTitle("VEXOIC Floating Control")
            .setContentText("Broadcast panel is running")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build();

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID,notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID,notification);
        }

        if (!isAdmin() || !Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }

        root = FirebaseDatabase.getInstance(DB_URL).getReference();

        teamsRef = root.child("users").child(ADMIN_UID)
            .child("broadcast").child("teams");

        DatabaseReference publicRef =
            root.child("publicBroadcast").child(ADMIN_UID);

        screenModeRef = publicRef.child("screenMode");

        wm = (WindowManager)getSystemService(WINDOW_SERVICE);

        createPanel();
        loadTeams();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL,"VEXOIC Floating Panel",
                NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("VEXOIC controller service");
            channel.setShowBadge(false);

            NotificationManager manager =
                getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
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

        TextView title = text("♛ VEXOIC • 12 TEAM",12,Color.WHITE);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));

        Button collapse = button("−",0xff414654);
        header.addView(collapse,new LinearLayout.LayoutParams(dp(35),dp(35)));

        Button close = button("X",0xffd71935);
        header.addView(close,new LinearLayout.LayoutParams(dp(35),dp(35)));
        panel.addView(header);

        statusText = text("Loading teams...",10,0xffffc52b);
        panel.addView(statusText);

        Button casterDesk = button("CASTER DESK",0xffd71935);
        panel.addView(casterDesk,new LinearLayout.LayoutParams(-1,dp(40)));
        casterDesk.setOnClickListener(v -> setLiveScreenMode("CASTER"));

        Button backMatch = button("BACK TO MATCH",0xffffc52b);
        panel.addView(backMatch,new LinearLayout.LayoutParams(-1,dp(40)));
        backMatch.setOnClickListener(v -> {
            setLiveScreenMode("MATCH");
            openFreeFire();
        });

        Button resetMatch = button("END MATCH / RESET",0xffd71935);
        panel.addView(resetMatch,new LinearLayout.LayoutParams(-1,dp(40)));
        resetMatch.setOnClickListener(v -> confirmAction(false));

        Button clearTournament = button("END TOURNAMENT / CLEAR ALL",0xff414654);
        panel.addView(clearTournament,new LinearLayout.LayoutParams(-1,dp(40)));
        clearTournament.setOnClickListener(v -> confirmAction(true));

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
            w,h,overlayType(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT);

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

            public boolean onTouch(View v,MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    startX = panelParams.x;
                    startY = panelParams.y;
                    touchX = event.getRawX();
                    touchY = event.getRawY();
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_MOVE) {
                    panelParams.x = startX + (int)(touchX-event.getRawX());
                    panelParams.y = startY + (int)(event.getRawY()-touchY);
                    wm.updateViewLayout(overlay,panelParams);
                    return true;
                }
                return false;
            }
        });
    }

    private boolean isAdmin() {
        return FirebaseAuth.getInstance().getCurrentUser() != null &&
            ADMIN_UID.equals(
                FirebaseAuth.getInstance().getCurrentUser().getUid());
    }

    private void confirmAction(boolean clearAll) {
        if (!isAdmin()) return;

        String title = clearAll ? "END TOURNAMENT?" : "END MATCH?";
        String message = clearAll
            ? "সব টিমের Name, Logo, Kill ও Player Data মুছে যাবে।"
            : "সব টিমের Kill ও Elimination রিসেট হবে। Player Name থাকবে।";

        new AlertDialog.Builder(
            new android.view.ContextThemeWrapper(
                this,android.R.style.Theme_Material_Dialog_Alert))
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("CANCEL",(d,w) -> d.dismiss())
            .setPositiveButton("CONFIRM",(d,w) -> updateAllTeams(clearAll))
            .show();
    }

    private void updateAllTeams(boolean clearAll) {
        if (!isAdmin() || root == null) return;

        Map<String,Object> updates = new HashMap<>();

        for (int i=0;i<12;i++) {
            String privatePath =
                "users/"+ADMIN_UID+"/broadcast/teams/"+i+"/";
            String publicPath =
                "publicBroadcast/"+ADMIN_UID+"/teams/"+i+"/";

            updates.put(privatePath+"kills",0);
            updates.put(privatePath+"eliminated",false);
            updates.put(publicPath+"kills",0);
            updates.put(publicPath+"eliminated",false);

            if (clearAll) {
                updates.put(privatePath+"name","");
                updates.put(privatePath+"logo","");
                updates.put(privatePath+"players",new ArrayList<>());
                updates.put(publicPath+"name","");
                updates.put(publicPath+"logo","");
                updates.put(publicPath+"players",new ArrayList<>());
            }
        }

        if (clearAll) {
            updates.put("publicBroadcast/"+ADMIN_UID+"/matchInfo/squad",
                new ArrayList<>());
        }

        root.updateChildren(updates)
            .addOnSuccessListener(v -> {
                statusText.setText(clearAll
                    ? "TOURNAMENT CLEARED" : "MATCH RESET SUCCESSFUL");
                Toast.makeText(this,"Saved successfully",Toast.LENGTH_SHORT).show();
            })
            .addOnFailureListener(e ->
                statusText.setText("FAILED: "+e.getMessage()));
    }

    private void setLiveScreenMode(String mode) {
        if (screenModeRef == null) return;

        screenModeRef.setValue(mode)
            .addOnSuccessListener(v -> {
                statusText.setText(mode+" LIVE");
                Toast.makeText(this,mode+" LIVE",Toast.LENGTH_SHORT).show();
            })
            .addOnFailureListener(e ->
                statusText.setText("SCENE CHANGE FAILED"));
    }

    private void openFreeFire() {
        try {
            Intent launch = getPackageManager()
                .getLaunchIntentForPackage("com.dts.freefireth");

            if (launch == null) {
                Toast.makeText(this,"Free Fire ইনস্টল পাওয়া যায়নি",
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

    private void collapsePanel() {
        if (overlay == null || collapsedView != null) return;

        try {
            wm.removeView(overlay);

            collapsedView = new ImageView(this);
            collapsedView.setImageDrawable(
                getPackageManager().getApplicationIcon(getPackageName()));
            collapsedView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            collapsedView.setPadding(dp(7),dp(7),dp(7),dp(7));
            collapsedView.setBackground(bg(0xffd71935,0xffffc52b));

            WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                dp(48),dp(48),overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);

            p.gravity = Gravity.TOP | Gravity.RIGHT;
            p.x = dp(8);
            p.y = dp(75);

            wm.addView(collapsedView,p);
            collapsedView.setOnClickListener(v -> expandPanel());

        } catch (Exception e) {
            Toast.makeText(this,"Minimize failed",Toast.LENGTH_SHORT).show();
        }
    }

    private void expandPanel() {
        if (collapsedView == null || overlay == null) return;

        try {
            wm.removeView(collapsedView);
            collapsedView = null;
            wm.addView(overlay,panelParams);
        } catch (Exception e) {
            Toast.makeText(this,"Restore failed",Toast.LENGTH_SHORT).show();
        }
    }

    private void loadTeams() {
        teamListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                teams.clear();

                for (int i=0;i<12;i++) {
                    DataSnapshot s = snapshot.child(String.valueOf(i));
                    Map<String,Object> t = new HashMap<>();

                    String name = s.child("name").getValue(String.class);
                    String logo = s.child("logo").getValue(String.class);
                    Long kills = s.child("kills").getValue(Long.class);
                    Boolean eliminated =
                        s.child("eliminated").getValue(Boolean.class);

                    t.put("name",name == null ? "" : name);
                    t.put("logo",logo == null ? "" : logo);
                    t.put("kills",kills == null ? 0 : kills.intValue());
                    t.put("eliminated",eliminated != null && eliminated);

                    ArrayList<Map<String,Object>> players = new ArrayList<>();

                    for (int p=0;p<4;p++) {
                        DataSnapshot ps = s.child("players").child(String.valueOf(p));
                        Map<String,Object> player = new HashMap<>();

                        player.put("name",value(ps,"name",""));
                        player.put("hp",value(ps,"hp","200"));
                        player.put("elim",value(ps,"elim","0"));
                        player.put("role",value(ps,"role","PLAYER"));
                        players.add(player);
                    }

                    t.put("players",players);
                    teams.add(t);
                }

                renderTeams();
                if (statusText != null) statusText.setText("12 Teams Loaded");
            }

            @Override
            public void onCancelled(DatabaseError e) {
                if (statusText != null) statusText.setText("Database Error");
            }
        };

        teamsRef.addValueEventListener(teamListener);
    }

    private String value(DataSnapshot s,String key,String fallback) {
        String v = s.child(key).getValue(String.class);
        return v == null ? fallback : v;
    }

    private void renderTeams() {
        if (teamContainer == null) return;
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

            String teamName = String.valueOf(team.get("name"));
            if (teamName.trim().isEmpty()) teamName = "TEAM "+(i+1);

            card.addView(text(teamName,12,0xffffc52b));

            EditText name = input("Team Name",String.valueOf(team.get("name")));
            card.addView(name,new LinearLayout.LayoutParams(-1,dp(39)));

            EditText logo = input("Team Logo URL",String.valueOf(team.get("logo")));
            card.addView(logo,new LinearLayout.LayoutParams(-1,dp(39)));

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
                    ? "REACTIVATE" : "ELIMINATED",0xffd71935);

            actions.addView(minus,new LinearLayout.LayoutParams(0,dp(38),1));
            actions.addView(plus,new LinearLayout.LayoutParams(0,dp(38),1));
            actions.addView(eliminated,new LinearLayout.LayoutParams(0,dp(38),1));

            minus.setOnClickListener(v -> {
                int k = ((Number)teams.get(index).get("kills")).intValue();
                k = Math.max(0,k-1);
                teams.get(index).put("kills",k);
                killsText.setText("KILLS: "+k);
                saveTeamStats(index);
            });

            plus.setOnClickListener(v -> {
                if (Boolean.TRUE.equals(teams.get(index).get("eliminated"))) return;
                int k = ((Number)teams.get(index).get("kills")).intValue()+1;
                teams.get(index).put("kills",k);
                killsText.setText("KILLS: "+k);
                saveTeamStats(index);
            });

            eliminated.setOnClickListener(v -> {
                boolean now = !Boolean.TRUE.equals(
                    teams.get(index).get("eliminated"));
                teams.get(index).put("eliminated",now);
                eliminated.setText(now ? "REACTIVATE" : "ELIMINATED");
                saveTeamStats(index);
            });

            card.addView(text("PLAYER DETAILS",11,0xffffc52b));

            ArrayList<Map<String,Object>> players =
                (ArrayList<Map<String,Object>>)team.get("players");

            ArrayList<EditText> playerNames = new ArrayList<>();
            ArrayList<EditText> playerHPs = new ArrayList<>();
            ArrayList<EditText> playerElims = new ArrayList<>();
            ArrayList<Spinner> playerRoles = new ArrayList<>();

            String[] roles = {"RUSHER","SNIPER","SUPPORTER","IGL","PLAYER"};

            for (int p=0;p<4;p++) {
                Map<String,Object> player = players.get(p);

                card.addView(text("PLAYER "+(p+1),10,Color.WHITE));

                EditText pn = input("Player Name",
                    String.valueOf(player.get("name")));
                EditText hp = input("HP (0-200)",
                    String.valueOf(player.get("hp")));
                EditText elim = input("Elim",
                    String.valueOf(player.get("elim")));

                hp.setInputType(2);
                elim.setInputType(2);

                card.addView(pn,new LinearLayout.LayoutParams(-1,dp(38)));

                LinearLayout stats = new LinearLayout(this);
                stats.setOrientation(0);

                stats.addView(hp,new LinearLayout.LayoutParams(0,dp(38),1));
                stats.addView(elim,new LinearLayout.LayoutParams(0,dp(38),1));
                card.addView(stats);

                Spinner role = new Spinner(this);
                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    this,android.R.layout.simple_spinner_item,roles);
                adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item);
                role.setAdapter(adapter);

                String savedRole = String.valueOf(player.get("role"));
                int selected = 4;
                for (int r=0;r<roles.length;r++) {
                    if (roles[r].equalsIgnoreCase(savedRole)) selected = r;
                }
                role.setSelection(selected);
                card.addView(role);

                playerNames.add(pn);
                playerHPs.add(hp);
                playerElims.add(elim);
                playerRoles.add(role);

                final int playerIndex = p;
                Button active = button("SET PLAYER "+(p+1)+" ACTIVE",0xffd71935);
                card.addView(active,new LinearLayout.LayoutParams(-1,dp(36)));

                active.setOnClickListener(v -> {
                    String playerName = pn.getText().toString().trim();
                    if (playerName.isEmpty()) {
                        Toast.makeText(this,"আগে Player Name লিখুন",
                            Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String,Object> activePlayer = new HashMap<>();
                    activePlayer.put("name",playerName);
                    activePlayer.put("hp",readNumber(hp.getText().toString(),0));
                    activePlayer.put("maxHp",200);
                    activePlayer.put("elim",readNumber(elim.getText().toString(),0));
                    activePlayer.put("role",String.valueOf(role.getSelectedItem()));

                    ArrayList<Map<String,Object>> squad = new ArrayList<>();
                    squad.add(activePlayer);

                    root.child("publicBroadcast").child(ADMIN_UID)
                        .child("matchInfo").child("squad")
                        .setValue(squad);

                    Toast.makeText(this,"ACTIVE PLAYER SET",Toast.LENGTH_SHORT).show();
                });
            }

            Button save = button("SAVE TEAM "+(i+1),0xffffc52b);
            card.addView(save,new LinearLayout.LayoutParams(-1,dp(40)));

            save.setOnClickListener(v -> {
                team.put("name",name.getText().toString().trim());
                team.put("logo",logo.getText().toString().trim());

                ArrayList<Map<String,Object>> updatedPlayers = new ArrayList<>();

                for (int p=0;p<4;p++) {
                    Map<String,Object> player = new HashMap<>();
                    player.put("name",playerNames.get(p).getText().toString().trim());
                    player.put("hp",readNumber(playerHPs.get(p).getText().toString(),200));
                    player.put("elim",readNumber(playerElims.get(p).getText().toString(),0));
                    player.put("role",String.valueOf(playerRoles.get(p).getSelectedItem()));
                    updatedPlayers.add(player);
                }

                team.put("players",updatedPlayers);
                save.setEnabled(false);
                save.setText("SAVING...");

                saveTeam(index,save);
            });
        }
    }

    private int readNumber(String value,int fallback) {
        try {
            return Math.max(0,Integer.parseInt(value.trim()));
        } catch (Exception e) {
            return fallback;
        }
    }

    private void saveTeamStats(int index) {
        if (!isAdmin() || root == null) return;

        Map<String,Object> team = teams.get(index);
        Map<String,Object> updates = new HashMap<>();

        String privatePath =
            "users/"+ADMIN_UID+"/broadcast/teams/"+index;
        String publicPath =
            "publicBroadcast/"+ADMIN_UID+"/teams/"+index;

        updates.put(privatePath+"/kills",team.get("kills"));
        updates.put(privatePath+"/eliminated",team.get("eliminated"));
        updates.put(publicPath+"/kills",team.get("kills"));
        updates.put(publicPath+"/eliminated",team.get("eliminated"));

        root.updateChildren(updates);
    }

    private void saveTeam(int index,Button save) {
        if (!isAdmin()) return;

        Map<String,Object> team = teams.get(index);

        Map<String,Object> data = new HashMap<>();
        data.put("name",team.get("name"));
        data.put("logo",team.get("logo"));
        data.put("kills",team.get("kills"));
        data.put("eliminated",team.get("eliminated"));
        data.put("players",team.get("players"));

        Map<String,Object> updates = new HashMap<>();
        updates.put("users/"+ADMIN_UID+"/broadcast/teams/"+index,data);
        updates.put("publicBroadcast/"+ADMIN_UID+"/teams/"+index,data);

        root.updateChildren(updates)
            .addOnSuccessListener(v -> {
                save.setEnabled(true);
                save.setText("SAVED ✓");
                statusText.setText("TEAM "+(index+1)+" SAVED");
            })
            .addOnFailureListener(e -> {
                save.setEnabled(true);
                save.setText("SAVE FAILED");
                statusText.setText(e.getMessage());
            });
    }

    @Override
    public int onStartCommand(Intent intent,int flags,int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (teamsRef != null && teamListener != null)
            teamsRef.removeEventListener(teamListener);

        if (wm != null && overlay != null) {
            try { wm.removeView(overlay); }
            catch (Exception ignored) {}
        }

        if (wm != null && collapsedView != null) {
            try { wm.removeView(collapsedView); }
            catch (Exception ignored) {}
        }

        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
