package com.vexoic.broadcast;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.Settings;
import android.provider.MediaStore;
import android.view.Gravity;
import android.widget.*;
import android.text.*;

import com.google.firebase.auth.*;
import com.google.firebase.database.*;

import java.util.*;
import java.net.URL;

public class MainActivity extends Activity {

    private static final String ADMIN_UID =
        "m3fZtpCcXibxOwCQK7sgXURSvFz2";

    private static final String DB_URL =
        "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private static final String OVERLAY_BASE =
        "https://mdnahid0988sy.github.io/VEXOIC-ANDROID/overlay.html?uid=";

    private final int BG = Color.rgb(7,7,11);
    private final int CARD = Color.rgb(25,25,34);
    private final int RED = Color.rgb(225,25,45);
    private final int GOLD = Color.rgb(255,190,35);
    private final int WHITE = Color.WHITE;

    private FirebaseAuth auth;
    private DatabaseReference db;
    private UpdateManager updateManager;

    private LinearLayout page, teamList;
    private TextView status;
    private String activeTab = "HOME";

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

        updateManager = new UpdateManager(this);
        updateManager.checkUpdate();

        openCorrectScreen(getIntent());
    }

    private void openCorrectScreen(Intent intent) {
        if (auth.getCurrentUser() == null) {
            loginScreen();
        } else if (isAdmin()) {
            adminDashboard();
        } else {
            userDashboard();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openCorrectScreen(intent);
    }

    @Override
    protected void onDestroy() {
        if (updateManager != null) updateManager.unregister();
        super.onDestroy();
    }

    private int dp(int n) {
        return (int)(n * getResources().getDisplayMetrics().density + .5f);
    }

    private GradientDrawable shape(int color,int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(12));
        if (stroke != 0) d.setStroke(dp(1),stroke);
        return d;
    }

    // PAGE + BOTTOM NAVIGATION

    private void startPage(String title) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(BG);

        page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(dp(15),dp(15),dp(15),dp(25));
        page.setBackgroundColor(BG);
        page.addView(label(title,23,WHITE));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);

        root.addView(scroll,
            new LinearLayout.LayoutParams(-1,0,1));

        if (hasAccess()) {
            root.addView(createBottomNavigation(),
                new LinearLayout.LayoutParams(-1,dp(64)));
        }

        setContentView(root);
    }

    private LinearLayout createBottomNavigation() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(0);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(4),dp(5),dp(4),dp(5));
        nav.setBackgroundColor(Color.rgb(17,17,24));

        addNavItem(nav,"⌂\nHOME","HOME",() -> {
            if (isAdmin()) adminDashboard();
            else userDashboard();
        });

        addNavItem(nav,"●\nBROADCAST","BROADCAST",() -> broadcastStudio());
        addNavItem(nav,"♛\nCASTER","CASTER",() -> organizationCasterDesk());
        addNavItem(nav,"☻\nACCOUNT","ACCOUNT",() -> accountScreen());

        return nav;
    }

    private void addNavItem(LinearLayout nav,String title,String tab,Runnable action) {
        TextView item = new TextView(this);
        item.setText(title);
        item.setTextColor(activeTab.equals(tab) ? WHITE : GOLD);
        item.setTextSize(10);
        item.setGravity(Gravity.CENTER);
        item.setTypeface(null,1);
        item.setPadding(dp(2),dp(5),dp(2),dp(5));
        item.setBackground(shape(
            activeTab.equals(tab) ? RED : Color.rgb(17,17,24),
            activeTab.equals(tab) ? GOLD : 0
        ));

        nav.addView(item,new LinearLayout.LayoutParams(0,-1,1));
        item.setOnClickListener(v -> action.run());
    }

    // PREMIUM APP OWNER PROFILE

    private void addOwnerCard() {
        LinearLayout ownerCard = new LinearLayout(this);
        ownerCard.setOrientation(1);
        ownerCard.setGravity(Gravity.CENTER);
        ownerCard.setPadding(dp(12),dp(15),dp(12),dp(15));
        ownerCard.setBackground(shape(CARD,GOLD));

        TextView crown = label("♛",32,GOLD);
        crown.setGravity(Gravity.CENTER);
        ownerCard.addView(crown);

        TextView heading = label("APP OWNER",13,GOLD);
        heading.setGravity(Gravity.CENTER);
        ownerCard.addView(heading);

        FrameLayout photoFrame = new FrameLayout(this);
        photoFrame.setPadding(dp(4),dp(4),dp(4),dp(4));
        photoFrame.setBackground(shape(GOLD,GOLD));

        ImageView ownerPhoto = new ImageView(this);
        ownerPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ownerPhoto.setBackground(shape(BG,GOLD));

        photoFrame.addView(ownerPhoto,
            new FrameLayout.LayoutParams(-1,-1));

        LinearLayout.LayoutParams photoParams =
            new LinearLayout.LayoutParams(dp(145),dp(145));

        photoParams.topMargin = dp(10);
        photoParams.bottomMargin = dp(10);

        ownerCard.addView(photoFrame,photoParams);

        try {
            java.io.InputStream stream =
                getAssets().open("owner_photo.jpg");

            Bitmap bitmap = BitmapFactory.decodeStream(stream);
            stream.close();

            if (bitmap != null) {
                ownerPhoto.setImageBitmap(bitmap);
            }
        } catch (Exception e) {
            ownerPhoto.setImageResource(
                android.R.drawable.ic_menu_camera
            );
        }

        TextView ownerName = label("MD NAHID",23,WHITE);
        ownerName.setGravity(Gravity.CENTER);
        ownerCard.addView(ownerName);

        TextView brand = label("VEXOIC OFFICIAL OWNER",11,GOLD);
        brand.setGravity(Gravity.CENTER);
        ownerCard.addView(brand);

        TextView footer = label(
            "FOUNDER • APP ADMINISTRATOR",10,Color.LTGRAY);
        footer.setGravity(Gravity.CENTER);
        ownerCard.addView(footer);

        LinearLayout.LayoutParams cardParams =
            new LinearLayout.LayoutParams(-1,-2);

        cardParams.topMargin = dp(14);
        cardParams.bottomMargin = dp(10);

        page.addView(ownerCard,cardParams);
    }

    private TextView label(String s,int size,int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(null,1);
        t.setPadding(dp(5),dp(7),dp(5),dp(7));
        return t;
    }

    private EditText input(String hint,boolean password) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(WHITE);
        e.setHintTextColor(Color.LTGRAY);
        e.setSingleLine(true);
        e.setPadding(dp(12),0,dp(12),0);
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
        b.setTypeface(null,1);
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

    private boolean hasAccess() {
        return auth.getCurrentUser() != null;
    }

    private String currentUid() {
        FirebaseUser u = auth.getCurrentUser();
        return u == null ? "" : u.getUid();
    }

    private DatabaseReference organizationRef() {
        return db.child("organizations").child(currentUid());
    }

    private DatabaseReference myTeams() {
        return db.child("users").child(currentUid())
            .child("broadcast").child("teams");
    }

    private DatabaseReference publicTeams() {
        return db.child("publicBroadcast")
            .child(currentUid()).child("teams");
    }

    private DatabaseReference publicBroadcastRef() {
        return db.child("publicBroadcast").child(currentUid());
    }

    private DatabaseReference matchInfoRef() {
        return publicBroadcastRef().child("matchInfo");
    }

    private String readText(DataSnapshot snap,String key) {
        String value = snap.child(key).getValue(String.class);
        return value == null ? "" : value;
    }

    private String getOverlayUrl() {
        return OVERLAY_BASE + currentUid();
    }

    private void copyOverlayUrl() {
        android.content.ClipboardManager clipboard =
            (android.content.ClipboardManager)
            getSystemService(CLIPBOARD_SERVICE);

        if (clipboard == null) {
            toast("Clipboard unavailable");
            return;
        }

        clipboard.setPrimaryClip(
            android.content.ClipData.newPlainText(
                "VEXOIC Overlay URL",getOverlayUrl()
            )
        );

        toast("Official Overlay URL Copied!");
    }

    private void openOfficialOverlay() {
        try {
            Intent intent = new Intent(
                Intent.ACTION_VIEW,Uri.parse(getOverlayUrl()));
            startActivity(intent);
        } catch (Exception e) {
            toast("Overlay খুলতে পারেনি");
        }
    }

    private void addInstallButton() {
        Button b = button("DOWNLOAD UPDATE APK",GOLD,page);
        b.setOnClickListener(v -> {
            if (updateManager != null) updateManager.downloadApk();
        });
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
                    if (isAdmin()) adminDashboard();
                    else userDashboard();
                } else toast("Login failed");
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
                            db.child("users").child(u.getUid())
                                .child("email").setValue(u.getEmail());
                            userDashboard();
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
        activeTab = "HOME";
        FirebaseUser u = auth.getCurrentUser();

        if (u == null) {
            loginScreen();
            return;
        }

        startPage("PRIME ARENA BROADCAST");
        addOwnerCard();
        addInstallButton();

        card("WELCOME BACK",u.getEmail(),RED);
        card("YOUR ACCESS",
            "PERSONAL BROADCAST • CASTER • THUMBNAIL TOOLS",GOLD);

        Button thumbnail = button("OPEN THUMBNAIL MAKER",RED,page);
        thumbnail.setOnClickListener(v -> thumbnailMaker());

        card("QUICK GUIDE",
            "Use the four bottom tabs to open every app section.",GOLD);
    }

    // ADMIN DASHBOARD

    private void adminDashboard() {
        activeTab = "HOME";

        if (!isAdmin()) {
            userDashboard();
            return;
        }

        startPage("PRIME ARENA • ADMIN");
        addOwnerCard();
        addInstallButton();

        card("ADMIN CONTROL CENTER",
            "Administrator account • All broadcast tools enabled",GOLD);

        Button thumbnail = button("OPEN THUMBNAIL MAKER",RED,page);
        thumbnail.setOnClickListener(v -> thumbnailMaker());

        card("ADMIN PRIVILEGES",
            "Tournament reset and global controls are available only to Admin.",GOLD);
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

    // FLOATING PANEL

    private void startFloatingPanel() {
        if (!isAdmin()) {
            toast("শুধু Admin Floating Panel চালু করতে পারবে");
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
            Intent service =
                new Intent(this,FloatingControlService.class);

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
        if (!isAdmin()) return;
        stopService(new Intent(this,FloatingControlService.class));
        toast("Floating Panel বন্ধ হয়েছে");
    }

    // BROADCAST STUDIO

    private void broadcastStudio() {
        activeTab = "BROADCAST";

        if (!hasAccess()) {
            loginScreen();
            return;
        }

        startPage("PRIME ARENA BROADCAST STUDIO");

        card("MY 12 TEAM CONTROL",
            "Your personal broadcast team data",GOLD);

        Button copyOverlay = button("COPY MY OVERLAY URL",GOLD,page);
        copyOverlay.setOnClickListener(v -> copyOverlayUrl());

        status = label("Loading teams...",13,WHITE);
        page.addView(status);

        addMatchControls();

        Button game = button("OPEN FREE FIRE",GOLD,page);
        game.setOnClickListener(v -> openGame());

        Button floating = button("START FLOATING CONTROL PANEL",GOLD,page);
        floating.setOnClickListener(v -> startFloatingPanel());

        Button stopFloat = button("STOP FLOATING PANEL",CARD,page);
        stopFloat.setOnClickListener(v -> stopFloatingPanel());

        teamList = new LinearLayout(this);
        teamList.setOrientation(1);
        page.addView(teamList);

        Button save = button("SAVE ALL 12 TEAMS",RED,page);
        save.setOnClickListener(v -> saveTeams());

        loadTeams();
    }

    // MATCH GAME AND MAP

    private void addMatchControls() {
        if (!hasAccess()) return;

        card("MATCH SETTINGS","Select current game and map",GOLD);

        page.addView(label("SELECT GAME",13,GOLD));

        ArrayList<String> games = new ArrayList<>();
        for (int i=1;i<=6;i++) games.add("Game "+i);

        Spinner gameSpinner = new Spinner(this);
        ArrayAdapter<String> gameAdapter = new ArrayAdapter<>(
            this,android.R.layout.simple_spinner_item,games);

        gameAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item);

        gameSpinner.setAdapter(gameAdapter);
        page.addView(gameSpinner);

        page.addView(label("SELECT MAP",13,GOLD));

        ArrayList<String> maps = new ArrayList<>(Arrays.asList(
            "Bermuda","Purgatory","Kalahari","Nexterra","Solara"
        ));

        Spinner mapSpinner = new Spinner(this);
        ArrayAdapter<String> mapAdapter = new ArrayAdapter<>(
            this,android.R.layout.simple_spinner_item,maps);

        mapAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item);

        mapSpinner.setAdapter(mapAdapter);
        page.addView(mapSpinner);

        Button saveMatch = button("SAVE GAME & MAP",GOLD,page);

        matchInfoRef().addListenerForSingleValueEvent(
            new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snap) {
                    String game = snap.child("game").getValue(String.class);
                    String map = snap.child("map").getValue(String.class);

                    if (game != null) {
                        int p = games.indexOf(game);
                        if (p >= 0) gameSpinner.setSelection(p);
                    }

                    if (map != null) {
                        int p = maps.indexOf(map);
                        if (p >= 0) mapSpinner.setSelection(p);
                    }
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    toast("Match Info Load Failed");
                }
            }
        );

        saveMatch.setOnClickListener(v -> {
            Map<String,Object> data = new HashMap<>();
            data.put("game",gameSpinner.getSelectedItem().toString());
            data.put("map",mapSpinner.getSelectedItem().toString());
            saveMatch.setEnabled(false);
            saveMatch.setText("SAVING...");

            matchInfoRef().updateChildren(data)
                .addOnSuccessListener(unused -> {
                    saveMatch.setEnabled(true);
                    saveMatch.setText("SAVED ✓");
                    toast("Game ও Map আপডেট হয়েছে");
                })
                .addOnFailureListener(error -> {
                    saveMatch.setEnabled(true);
                    saveMatch.setText("SAVE FAILED - RETRY");
                    toast(error.getMessage());
                });
        });

        if (isAdmin()) {
            Button reset = button("END MATCH / RESET",RED,page);
            reset.setOnClickListener(v -> confirmReset(false));

            Button clear = button("END TOURNAMENT / CLEAR ALL",CARD,page);
            clear.setOnClickListener(v -> confirmReset(true));
        }
    }

    // LOAD TEAMS

    private void loadTeams() {
        myTeams().addListenerForSingleValueEvent(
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

                    if (status != null) status.setText("১২টি টিম প্রস্তুত");
                    renderTeams();
                }

                @Override
                public void onCancelled(DatabaseError e) {
                    if (status != null)
                        status.setText("Database Error: "+e.getMessage());
                }
            }
        );
    }

    // TEAM LIST

    private void renderTeams() {
        if (teamList == null) return;

        teamList.removeAllViews();

        for (int i=0;i<teams.size();i++) {
            final int index = i;
            Team t = teams.get(i);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(1);
            box.setPadding(dp(10),dp(8),dp(10),dp(8));
            box.setBackground(shape(CARD,t.eliminated ? RED : GOLD));

            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1,-2);
            bp.topMargin = dp(10);
            box.setLayoutParams(bp);

            TextView teamTitle = label(
                "TEAM "+(i+1),16,GOLD);
            box.addView(teamTitle);

            EditText name = new EditText(this);
            name.setText(t.name);
            name.setHint("Team Name");
            name.setTextColor(WHITE);
            name.setHintTextColor(Color.LTGRAY);
            name.setSingleLine(true);
            name.setBackground(shape(BG,0));
            box.addView(name,
                new LinearLayout.LayoutParams(-1,dp(48)));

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
            logo.setHintTextColor(Color.LTGRAY);
            logo.setSingleLine(true);
            logo.setBackground(shape(BG,0));
            box.addView(logo,
                new LinearLayout.LayoutParams(-1,dp(48)));

            logo.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s,int a,int c,int f) {}
                public void onTextChanged(CharSequence s,int a,int b,int c) {
                    teams.get(index).logo = s.toString();
                }
                public void afterTextChanged(Editable e) {}
            });

            TextView count = label(
                "KILLS: "+t.kills+
                (t.eliminated ? " • ELIMINATED" : ""),
                15,t.eliminated ? RED : GOLD);

            box.addView(count);

            LinearLayout actions = new LinearLayout(this);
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

            LinearLayout.LayoutParams itemParams =
                new LinearLayout.LayoutParams(-1,-2);
            itemParams.topMargin = dp(10);
            teamList.addView(box,itemParams);
        }
    }

    // SAVE TEAM

    private void saveSingleTeam(int index,Button saveButton) {
        if (!hasAccess()) return;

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
                            status.setText("TEAM "+(index+1)+" saved");
                        toast("Team "+(index+1)+" Updated");
                    })
                    .addOnFailureListener(e -> {
                        saveButton.setEnabled(true);
                        saveButton.setText("PUBLIC SAVE FAILED - RETRY");
                        if (status != null)
                            status.setText("Public save failed: "+e.getMessage());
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

        view.setTextColor(t.eliminated ? RED : GOLD);

        if (!hasAccess()) return;

        Map<String,Object> data = new HashMap<>();
        data.put("kills",t.kills);
        data.put("eliminated",t.eliminated);

        String path = String.valueOf(index);

        myTeams().child(path).updateChildren(data)
            .addOnFailureListener(e ->
                toast("Private Update Failed: "+e.getMessage()));

        publicTeams().child(path).updateChildren(data)
            .addOnFailureListener(e ->
                toast("Public Update Failed: "+e.getMessage()));
    }

    // RESET MATCH / TOURNAMENT

    private void confirmReset(boolean clearTournament) {
        if (!isAdmin()) {
            toast("Admin only");
            return;
        }

        String title = clearTournament
            ? "END TOURNAMENT?"
            : "END MATCH / RESET?";

        String message = clearTournament
            ? "সব ১২টি টিমের নাম, Logo, Kill ও Elimination মুছে যাবে।"
            : "সব টিমের Kill শূন্য হবে এবং Elimination বন্ধ হবে। নাম ও Logo থাকবে।";

        new AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("CANCEL",null)
            .setPositiveButton("CONFIRM",(dialog,which) ->
                performReset(clearTournament))
            .show();
    }

    private void performReset(boolean clearTournament) {
        if (!isAdmin()) return;

        Map<String,Object> updates = new HashMap<>();

        for (int i=0;i<12;i++) {
            String index = String.valueOf(i);

            String privatePath =
                "users/"+ADMIN_UID+"/broadcast/teams/"+index+"/";

            String publicPath =
                "publicBroadcast/"+ADMIN_UID+"/teams/"+index+"/";

            updates.put(privatePath+"kills",0);
            updates.put(privatePath+"eliminated",false);

            updates.put(publicPath+"kills",0);
            updates.put(publicPath+"eliminated",false);

            if (clearTournament) {
                updates.put(privatePath+"name","");
                updates.put(privatePath+"logo","");
                updates.put(publicPath+"name","");
                updates.put(publicPath+"logo","");
            }
        }

        if (clearTournament) {
            updates.put(
                "publicBroadcast/"+ADMIN_UID+"/matchInfo/game",
                "Game 1"
            );
            updates.put(
                "publicBroadcast/"+ADMIN_UID+"/matchInfo/map",
                "Bermuda"
            );
        }

        if (status != null) status.setText("RESETTING...");

        db.updateChildren(updates)
            .addOnSuccessListener(unused -> {
                for (Team t : teams) {
                    t.kills = 0;
                    t.eliminated = false;

                    if (clearTournament) {
                        t.name = "";
                        t.logo = "";
                    }
                }

                if (status != null) {
                    status.setText(clearTournament
                        ? "TOURNAMENT CLEARED"
                        : "MATCH RESET SUCCESSFUL");
                }

                if (teamList != null) renderTeams();

                toast(clearTournament
                    ? "Tournament cleared successfully"
                    : "Match reset successfully");
            })
            .addOnFailureListener(error -> {
                if (status != null) status.setText("RESET FAILED");
                toast("Reset failed: "+error.getMessage());
            });
    }

    // ELIMINATION POPUP

    private void showElimination(String team) {
        TextView view = new TextView(this);
        view.setText("✦ "+team.toUpperCase(Locale.ROOT)+" ✦\n\nELIMINATED");
        view.setTextColor(WHITE);
        view.setTextSize(23);
        view.setGravity(Gravity.CENTER);
        view.setTypeface(null,1);
        view.setPadding(dp(20),dp(35),dp(20),dp(35));
        view.setBackground(shape(Color.rgb(75,8,24),GOLD));

        AlertDialog dialog =
            new AlertDialog.Builder(this).setView(view).create();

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
        if (!hasAccess()) return;

        status.setText("Saving your teams...");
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
                        status.setText("All 12 teams saved!"))
                    .addOnFailureListener(e ->
                        status.setText("Public save failed: "+e.getMessage()))
            )
            .addOnFailureListener(e ->
                status.setText("Private save failed: "+e.getMessage()));
    }

    // CASTER DESK

    private void organizationCasterDesk() {
        if (!hasAccess()) {
            loginScreen();
            return;
        }

        activeTab = "CASTER";
        startPage("PRIME ARENA • CASTER DESK");

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(10),dp(8),dp(10),dp(8));
        header.setBackground(shape(CARD,RED));
        page.addView(header);

        TextView brand = label("♛ PRIME ARENA",22,WHITE);
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        header.addView(label("● ONLINE",12,Color.GREEN));

        TextView title = label("CASTER DESK",23,GOLD);
        title.setGravity(Gravity.CENTER);
        page.addView(title);

        TextView subtitle = label(
            "OFFICIAL BROADCAST TEAM",11,Color.LTGRAY);
        subtitle.setGravity(Gravity.CENTER);
        page.addView(subtitle);

        LinearLayout org = new LinearLayout(this);
        org.setGravity(Gravity.CENTER_VERTICAL);
        org.setPadding(dp(10),dp(10),dp(10),dp(10));
        org.setBackground(shape(CARD,GOLD));
        page.addView(org);

        ImageView orgPhoto = new ImageView(this);
        orgPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        org.addView(orgPhoto,
            new LinearLayout.LayoutParams(dp(85),dp(85)));

        LinearLayout orgInfo = new LinearLayout(this);
        orgInfo.setOrientation(1);
        orgInfo.setPadding(dp(10),0,0,0);
        org.addView(orgInfo,
            new LinearLayout.LayoutParams(0,-2,1));

        orgInfo.addView(label("ORGANIZATION",11,GOLD));
        TextView orgName = label("Loading...",19,WHITE);
        orgInfo.addView(orgName);
        orgInfo.addView(label("OFFICIAL PARTNER",10,Color.LTGRAY));

        page.addView(label("CASTER LINEUP",17,GOLD));

        LinearLayout row = new LinearLayout(this);
        page.addView(row);

        LinearLayout c1 = casterCard("CASTER 1");
        LinearLayout c2 = casterCard("CASTER 2");

        LinearLayout.LayoutParams cp =
            new LinearLayout.LayoutParams(0,-2,1);
        cp.setMargins(dp(3),dp(3),dp(3),dp(3));
        row.addView(c1,cp);

        LinearLayout.LayoutParams cp2 =
            new LinearLayout.LayoutParams(0,-2,1);
        cp2.setMargins(dp(3),dp(3),dp(3),dp(3));
        row.addView(c2,cp2);

        ImageView p1 = (ImageView)c1.getTag();
        ImageView p2 = (ImageView)c2.getTag();

        TextView n1 = (TextView)c1.getChildAt(2);
        TextView n2 = (TextView)c2.getChildAt(2);

        TextView live = label(
            "● LIVE DATA • FIREBASE",11,Color.GREEN);
        live.setGravity(Gravity.CENTER);
        page.addView(live);

        Button edit = button(
            "EDIT MY ORGANIZATION & CASTERS",RED,page);
        edit.setOnClickListener(v -> organizationCasterEdit());

        Button refresh = button("REFRESH DATA",CARD,page);
        refresh.setOnClickListener(v -> organizationCasterDesk());

        organizationRef().addListenerForSingleValueEvent(
            new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snap) {
                    String name = readText(snap,"organizationName");

                    orgName.setText(name.isEmpty() ?
                        "YOUR ORGANIZATION" : name);

                    n1.setText(readText(snap,"caster1Name"));
                    n2.setText(readText(snap,"caster2Name"));

                    loadImageUrl(orgPhoto,
                        readText(snap,"organizationLogo"));

                    loadImageUrl(p1,
                        readText(snap,"caster1Photo"));

                    loadImageUrl(p2,
                        readText(snap,"caster2Photo"));
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    live.setText("DATABASE ERROR");
                }
            }
        );
    }

    private LinearLayout casterCard(String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(7),dp(7),dp(7),dp(7));
        box.setBackground(shape(CARD,RED));

        TextView tag = label(title,12,WHITE);
        tag.setGravity(Gravity.CENTER);
        box.addView(tag);

        ImageView photo = new ImageView(this);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.setBackground(shape(BG,GOLD));

        LinearLayout.LayoutParams pp =
            new LinearLayout.LayoutParams(-1,dp(135));
        pp.topMargin = dp(5);
        box.addView(photo,pp);

        TextView name = label("Caster Name",14,WHITE);
        name.setGravity(Gravity.CENTER);
        box.addView(name);

        TextView role = label("PRIME ARENA CASTER",10,Color.LTGRAY);
        role.setGravity(Gravity.CENTER);
        box.addView(role);

        box.setTag(photo);
        return box;
    }

    private void loadImageUrl(ImageView target,String link) {
        if (link == null || link.trim().isEmpty()) return;

        new Thread(() -> {
            try {
                Bitmap bitmap = BitmapFactory.decodeStream(
                    new URL(link.trim()).openStream());

                if (bitmap != null) {
                    runOnUiThread(() ->
                        target.setImageBitmap(bitmap));
                }
            } catch (Exception ignored) {}
        }).start();
    }

    // EDIT ORGANIZATION

    private void organizationCasterEdit() {
        if (!hasAccess()) {
            loginScreen();
            return;
        }

        startPage("EDIT CASTER INFORMATION");

        EditText orgName = input("Organization Name",false);
        EditText orgLogo = input("Organization Logo HTTPS URL",false);
        EditText c1Name = input("Caster 1 Name",false);
        EditText c1Photo = input("Caster 1 Photo HTTPS URL",false);
        EditText c2Name = input("Caster 2 Name",false);
        EditText c2Photo = input("Caster 2 Photo HTTPS URL",false);

        organizationRef().addListenerForSingleValueEvent(
            new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snap) {
                    orgName.setText(readText(snap,"organizationName"));
                    orgLogo.setText(readText(snap,"organizationLogo"));
                    c1Name.setText(readText(snap,"caster1Name"));
                    c1Photo.setText(readText(snap,"caster1Photo"));
                    c2Name.setText(readText(snap,"caster2Name"));
                    c2Photo.setText(readText(snap,"caster2Photo"));
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    toast("Firebase load failed");
                }
            }
        );

        Button save = button("SAVE / UPDATE",RED,page);

        save.setOnClickListener(v -> {
            if (!hasAccess()) return;

            Map<String,Object> data = new HashMap<>();

            data.put("organizationName",
                orgName.getText().toString().trim());
            data.put("organizationLogo",
                orgLogo.getText().toString().trim());
            data.put("caster1Name",
                c1Name.getText().toString().trim());
            data.put("caster1Photo",
                c1Photo.getText().toString().trim());
            data.put("caster2Name",
                c2Name.getText().toString().trim());
            data.put("caster2Photo",
                c2Photo.getText().toString().trim());

            save.setEnabled(false);
            save.setText("SAVING...");

            organizationRef().updateChildren(data)
                .addOnSuccessListener(result ->
                    publicBroadcastRef().child("casterDesk")
                        .setValue(data)
                        .addOnSuccessListener(publicResult -> {
                            toast("Caster Desk Updated!");
                            organizationCasterDesk();
                        })
                        .addOnFailureListener(error -> {
                            save.setEnabled(true);
                            save.setText("RETRY SAVE");
                            toast("Public Save Failed: "+error.getMessage());
                        })
                )
                .addOnFailureListener(error -> {
                    save.setEnabled(true);
                    save.setText("SAVE / UPDATE");
                    toast("Save Failed: "+error.getMessage());
                });
        });
    }

    // ACCOUNT

    private void accountScreen() {
        activeTab = "ACCOUNT";

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            loginScreen();
            return;
        }

        startPage("ACCOUNT");
        addOwnerCard();

        card("ACCOUNT EMAIL",
            user.getEmail() == null ? "No email" : user.getEmail(),
            GOLD);

        card("ACCOUNT TYPE",
            isAdmin() ? "ADMINISTRATOR" : "BROADCAST USER",
            RED);

        Button copy = button("COPY MY OVERLAY URL",GOLD,page);
        copy.setOnClickListener(v -> copyOverlayUrl());

        Button share = button("SHARE APP",RED,page);
        share.setOnClickListener(v -> shareApp());

        Button logout = button("LOG OUT",CARD,page);
        logout.setOnClickListener(v -> {
            auth.signOut();
            loginScreen();
        });
    }

    // SHARE APP

    private void shareApp() {
        try {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(
                Intent.EXTRA_SUBJECT,
                "PRIME ARENA BROADCAST"
            );
            shareIntent.putExtra(
                Intent.EXTRA_TEXT,
                "PRIME ARENA BROADCAST App\n\nDownload / Open:\nhttps://github.com/mdnahid0988sy/VEXOIC-ANDROID"
            );

            startActivity(Intent.createChooser(
                shareIntent,"Share PRIME ARENA BROADCAST"
            ));
        } catch (Exception e) {
            toast("Share করা যায়নি");
        }
    }

    // THUMBNAIL MAKER

    private void thumbnailMaker() {
        activeTab = "HOME";
        startPage("PRIME ARENA • THUMBNAIL MAKER");

        card("ESPORTS THUMBNAIL DESIGN",
            "Create a simple broadcast thumbnail and save it as an image.",GOLD);

        EditText titleInput = input("Main Title",false);
        titleInput.setText("PRIME ARENA");

        EditText subtitleInput = input("Subtitle / Match Details",false);
        subtitleInput.setText("FREE FIRE LIVE");

        EditText gameInput = input("Game / Map Name",false);
        gameInput.setText("BATTLE ARENA");

        Spinner themeSpinner = new Spinner(this);
        ArrayList<String> themes = new ArrayList<>(
            Arrays.asList("RED GOLD","DARK RED","GOLD BLACK")
        );

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this,android.R.layout.simple_spinner_item,themes
        );
        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        );
        themeSpinner.setAdapter(adapter);
        page.addView(label("SELECT DESIGN THEME",13,GOLD));
        page.addView(themeSpinner);

        ImageView preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackground(shape(CARD,GOLD));

        LinearLayout.LayoutParams previewParams =
            new LinearLayout.LayoutParams(-1,dp(210));
        previewParams.topMargin = dp(12);
        page.addView(preview,previewParams);

        Button generate = button("GENERATE PREVIEW",RED,page);
        Button save = button("SAVE THUMBNAIL PNG",GOLD,page);
        save.setEnabled(false);

        final Bitmap[] generated = new Bitmap[1];

        generate.setOnClickListener(v -> {
            String title = titleInput.getText().toString().trim();
            String subtitle = subtitleInput.getText().toString().trim();
            String game = gameInput.getText().toString().trim();

            if (title.isEmpty()) {
                toast("Main Title লিখো");
                return;
            }

            int theme = themeSpinner.getSelectedItemPosition();

            generated[0] = makeThumbnailBitmap(
                title,subtitle,game,theme
            );

            preview.setImageBitmap(generated[0]);
            save.setEnabled(true);
            toast("Thumbnail Preview তৈরি হয়েছে");
        });

        save.setOnClickListener(v -> {
            if (generated[0] == null) {
                toast("আগে Preview তৈরি করো");
                return;
            }

            try {
                String path = MediaStore.Images.Media.insertImage(
                    getContentResolver(),
                    generated[0],
                    "PRIME_ARENA_THUMBNAIL",
                    "PRIME ARENA Broadcast Thumbnail"
                );

                if (path != null) {
                    toast("Thumbnail Gallery-তে Save হয়েছে");
                } else {
                    toast("Save করা যায়নি");
                }
            } catch (Exception e) {
                toast("Save Error: "+e.getMessage());
            }
        });
    }

    private Bitmap makeThumbnailBitmap(
        String title,String subtitle,String game,int theme
    ) {
        int width = 1280;
        int height = 720;

        Bitmap bitmap = Bitmap.createBitmap(
            width,height,Bitmap.Config.ARGB_8888
        );

        Canvas canvas = new Canvas(bitmap);

        int background = Color.rgb(8,8,14);
        int accent = RED;
        int secondary = GOLD;

        if (theme == 1) {
            background = Color.rgb(35,4,12);
            accent = Color.rgb(180,0,25);
        } else if (theme == 2) {
            background = Color.rgb(15,13,5);
            accent = GOLD;
            secondary = Color.WHITE;
        }

        canvas.drawColor(background);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(accent);

        Path left = new Path();
        left.moveTo(0,0);
        left.lineTo(390,0);
        left.lineTo(220,height);
        left.lineTo(0,height);
        left.close();
        canvas.drawPath(left,paint);

        paint.setColor(secondary);
        paint.setStrokeWidth(10);
        canvas.drawLine(0,height-22,width,height-22,paint);

        paint.setColor(Color.rgb(30,30,42));
        canvas.drawCircle(1050,160,190,paint);

        paint.setColor(accent);
        canvas.drawCircle(1050,160,155,paint);

        paint.setColor(Color.BLACK);
        paint.setAlpha(150);
        canvas.drawCircle(1050,160,125,paint);

        paint.setAlpha(255);
        paint.setColor(secondary);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(
            "sans-serif-black",Typeface.BOLD
        ));
        paint.setTextSize(95);
        canvas.drawText("LIVE",1050,190,paint);

        paint.setTextAlign(Paint.Align.LEFT);
        paint.setColor(Color.WHITE);
        paint.setTextSize(76);
        drawFittedText(canvas,paint,title,90,360,1080);

        paint.setColor(secondary);
        paint.setTextSize(48);
        canvas.drawText(subtitle,90,455,paint);

        paint.setColor(Color.LTGRAY);
        paint.setTextSize(38);
        canvas.drawText(game,90,535,paint);

        paint.setColor(Color.WHITE);
        paint.setTextSize(30);
        canvas.drawText(
            "PRIME ARENA BROADCAST",
            90,650,paint
        );

        return bitmap;
    }

    private void drawFittedText(
        Canvas canvas,Paint paint,String text,
        float x,float y,float maxWidth
    ) {
        if (text == null) text = "";

        float size = paint.getTextSize();

        while (paint.measureText(text) > maxWidth && size > 25) {
            size -= 3;
            paint.setTextSize(size);
        }
    // ORGANIZATION CASTER DESK

    private void organizationCasterDesk() {
        activeTab = "CASTER";

        if (!hasAccess()) {
            loginScreen();
            return;
        }

        startPage("PRIME ARENA • CASTER DESK");

        card("ORGANIZATION PROFILE",
            "Manage your organization and caster information.", GOLD);

        EditText orgName = input("Organization name", false);
        EditText casterName = input("Caster name", false);
        EditText casterTitle = input("Caster title", false);
        EditText casterPhoto = input("Caster photo URL", false);

        Button save = button("SAVE PROFILE", RED, page);

        organizationRef().get().addOnSuccessListener(snap -> {
            orgName.setText(readText(snap, "name"));
            casterName.setText(readText(snap, "casterName"));
            casterTitle.setText(readText(snap, "casterTitle"));
            casterPhoto.setText(readText(snap, "casterPhoto"));
        });

        save.setOnClickListener(v -> {
            Map<String,Object> data = new HashMap<>();
            data.put("name", orgName.getText().toString().trim());
            data.put("casterName", casterName.getText().toString().trim());
            data.put("casterTitle", casterTitle.getText().toString().trim());
            data.put("casterPhoto", casterPhoto.getText().toString().trim());

            organizationRef().updateChildren(data)
                .addOnSuccessListener(a -> toast("Profile saved"))
                .addOnFailureListener(e -> toast("Profile save failed"));
        });
    }

    // ACCOUNT SCREEN

    private void accountScreen() {
        activeTab = "ACCOUNT";

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            loginScreen();
            return;
        }

        startPage("MY ACCOUNT");
        addOwnerCard();

        card("EMAIL",
            user.getEmail() == null ? "Not available" : user.getEmail(),
            GOLD);

        card("ACCOUNT TYPE",
            isAdmin() ? "ADMINISTRATOR" : "USER", RED);

        Button share = button("SHARE APP", GOLD, page);
        share.setOnClickListener(v -> shareApp());

        Button logout = button("LOG OUT", RED, page);
        logout.setOnClickListener(v -> {
            auth.signOut();
            loginScreen();
        });
    }

    // SHARE APP

    private void shareApp() {
        try {
            String apkLink =
                "https://github.com/mdnahid0988sy/VEXOIC-ANDROID/releases/latest/download/app-debug.apk";

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");

            shareIntent.putExtra(
                Intent.EXTRA_SUBJECT,
                "PRIME ARENA BROADCAST"
            );

            shareIntent.putExtra(
                Intent.EXTRA_TEXT,
                "PRIME ARENA BROADCAST\n\nDownload latest APK:\n"
                + apkLink
            );

            startActivity(Intent.createChooser(
                shareIntent, "Share PRIME ARENA BROADCAST"
            ));

        } catch (Exception e) {
            toast("Share করা যায়নি");
        }
    }

    // THUMBNAIL MAKER

    private void thumbnailMaker() {
        startPage("THUMBNAIL MAKER");

        EditText titleInput = input("Thumbnail title", false);
        EditText subtitleInput = input("Subtitle", false);

        Button create = button("CREATE THUMBNAIL", RED, page);

        ImageView preview = new ImageView(this);
        preview.setBackground(shape(CARD, GOLD));
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);

        LinearLayout.LayoutParams previewParams =
            new LinearLayout.LayoutParams(-1, dp(210));

        previewParams.topMargin = dp(12);
        page.addView(preview, previewParams);

        create.setOnClickListener(v -> {
            String title = titleInput.getText().toString().trim();
            String subtitle = subtitleInput.getText().toString().trim();

            if (title.isEmpty()) {
                toast("Thumbnail title লিখো");
                return;
            }

            Bitmap bitmap = Bitmap.createBitmap(
                1280, 720, Bitmap.Config.ARGB_8888
            );

            Canvas canvas = new Canvas(bitmap);
            canvas.drawColor(Color.rgb(12, 12, 20));

            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            paint.setColor(RED);
            canvas.drawRect(0, 0, 1280, 18, paint);
            canvas.drawRect(0, 702, 1280, 720, paint);

            paint.setColor(GOLD);
            paint.setTextSize(55);
            paint.setTypeface(Typeface.create(
                "sans-serif-black", Typeface.BOLD
            ));

            canvas.drawText("PRIME ARENA", 65, 120, paint);

            paint.setColor(WHITE);
            paint.setTextSize(88);
            paint.setTextAlign(Paint.Align.CENTER);

            drawFittedText(
                canvas, title, paint,
                640, 390, 1100, 105
            );

            paint.setColor(GOLD);
            paint.setTextSize(42);

            canvas.drawText(subtitle, 640, 490, paint);

            preview.setImageBitmap(bitmap);

            Button download =
                button("SAVE THUMBNAIL", GOLD, page);

            download.setOnClickListener(saveView -> {
                try {
                    String fileName =
                        "PRIME_ARENA_" + System.currentTimeMillis() + ".png";

                    android.content.ContentValues values =
                        new android.content.ContentValues();

                    values.put(
                        MediaStore.Images.Media.DISPLAY_NAME,
                        fileName
                    );

                    values.put(
                        MediaStore.Images.Media.MIME_TYPE,
                        "image/png"
                    );

                    if (Build.VERSION.SDK_INT >= 29) {
                        values.put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "Pictures/PrimeArena"
                        );
                    }

                    Uri uri = getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        values
                    );

                    if (uri == null) {
                        toast("Image save failed");
                        return;
                    }

                    java.io.OutputStream output =
                        getContentResolver().openOutputStream(uri);

                    if (output != null) {
                        bitmap.compress(
                            Bitmap.CompressFormat.PNG,
                            100,
                            output
                        );
                        output.close();
                        toast("Thumbnail saved successfully");
                    }

                } catch (Exception e) {
                    toast("Save failed: " + e.getMessage());
                }
            });
        });
    }


        canvas.drawText(text,x,y,paint);
    }
}
