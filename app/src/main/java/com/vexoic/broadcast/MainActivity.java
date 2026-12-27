
package com.vexoic.broadcast;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import android.text.*;
import android.net.Uri;
import android.provider.Settings;

import com.google.firebase.auth.*;
import com.google.firebase.database.*;
import com.google.firebase.functions.FirebaseFunctions;

import org.json.JSONObject;
import java.net.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {

    private static final String ADMIN_UID =
        "m3fZtpCcXibxOwCQK7sgXURSvFz2";

    private static final String DB_URL =
        "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private static final String APK_URL =
        "https://github.com/mdnahid0988sy/VEXOIC-ANDROID/releases/latest/download/app-debug.apk";

    private static final String RELEASE_API =
        "https://api.github.com/repos/mdnahid0988sy/VEXOIC-ANDROID/releases/latest";

    private static final String PATH = "broadcast/state";
    private static final int SCREEN_CAPTURE_REQUEST = 7001;

    private final int BG = Color.rgb(7,7,11);
    private final int CARD = Color.rgb(25,25,34);
    private final int RED = Color.rgb(225,25,45);
    private final int GOLD = Color.rgb(255,190,35);
    private final int WHITE = Color.WHITE;

    private FirebaseAuth auth;
    private DatabaseReference db;
    private FirebaseFunctions functions;

    private LinearLayout page, teamList;
    private TextView status;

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
        functions = FirebaseFunctions.getInstance("asia-southeast1");

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        FirebaseUser u = auth.getCurrentUser();

        if (u == null) loginScreen();
        else if (isAdmin()) adminDashboard();
        else userDashboard(u);
    }

    private int dp(int n) {
        return (int)(n * getResources()
            .getDisplayMetrics().density + .5f);
    }

    private GradientDrawable shape(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(15));
        if (stroke != 0) d.setStroke(dp(1), stroke);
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

    private EditText input(String hint, boolean password) {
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

    private Button button(String title,int color,
                          LinearLayout parent) {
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

    private Button smallButton(String title,int color,
                               LinearLayout parent) {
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

    private void addInstallButton() {
        Button install = button(
            "DOWNLOAD & INSTALL APP",GOLD,page);
        install.setOnClickListener(v -> openLink(APK_URL));
    }

    private void openLink(String url) {
        try {
            startActivity(new Intent(
                Intent.ACTION_VIEW,Uri.parse(url)));
        } catch (Exception e) {
            toast("লিংক খুলতে সমস্যা হয়েছে");
        }
    }

    private void checkAppUpdate() {
        toast("নতুন আপডেট খোঁজা হচ্ছে...");

        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                URL url = new URL(RELEASE_API);
                connection = (HttpURLConnection)url.openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setRequestProperty(
                    "Accept","application/vnd.github+json");

                if (connection.getResponseCode() != 200)
                    throw new Exception("Release not found");

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream()));

                StringBuilder result = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null)
                    result.append(line);

                reader.close();

                JSONObject release =
                    new JSONObject(result.toString());

                String version = release.optString("tag_name","Latest");
                String releaseUrl = release.optString(
                    "html_url","https://github.com/mdnahid0988sy/VEXOIC-ANDROID/releases");

                runOnUiThread(() ->
                    new AlertDialog.Builder(this)
                        .setTitle("VEXOIC UPDATE")
                        .setMessage("সর্বশেষ Release: "+version)
                        .setPositiveButton("UPDATE NOW",
                            (d,w) -> openLink(APK_URL))
                        .setNeutralButton("RELEASE DETAILS",
                            (d,w) -> openLink(releaseUrl))
                        .setNegativeButton("LATER",null)
                        .show());

            } catch (Exception e) {
                runOnUiThread(() -> toast("Update check হয়নি"));
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private void addUpdateButton() {
        Button update = button("CHECK APP UPDATE",CARD,page);
        update.setOnClickListener(v -> checkAppUpdate());
    }

    // LOGIN

    private void loginScreen() {
        startPage("♛ VEXOIC");
        page.addView(label("LIVE • STREAM • GROW",12,RED));

        EditText email = input("Email",false);
        EditText pass = input("Password",true);

        Button user = button("USER LOGIN",RED,page);

        user.setOnClickListener(v ->
            auth.signInWithEmailAndPassword(
                email.getText().toString().trim(),
                pass.getText().toString()
            ).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    FirebaseUser u = auth.getCurrentUser();
                    if (u != null && isAdmin()) {
                        auth.signOut();
                        toast("Admin Login ব্যবহার করো");
                    } else userDashboard(u);
                } else toast("Login failed");
            }));

        Button create = button("CREATE ACCOUNT",CARD,page);

        create.setOnClickListener(v -> {
            String e = email.getText().toString().trim();
            String p = pass.getText().toString();

            if (e.isEmpty() || p.length() < 6) {
                toast("Email ও ৬ অক্ষরের Password দাও");
                return;
            }

            auth.createUserWithEmailAndPassword(e,p)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser u = auth.getCurrentUser();
                        if (u != null) {
                            db.child("users").child(u.getUid())
                                .child("email").setValue(u.getEmail());
                            userDashboard(u);
                        }
                    } else toast("Account তৈরি হয়নি");
                });
        });

        card("ADMIN ACCESS","Administrator Login",GOLD);

        Button admin = button("ADMIN LOGIN",GOLD,page);
        admin.setOnClickListener(v ->
            auth.signInWithEmailAndPassword(
                email.getText().toString().trim(),
                pass.getText().toString()
            ).addOnCompleteListener(task -> {
                FirebaseUser u = auth.getCurrentUser();
                if (task.isSuccessful() && u != null && isAdmin())
                    adminDashboard();
                else {
                    auth.signOut();
                    toast("Admin Login failed");
                }
            }));
    }

    // DASHBOARDS

    private void userDashboard(FirebaseUser u) {
        startPage("♛ VEXOIC");
        addInstallButton();
        addUpdateButton();

        card("WELCOME BACK",
            u == null ? "USER" : u.getEmail(),RED);

        Button studio = button("OPEN BROADCAST STUDIO",RED,page);
        studio.setOnClickListener(v -> broadcastStudio());

        Button premium = button("PREMIUM INFORMATION",GOLD,page);
        premium.setOnClickListener(v -> premiumPage());

        Button logout = button("LOG OUT",CARD,page);
        logout.setOnClickListener(v -> {
            auth.signOut();
            loginScreen();
        });
    }

    private void adminDashboard() {
        startPage("♛ VEXOIC ADMIN");
        addInstallButton();
        addUpdateButton();

        card("ADMIN CONTROL CENTER",
            "Tournament Broadcast Management",GOLD);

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

    // FREE FIRE NORMAL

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
        try {
            MediaProjectionManager manager =
                (MediaProjectionManager)getSystemService(
                    MEDIA_PROJECTION_SERVICE);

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
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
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
                if (Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(serviceIntent);
                } else {
                    startService(serviceIntent);
                }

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

    // FLOATING CONTROL PANEL

    private void startFloatingPanel() {
        if (!isAdmin()) {
            toast("শুধু Admin চালু করতে পারবে");
            return;
        }

        if (!Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())
            );
            startActivity(intent);
            toast("VEXOIC-এর Display over other apps অনুমতি চালু করো");
            return;
        }

        try {
            Intent service = new Intent(
                this,FloatingControlService.class
            );
            startService(service);
            toast("Floating Control Panel চালু হয়েছে");
        } catch (Exception e) {
            toast("Panel চালু হয়নি: " + e.getMessage());
        }
    }

    private void stopFloatingPanel() {
        stopService(new Intent(this,FloatingControlService.class));
        toast("Floating Panel বন্ধ হয়েছে");
    }

    // BROADCAST STUDIO

    private void broadcastStudio() {
        startPage("VEXOIC BROADCAST STUDIO");

        card("12 TEAM CONTROL",
            "Kill ও Elimination নিয়ন্ত্রণ করো",GOLD);

        status = label("Loading teams...",13,WHITE);
        page.addView(status);

        Button normalGame = button("OPEN FREE FIRE",GOLD,page);
        normalGame.setOnClickListener(v -> openGame());

        Button capture = button(
            "START SCREEN CAPTURE TEST",RED,page);
        capture.setOnClickListener(v -> requestScreenCapture());

        Button stopCapture = button(
            "STOP SCREEN CAPTURE",CARD,page);
        stopCapture.setOnClickListener(v -> stopScreenCapture());

        Button floating = button(
            "START FLOATING CONTROL PANEL", GOLD, page
        );
        floating.setOnClickListener(v -> startFloatingPanel());

        Button stopFloating = button(
            "STOP FLOATING PANEL", CARD, page
        );
        stopFloating.setOnClickListener(v -> stopFloatingPanel());

        teamList = new LinearLayout(this);
        teamList.setOrientation(1);
        page.addView(teamList);

        Button save = button("SAVE & UPDATE LIVE",RED,page);

        Button back = button("BACK",CARD,page);
        back.setOnClickListener(v -> {
            if (isAdmin()) adminDashboard();
            else userDashboard(auth.getCurrentUser());
        });

        db.child(PATH).child("teams")
            .addListenerForSingleValueEvent(
            new ValueEventListener() {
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

        save.setOnClickListener(v -> saveTeams());
    }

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
            box.addView(name);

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
            box.addView(logo);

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
        }
    }

    private void updateCount(TextView view,int index) {
        Team t = teams.get(index);
        view.setText("KILLS: "+t.kills+
            (t.eliminated ? " • ELIMINATED" : ""));
    }

    private void showElimination(String team) {
        TextView view = new TextView(this);
        view.setText("✦ "+team.toUpperCase(Locale.ROOT)+
            " ✦\n\nELIMINATED");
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
        view.animate().scaleX(1f).scaleY(1f)
            .alpha(1f).setDuration(500).start();

        view.postDelayed(() -> {
            if (dialog.isShowing()) dialog.dismiss();
        },5000);
    }

    private void saveTeams() {
        if (!isAdmin()) {
            toast("Admin access required");
            return;
        }

        status.setText("Saving...");

        ArrayList<Map<String,Object>> data = new ArrayList<>();

        for (Team t:teams) {
            Map<String,Object> item = new HashMap<>();
            item.put("name",t.name);
            item.put("logo",t.logo);
            item.put("kills",t.kills);
            item.put("eliminated",t.eliminated);
            data.add(item);
        }

        db.child(PATH).child("teams").setValue(data)
            .addOnSuccessListener(v -> status.setText("Saved successfully!"))
            .addOnFailureListener(e ->
                status.setText("Save failed: "+e.getMessage()));
    }

    // PREMIUM INFORMATION

    private void premiumPage() {
        startPage("VEXOIC PREMIUM");

        card("PREMIUM INFORMATION",
            "Premium access is managed by the administrator.",GOLD);

        Button back = button("BACK",CARD,page);
        back.setOnClickListener(v ->
            userDashboard(auth.getCurrentUser()));
    }

    // ADMIN PREMIUM REQUESTS

    private void adminRequests() {
        if (!isAdmin()) {
            toast("Admin access required");
            return;
        }

        startPage("PREMIUM REQUESTS");

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(1);
        page.addView(list);

        db.child("premiumRequests")
            .addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snap) {
                    list.removeAllViews();

                    if (!snap.exists()) {
                        list.addView(label("কোনো Request নেই",15,WHITE));
                        return;
                    }

                    for (DataSnapshot item : snap.getChildren()) {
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
                        box.addView(label("Transaction: "+
                            (trx == null ? "" : trx),12,WHITE));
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

    private void approveRequest(String uid,int days) {
        if (!isAdmin()) return;

        Map<String,Object> args = new HashMap<>();
        args.put("uid",uid);
        args.put("days",days);

        functions.getHttpsCallable("grantPremium")
            .call(args)
            .addOnSuccessListener(result -> {
                db.child("premiumRequests").child(uid)
                    .child("status").setValue("approved");
                toast("Premium approved!");
                adminRequests();
            })
            .addOnFailureListener(e ->
                toast("Approval failed: "+e.getMessage()));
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
