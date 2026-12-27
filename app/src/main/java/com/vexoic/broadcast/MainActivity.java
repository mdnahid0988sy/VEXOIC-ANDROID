package com.vexoic.broadcast;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import android.text.*;

import com.google.firebase.auth.*;
import com.google.firebase.database.*;

import java.util.*;

public class MainActivity extends Activity {

    private static final String ADMIN_UID = "m3fZtpCcXibxOwCQK7sgXURSvFz2";
    private static final String DB_URL = "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/";
    private static final String APK_URL = "https://github.com/mdnahid0988sy/VEXOIC-ANDROID/releases/latest/download/app-debug.apk";
    private static final String OVERLAY_BASE = "https://mdnahid0988sy.github.io/VEXOIC-ANDROID/overlay.html?uid=";
    private static final int SCREEN_CAPTURE_REQUEST = 7001;

    private final int BG = Color.rgb(7,7,11);
    private final int CARD = Color.rgb(25,25,34);
    private final int RED = Color.rgb(225,25,45);
    private final int GOLD = Color.rgb(255,190,35);
    private final int WHITE = Color.WHITE;

    private FirebaseAuth auth;
    private DatabaseReference db;

    private LinearLayout page, teamList;
    private TextView status;

    private boolean accessActive = false;
    private String accessPlan = "none";
    private long expiresAt = 0;

    private final ArrayList<Team> teams = new ArrayList<>();

    static class Team {
        String name = "";
        String logo = "";
        int kills = 0;
        boolean eliminated = false;
    }

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        auth = FirebaseAuth.getInstance();
        db = FirebaseDatabase.getInstance(DB_URL).getReference();

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        if (auth.getCurrentUser() == null) {
            loginScreen();
        } else if (isAdmin()) {
            accessActive = true;
            accessPlan = "admin";
            adminDashboard();
        } else {
            checkAccess(() -> userDashboard());
        }
    }

    private int dp(int n) {
        return (int)(n * getResources().getDisplayMetrics().density + .5f);
    }

    private GradientDrawable shape(int color,int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(15));
        if (stroke != 0) d.setStroke(dp(1),stroke);
        return d;
    }

    private void startPage(String title) {
        page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(dp(15),dp(15),dp(15),dp(25));
        page.setBackgroundColor(BG);
        page.addView(label(title,23,WHITE));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);
        setContentView(scroll);
    }

    private TextView label(String s,int size,int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(null,Typeface.BOLD);
        t.setPadding(dp(5),dp(7),dp(5),dp(7));
        return t;
    }

    private EditText input(String hint,boolean password) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(WHITE);
        e.setHintTextColor(Color.LTGRAY);
        e.setSingleLine(true);
        e.setBackground(shape(CARD,0));
        e.setInputType(password ? 129 : 33);

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1,dp(50));
        lp.topMargin = dp(8);
        page.addView(e,lp);
        return e;
    }

    private Button button(String title,int color,LinearLayout parent) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextColor(color == GOLD ? Color.BLACK : WHITE);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setTypeface(null,Typeface.BOLD);
        b.setBackground(shape(color,color));

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1,dp(48));
        lp.topMargin = dp(8);
        parent.addView(b,lp);
        return b;
    }

    private Button smallButton(String title,int color,LinearLayout parent) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextSize(10);
        b.setAllCaps(false);
        b.setTextColor(color == GOLD ? Color.BLACK : WHITE);
        b.setBackground(shape(color,color));

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(0,dp(44),1);
        lp.setMargins(dp(3),dp(3),dp(3),dp(3));
        parent.addView(b,lp);
        return b;
    }

    private void card(String title,String detail,int accent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(1);
        c.setPadding(dp(12),dp(10),dp(12),dp(10));
        c.setBackground(shape(CARD,accent));
        c.addView(label(title,16,accent));
        c.addView(label(detail,13,WHITE));

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin = dp(10);
        page.addView(c,lp);
    }

    private void toast(String s) {
        Toast.makeText(this,s,Toast.LENGTH_LONG).show();
    }

    private boolean isAdmin() {
        FirebaseUser u = auth.getCurrentUser();
        return u != null && ADMIN_UID.equals(u.getUid());
    }

    private DatabaseReference myTeams() {
        FirebaseUser u = auth.getCurrentUser();
        if (u == null) return db.child("invalid");

        return db.child("users").child(u.getUid())
            .child("broadcast").child("teams");
    }

    private DatabaseReference publicTeams() {
        FirebaseUser u = auth.getCurrentUser();
        if (u == null) return db.child("invalid");

        return db.child("publicBroadcast")
            .child(u.getUid()).child("teams");
    }

    private String getOverlayUrl() {
        FirebaseUser u = auth.getCurrentUser();
        if (u == null) return "";
        return OVERLAY_BASE + u.getUid();
    }

    private void copyOverlayUrl() {
        String url = getOverlayUrl();

        if (url.isEmpty()) {
            toast("Login required");
            return;
        }

        android.content.ClipboardManager clipboard =
            (android.content.ClipboardManager)
            getSystemService(CLIPBOARD_SERVICE);

        if (clipboard == null) {
            toast("Clipboard unavailable");
            return;
        }

        android.content.ClipData clip =
            android.content.ClipData.newPlainText(
                "VEXOIC Overlay URL",url);

        clipboard.setPrimaryClip(clip);
        toast("Overlay URL Copied Successfully!");
    }

    private void openLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));
        } catch (Exception e) {
            toast("লিংক খুলতে সমস্যা হয়েছে");
        }
    }

    private void addInstallButton() {
        Button b = button("DOWNLOAD & INSTALL APP",GOLD,page);
        b.setOnClickListener(v -> openLink(APK_URL));
    }

    // TRIAL AND PREMIUM ACCESS
    private void checkAccess(Runnable success) {
        if (isAdmin()) {
            accessActive = true;
            accessPlan = "admin";
            expiresAt = Long.MAX_VALUE;
            success.run();
            return;
        }

        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            accessActive = false;
            loginScreen();
            return;
        }

        DatabaseReference ref = db.child("subscriptions").child(user.getUid());

        ref.get().addOnSuccessListener(snapshot -> {
            if (!snapshot.exists()) {
                long now = System.currentTimeMillis();

                Map<String,Object> trial = new HashMap<>();
                trial.put("plan","trial");
                trial.put("status","active");
                trial.put("startedAt",now);
                trial.put("expiresAt",now + 172800000L);

                ref.setValue(trial)
                    .addOnSuccessListener(v -> checkAccess(success))
                    .addOnFailureListener(e -> {
                        accessActive = false;
                        toast("Trial তৈরি হয়নি: " + e.getMessage());
                        premiumPage();
                    });
                return;
            }

            String state = snapshot.child("status").getValue(String.class);
            String plan = snapshot.child("plan").getValue(String.class);
            Long expiry = snapshot.child("expiresAt").getValue(Long.class);

            expiresAt = expiry == null ? 0 : expiry;
            accessPlan = plan == null ? "none" : plan;

            accessActive = "active".equals(state)
                && expiresAt > System.currentTimeMillis();

            success.run();

        }).addOnFailureListener(e -> {
            accessActive = false;
            toast("Access check failed: " + e.getMessage());
            premiumPage();
        });
    }

    private boolean hasAccess() {
        if (isAdmin()) return true;
        return accessActive && expiresAt > System.currentTimeMillis();
    }

    private String expiryText() {
        if (expiresAt <= 0) return "সময় পাওয়া যায়নি";

        return new java.text.SimpleDateFormat(
            "dd MMM yyyy, hh:mm a",Locale.getDefault()
        ).format(new Date(expiresAt));
    }

    // LOGIN
    private void loginScreen() {
        startPage("♛ VEXOIC");
        page.addView(label("LIVE • STREAM • GROW",12,RED));

        EditText email = input("Email",false);
        EditText pass = input("Password",true);

        Button login = button("USER LOGIN",RED,page);

        login.setOnClickListener(v ->
            auth.signInWithEmailAndPassword(
                email.getText().toString().trim(),
                pass.getText().toString()
            ).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    if (isAdmin()) {
                        auth.signOut();
                        toast("Admin Login ব্যবহার করো");
                    } else {
                        checkAccess(() -> userDashboard());
                    }
                } else {
                    toast("Login failed");
                }
            })
        );

        Button create = button("CREATE ACCOUNT",CARD,page);

        create.setOnClickListener(v -> {
            String e = email.getText().toString().trim();
            String p = pass.getText().toString();

            if (e.isEmpty() || p.length() < 6) {
                toast("Email ও কমপক্ষে ৬ অক্ষরের Password দাও");
                return;
            }

            auth.createUserWithEmailAndPassword(e,p)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser u = auth.getCurrentUser();

                        if (u != null) {
                            checkAccess(() -> {
                                db.child("users").child(u.getUid())
                                    .child("email").setValue(u.getEmail())
                                    .addOnCompleteListener(saveTask -> userDashboard());
                            });
                        }
                    } else {
                        toast("Account তৈরি হয়নি: " + task.getException());
                    }
                });
        });

        card("ADMIN ACCESS","Administrator Login",GOLD);

        Button admin = button("ADMIN LOGIN",GOLD,page);

        admin.setOnClickListener(v ->
            auth.signInWithEmailAndPassword(
                email.getText().toString().trim(),
                pass.getText().toString()
            ).addOnCompleteListener(task -> {
                if (task.isSuccessful() && isAdmin()) {
                    adminDashboard();
                } else {
                    auth.signOut();
                    toast("Admin Login failed");
                }
            })
        );
    }

    // USER DASHBOARD
    private void userDashboard() {
        FirebaseUser u = auth.getCurrentUser();

        if (u == null) {
            loginScreen();
            return;
        }

        startPage("♛ VEXOIC");
        addInstallButton();

        card("WELCOME BACK",u.getEmail(),RED);

        String plan = accessPlan.toUpperCase(Locale.ROOT);

        card("YOUR ACCESS",
            hasAccess()
                ? plan+" • Expires: "+expiryText()
                : "Trial/Premium শেষ হয়েছে। Premium প্রয়োজন।",
            hasAccess() ? GOLD : RED);

        Button studio = button("OPEN BROADCAST STUDIO",RED,page);

        studio.setOnClickListener(v ->
            checkAccess(() -> {
                if (hasAccess()) broadcastStudio();
                else {
                    toast("Premium প্রয়োজন");
                    premiumPage();
                }
            })
        );

        Button premium = button("PREMIUM INFORMATION",GOLD,page);
        premium.setOnClickListener(v -> premiumPage());

        Button refresh = button("REFRESH ACCESS",CARD,page);
        refresh.setOnClickListener(v ->
            checkAccess(() -> userDashboard()));

        Button logout = button("LOG OUT",CARD,page);
        logout.setOnClickListener(v -> {
            auth.signOut();
            loginScreen();
        });
    }

    // ADMIN DASHBOARD
    private void adminDashboard() {
        startPage("♛ VEXOIC ADMIN");
        addInstallButton();

        card("ADMIN CONTROL CENTER",
            "Administrator: All features unlocked",GOLD);

        Button studio = button("OPEN BROADCAST STUDIO",RED,page);
        studio.setOnClickListener(v -> broadcastStudio());

        Button requests = button("PREMIUM REQUESTS",GOLD,page);
        requests.setOnClickListener(v -> adminRequests());

        Button logout = button("ADMIN LOG OUT",CARD,page);
        logout.setOnClickListener(v -> {
            auth.signOut();
            loginScreen();
        });
    }

    // FREE FIRE
    private void openGame() {
        try {
            Intent launch = getPackageManager()
                .getLaunchIntentForPackage("com.dts.freefireth");

            if (launch == null) {
                toast("Free Fire ইনস্টল পাওয়া যায়নি");
                return;
            }

            startActivity(launch);
        } catch (Exception e) {
            toast("Free Fire চালু হয়নি");
        }
    }

    // SCREEN CAPTURE
    private void requestScreenCapture() {
        if (!hasAccess()) {
            toast("Premium প্রয়োজন");
            return;
        }

        try {
            MediaProjectionManager manager =
                (MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);

            if (manager == null) {
                toast("Screen Capture unavailable");
                return;
            }

            startActivityForResult(
                manager.createScreenCaptureIntent(),
                SCREEN_CAPTURE_REQUEST
            );
        } catch (Exception e) {
            toast("Permission screen চালু হয়নি");
        }
    }

    @Override
    protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);

        if (requestCode == SCREEN_CAPTURE_REQUEST) {
            if (resultCode != RESULT_OK || data == null) {
                toast("Screen Capture permission দেওয়া হয়নি");
                return;
            }

            Intent serviceIntent =
                new Intent(this,BroadcastService.class);

            serviceIntent.putExtra(
                BroadcastService.EXTRA_RESULT_CODE,resultCode);
            serviceIntent.putExtra(
                BroadcastService.EXTRA_RESULT_DATA,data);

            try {
                if (Build.VERSION.SDK_INT >= 26)
                    startForegroundService(serviceIntent);
                else
                    startService(serviceIntent);

                toast("Screen Capture Test Started");
            } catch (Exception e) {
                toast("Capture Service চালু হয়নি: "+e.getMessage());
            }
        }
    }

    private void stopScreenCapture() {
        stopService(new Intent(this,BroadcastService.class));
        toast("Screen Capture Stopped");
    }

    // FLOATING PANEL
    private void startFloatingPanel() {
        if (!hasAccess()) {
            toast("Premium প্রয়োজন");
            return;
        }

        if (!Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:"+getPackageName())
            );

            startActivity(intent);
            toast("VEXOIC-এর Display over other apps অনুমতি চালু করো");
            return;
        }

        try {
            Intent service = new Intent(this,FloatingControlService.class);

            if (Build.VERSION.SDK_INT >= 26)
                startForegroundService(service);
            else
                startService(service);

            toast("Floating Control Service চালু হয়েছে");
        } catch (Exception e) {
            toast("Panel চালু হয়নি: "+e.getMessage());
        }
    }

    private void stopFloatingPanel() {
        stopService(new Intent(this,FloatingControlService.class));
        toast("Floating Panel বন্ধ হয়েছে");
    }

    // BROADCAST STUDIO
    private void broadcastStudio() {
        if (!hasAccess()) {
            premiumPage();
            return;
        }

        startPage("VEXOIC BROADCAST STUDIO");

        card("12 TEAM CONTROL",
            "প্রত্যেক ইউজারের আলাদা Team Data",GOLD);

        Button copyOverlay = button("COPY OVERLAY URL",GOLD,page);
        copyOverlay.setOnClickListener(v -> copyOverlayUrl());

        status = label("Loading teams...",13,WHITE);
        page.addView(status);

        Button game = button("OPEN FREE FIRE",GOLD,page);
        game.setOnClickListener(v -> openGame());

        Button capture = button("START SCREEN CAPTURE TEST",RED,page);
        capture.setOnClickListener(v -> requestScreenCapture());

        Button stop = button("STOP SCREEN CAPTURE",CARD,page);
        stop.setOnClickListener(v -> stopScreenCapture());

        Button floating = button("START FLOATING CONTROL PANEL",GOLD,page);
        floating.setOnClickListener(v -> startFloatingPanel());

        Button stopFloat = button("STOP FLOATING PANEL",CARD,page);
        stopFloat.setOnClickListener(v -> stopFloatingPanel());

        teamList = new LinearLayout(this);
        teamList.setOrientation(1);
        page.addView(teamList);

        Button save = button("SAVE ALL 12 TEAMS",RED,page);
        save.setOnClickListener(v -> saveTeams());

        Button back = button("BACK",CARD,page);
        back.setOnClickListener(v -> {
            if (isAdmin()) adminDashboard();
            else userDashboard();
        });

        myTeams().addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snap) {
                teams.clear();

                for (int i=0;i<12;i++) {
                    Team t = new Team();
                    DataSnapshot x = snap.child(String.valueOf(i));

                    String name = x.child("name").getValue(String.class);
                    t.name = name == null ? "TEAM "+(i+1) : name;

                    String logo = x.child("logo").getValue(String.class);
                    t.logo = logo == null ? "" : logo;

                    Long k = x.child("kills").getValue(Long.class);
                    t.kills = k == null ? 0 : k.intValue();

                    Boolean e = x.child("eliminated").getValue(Boolean.class);
                    t.eliminated = e != null && e;

                    teams.add(t);
                }

                status.setText("১২টি টিম প্রস্তুত");
                renderTeams();
            }

            @Override
            public void onCancelled(DatabaseError e) {
                status.setText("Database Error: "+e.getMessage());
            }
        });
    }

    // RENDER ALL TEAMS
    private void renderTeams() {
        teamList.removeAllViews();

        for (int i=0;i<teams.size();i++) {
            final int index = i;
            Team t = teams.get(i);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(1);
            box.setPadding(dp(10),dp(8),dp(10),dp(8));
            box.setBackground(shape(CARD,t.eliminated ? RED : GOLD));

            LinearLayout.LayoutParams bp =
                new LinearLayout.LayoutParams(-1,-2);
            bp.topMargin = dp(8);
            teamList.addView(box,bp);

            box.addView(label("TEAM "+(i+1),14,GOLD));

            EditText name = new EditText(this);
            name.setText(t.name);
            name.setTextColor(WHITE);
            name.setHint("Team Name");
            name.setSingleLine(true);
            name.setBackground(shape(BG,0));
            box.addView(name,new LinearLayout.LayoutParams(-1,dp(48)));

            name.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s,int a,int c,int f) {}
                public void onTextChanged(CharSequence s,int a,int b,int c) {
                    teams.get(index).name = s.toString();
                }
                public void afterTextChanged(Editable e) {}
            });

            EditText logo = new EditText(this);
            logo.setText(t.logo);
            logo.setHint("Team Logo HTTPS URL");
            logo.setTextColor(WHITE);
            logo.setSingleLine(true);
            logo.setBackground(shape(BG,0));
            box.addView(logo,new LinearLayout.LayoutParams(-1,dp(48)));

            logo.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s,int a,int c,int f) {}
                public void onTextChanged(CharSequence s,int a,int b,int c) {
                    teams.get(index).logo = s.toString();
                }
                public void afterTextChanged(Editable e) {}
            });

            TextView count = label("KILLS: "+t.kills+
                (t.eliminated ? " • ELIMINATED" : ""),
                15,t.eliminated ? RED : GOLD);
            box.addView(count);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(0);
            box.addView(actions);

            Button minus = smallButton("−",CARD,actions);
            Button plus = smallButton("+ KILL",GOLD,actions);

            Button elim = smallButton(
                t.eliminated ? "REACTIVATE" : "ELIMINATED",
                t.eliminated ? CARD : RED,actions);

            minus.setOnClickListener(v -> {
                if (teams.get(index).kills > 0)
                    teams.get(index).kills--;
                updateCount(count,index);
            });

            plus.setOnClickListener(v -> {
                if (!teams.get(index).eliminated)
                    teams.get(index).kills++;
                updateCount(count,index);
            });

            elim.setOnClickListener(v -> {
                Team x = teams.get(index);
                x.eliminated = !x.eliminated;
                updateCount(count,index);
                elim.setText(x.eliminated ? "REACTIVATE" : "ELIMINATED");

                if (x.eliminated) showElimination(x.name);
            });

            Button saveOne = button("SAVE TEAM "+(index+1),GOLD,box);

            saveOne.setOnClickListener(v -> {
                teams.get(index).name = name.getText().toString().trim();
                teams.get(index).logo = logo.getText().toString().trim();

                saveOne.setText("SAVING...");
                saveOne.setEnabled(false);

                saveSingleTeam(index,saveOne);
            });
        }
    }

    // SAVE ONE TEAM
    private void saveSingleTeam(int index,Button saveButton) {
        if (!hasAccess()) {
            saveButton.setEnabled(true);
            saveButton.setText("SAVE TEAM "+(index+1));
            toast("Premium প্রয়োজন");
            return;
        }

        Team t = teams.get(index);

        Map<String,Object> item = new HashMap<>();
        item.put("name",t.name);
        item.put("logo",t.logo);
        item.put("kills",t.kills);
        item.put("eliminated",t.eliminated);

        myTeams().child(String.valueOf(index)).setValue(item)
            .addOnSuccessListener(v ->
                publicTeams().child(String.valueOf(index)).setValue(item)
                    .addOnSuccessListener(publicResult -> {
                        saveButton.setEnabled(true);
                        saveButton.setText("SAVED ✓");

                        if (status != null)
                            status.setText("TEAM "+(index+1)+" saved to public scoreboard");

                        toast("Team "+(index+1)+" Updated");
                    })
                    .addOnFailureListener(e -> {
                        saveButton.setEnabled(true);
                        saveButton.setText("PUBLIC SAVE FAILED - RETRY");

                        if (status != null)
                            status.setText("Public scoreboard save failed: "+e.getMessage());

                        toast("Public scoreboard save failed");
                    })
            )
            .addOnFailureListener(e -> {
                saveButton.setEnabled(true);
                saveButton.setText("SAVE FAILED - RETRY");

                if (status != null)
                    status.setText("Private save failed: "+e.getMessage());
            });
    }

    private void updateCount(TextView view,int index) {
        Team t = teams.get(index);

        view.setText("KILLS: "+t.kills+
            (t.eliminated ? " • ELIMINATED" : ""));
    }

    private void showElimination(String team) {
        TextView view = new TextView(this);
        view.setText("✦ "+team.toUpperCase(Locale.ROOT)+" ✦\n\nELIMINATED");
        view.setTextColor(WHITE);
        view.setTextSize(23);
        view.setGravity(Gravity.CENTER);
        view.setTypeface(null,Typeface.BOLD);
        view.setPadding(dp(20),dp(35),dp(20),dp(35));
        view.setBackground(shape(Color.rgb(75,8,24),GOLD));

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(view).create();

        dialog.show();

        view.setScaleX(.3f);
        view.setScaleY(.3f);
        view.setAlpha(0f);

        view.animate().scaleX(1f).scaleY(1f).alpha(1f)
            .setDuration(500).start();

        view.postDelayed(() -> {
            if (dialog.isShowing()) dialog.dismiss();
        },5000);
    }

    // SAVE ALL TEAMS
    private void saveTeams() {
        if (!hasAccess()) {
            toast("Premium প্রয়োজন");
            premiumPage();
            return;
        }

        status.setText("Saving all teams...");

        ArrayList<Map<String,Object>> data = new ArrayList<>();

        for (Team t:teams) {
            Map<String,Object> item = new HashMap<>();
            item.put("name",t.name);
            item.put("logo",t.logo);
            item.put("kills",t.kills);
            item.put("eliminated",t.eliminated);
            data.add(item);
        }

        myTeams().setValue(data)
            .addOnSuccessListener(v ->
                publicTeams().setValue(data)
                    .addOnSuccessListener(publicResult ->
                        status.setText("All 12 teams saved to public scoreboard!"))
                    .addOnFailureListener(e ->
                        status.setText("Public scoreboard save failed: "+e.getMessage()))
            )
            .addOnFailureListener(e ->
                status.setText("Private save failed: "+e.getMessage()));
    }

    // PREMIUM PAGE
    private void premiumPage() {
        startPage("VEXOIC PREMIUM");

        card("2 DAY FREE TRIAL",
            "নতুন অ্যাকাউন্টে একবার ২ দিনের Trial।",GOLD);

        card("PREMIUM PLANS",
            "৭ দিন: ৳১৬০  |  ৩০ দিন: ৳৩৫০",RED);

        card("PAYMENT DETAILS",
            "bKash: 01740745730\nNagad: 01870803145\nপেমেন্ট অভিভাবকের সহায়তায় সম্পন্ন করো। PIN/OTP কাউকে দেবে না।",GOLD);

        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            loginScreen();
            return;
        }

        Spinner plan = new Spinner(this);
        plan.setAdapter(new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[]{"7 Days - ৳160","30 Days - ৳350"}));
        page.addView(plan,new LinearLayout.LayoutParams(-1,dp(48)));

        Spinner method = new Spinner(this);
        method.setAdapter(new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[]{"bKash","Nagad"}));
        page.addView(method,new LinearLayout.LayoutParams(-1,dp(48)));

        EditText trx = input("Transaction ID (TrxID)",false);

        Button send = button("SUBMIT PREMIUM REQUEST",RED,page);
        send.setOnClickListener(v -> {
            String transactionId = trx.getText().toString().trim();

            if (transactionId.length() < 5) {
                toast("Transaction ID লিখো");
                return;
            }

            int days = plan.getSelectedItemPosition() == 0 ? 7 : 30;
            int amount = days == 7 ? 160 : 350;

            String paymentMethod = method.getSelectedItemPosition() == 0
                ? "bkash" : "nagad";

            DatabaseReference request = db.child("premiumRequests")
                .child(user.getUid());

            request.get().addOnSuccessListener(existing -> {
                String old = existing.child("status").getValue(String.class);

                if ("pending".equals(old)) {
                    toast("তোমার Request Pending আছে");
                    return;
                }

                Map<String,Object> data = new HashMap<>();
                data.put("uid",user.getUid());
                data.put("email",user.getEmail() == null ? "" : user.getEmail());
                data.put("days",days);
                data.put("amount",amount);
                data.put("paymentMethod",paymentMethod);
                data.put("transactionId",transactionId);
                data.put("status","pending");
                data.put("createdAt",System.currentTimeMillis());

                request.setValue(data)
                    .addOnSuccessListener(x -> {
                        toast("Request জমা হয়েছে");
                        userDashboard();
                    })
                    .addOnFailureListener(e ->
                        toast("Request failed: " + e.getMessage()));
            }).addOnFailureListener(e ->
                toast("Request পড়া যায়নি: " + e.getMessage()));
        });

        Button refresh = button("CHECK PREMIUM STATUS",GOLD,page);
        refresh.setOnClickListener(v ->
            checkAccess(() -> {
                if (hasAccess()) userDashboard();
                else toast("Premium Active হয়নি");
            }));

        Button back = button("BACK",CARD,page);
        back.setOnClickListener(v -> userDashboard());
    }

    // ADMIN REQUESTS
    private void adminRequests() {
        if (!isAdmin()) {
            toast("Admin access required");
            return;
        }

        startPage("PREMIUM REQUESTS");

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(1);
        page.addView(list);

        db.child("premiumRequests").addListenerForSingleValueEvent(
            new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snap) {
                    list.removeAllViews();

                    if (!snap.exists()) {
                        list.addView(label("কোনো Request নেই",15,WHITE));
                        return;
                    }

                    for (DataSnapshot item:snap.getChildren()) {
                        String uid = item.child("uid").getValue(String.class);
                        String email = item.child("email").getValue(String.class);
                        String trx = item.child("transactionId").getValue(String.class);
                        String state = item.child("status").getValue(String.class);
                        Long days = item.child("days").getValue(Long.class);

                        if (uid == null || days == null) continue;

                        final String requestUid = uid;
                        final int requestDays = days.intValue();

                        LinearLayout box = new LinearLayout(MainActivity.this);
                        box.setOrientation(1);
                        box.setPadding(dp(12),dp(10),dp(12),dp(10));
                        box.setBackground(shape(CARD,GOLD));

                        LinearLayout.LayoutParams lp =
                            new LinearLayout.LayoutParams(-1,-2);
                        lp.topMargin = dp(10);
                        list.addView(box,lp);

                        box.addView(label(email == null ? uid : email,14,WHITE));
                        box.addView(label("Plan: "+days+" Days",13,GOLD));
                        box.addView(label("Reference: "+(trx == null ? "" : trx),12,WHITE));
                        box.addView(label("Status: "+state,13,GOLD));

                        if ("pending".equals(state)) {
                            Button approve = button("APPROVE",GOLD,box);
                            approve.setOnClickListener(v ->
                                approveRequest(requestUid,requestDays));

                            Button reject = button("REJECT",RED,box);
                            reject.setOnClickListener(v ->
                                rejectRequest(requestUid));
                        }
                    }
                }

                @Override
                public void onCancelled(DatabaseError e) {
                    toast("Request load failed: "+e.getMessage());
                }
            });

        Button back = button("BACK",CARD,page);
        back.setOnClickListener(v -> adminDashboard());
    }

    // ADMIN APPROVAL
    private void approveRequest(String uid,int days) {
        if (!isAdmin()) return;

        if (days != 7 && days != 30) {
            toast("Invalid plan");
            return;
        }

        DatabaseReference req = db.child("premiumRequests").child(uid);

        req.get().addOnSuccessListener(snapshot -> {
            String state = snapshot.child("status").getValue(String.class);
            Long savedDays = snapshot.child("days").getValue(Long.class);

            if (!"pending".equals(state) || savedDays == null
                || savedDays.intValue() != days) {
                toast("Request Pending নেই বা Plan মেলেনি");
                return;
            }

            long now = System.currentTimeMillis();

            Map<String,Object> subscription = new HashMap<>();
            subscription.put("plan",days + "_days");
            subscription.put("status","active");
            subscription.put("startedAt",now);
            subscription.put("expiresAt",now + days * 86400000L);

            Map<String,Object> updates = new HashMap<>();
            updates.put("/subscriptions/" + uid,subscription);
            updates.put("/premiumRequests/" + uid + "/status","approved");
            updates.put("/premiumRequests/" + uid + "/approvedAt",now);

            db.updateChildren(updates)
                .addOnSuccessListener(v -> {
                    toast("Premium approved");
                    adminRequests();
                })
                .addOnFailureListener(e ->
                    toast("Approval failed: " + e.getMessage()));
        }).addOnFailureListener(e ->
            toast("Request check failed: " + e.getMessage()));
    }

    private void rejectRequest(String uid) {
        if (!isAdmin()) return;

        db.child("premiumRequests").child(uid)
            .child("status").setValue("rejected")
            .addOnSuccessListener(v -> {
                toast("Request rejected");
                adminRequests();
            })
            .addOnFailureListener(e ->
                toast("Reject failed: "+e.getMessage()));
    }
}
