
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
import java.io.InputStream;
import java.io.OutputStream;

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

    // PAGE + PREMIUM BOTTOM NAVIGATION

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
                new LinearLayout.LayoutParams(-1,dp(72)));
        }

        setContentView(root);
    }

    private LinearLayout createBottomNavigation() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(0);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(5),dp(7),dp(5),dp(7));
        nav.setBackground(shape(Color.rgb(15,15,21),GOLD));

        addNavItem(nav,"⌂","HOME",() -> {
            if (isAdmin()) adminDashboard();
            else userDashboard();
        });

        addNavItem(nav,"●","BROADCAST",() -> broadcastStudio());
        addNavItem(nav,"♛","CASTER",() -> organizationCasterDesk());
        addNavItem(nav,"◈","OVERLAY",() -> overlayControlScreen());
        addNavItem(nav,"☻","ACCOUNT",() -> accountScreen());

        return nav;
    }

    private void addNavItem(
        LinearLayout nav,
        String symbol,
        String tab,
        Runnable action
    ) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(1);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(2),dp(5),dp(2),dp(5));

        boolean selected = activeTab.equals(tab);

        item.setBackground(shape(
            selected ? Color.rgb(65,12,20) : Color.rgb(20,20,27),
            selected ? GOLD : Color.rgb(55,55,65)
        ));

        TextView icon = label(
            symbol,20,selected ? GOLD : Color.LTGRAY
        );
        icon.setGravity(Gravity.CENTER);

        TextView name = label(
            tab,9,selected ? WHITE : Color.LTGRAY
        );
        name.setGravity(Gravity.CENTER);

        item.addView(icon);
        item.addView(name);

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(0,-1,1);

        lp.setMargins(dp(2),0,dp(2),0);
        nav.addView(item,lp);

        item.setOnClickListener(v -> action.run());
    }

    // APP OWNER PROFILE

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
            InputStream stream = getAssets().open("owner_photo.jpg");
            Bitmap bitmap = BitmapFactory.decodeStream(stream);
            stream.close();

            if (bitmap != null) ownerPhoto.setImageBitmap(bitmap);

        } catch (Exception e) {
            ownerPhoto.setImageResource(
                android.R.drawable.ic_menu_camera
            );
        }

        TextView ownerName = label("MD NAHID",23,WHITE);
        ownerName.setGravity(Gravity.CENTER);
        ownerCard.addView(ownerName);

        TextView brand = label("PRIME BRODCAST STUDIO",11,GOLD);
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
                "PRIME Overlay URL",getOverlayUrl()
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
        startPage("♛ PRIME BRODCAST STUDIO");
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

        startPage("PRIME BRODCAST STUDIO");
        addOwnerCard();
        addInstallButton();

        card("WELCOME BACK",u.getEmail(),RED);
        card("YOUR ACCESS",
            "PERSONAL BROADCAST • CASTER • 12 TEAM THUMBNAIL TOOLS",GOLD);

        Button thumbnail = button("OPEN 12 TEAM THUMBNAIL MAKER",RED,page);
        thumbnail.setOnClickListener(v -> thumbnailMaker());

        card("QUICK GUIDE",
            "HOME • BROADCAST • CASTER • OVERLAY • ACCOUNT",GOLD);
    }

    // ADMIN DASHBOARD

    private void adminDashboard() {
        activeTab = "HOME";

        if (!isAdmin()) {
            userDashboard();
            return;
        }

        startPage("PRIME BRODCAST STUDIO • ADMIN");
        addOwnerCard();
        addInstallButton();

        card("ADMIN CONTROL CENTER",
            "Administrator account • All broadcast tools enabled",GOLD);

        Button thumbnail = button("OPEN 12 TEAM THUMBNAIL MAKER",RED,page);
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
            toast("PRIME-এর Display over other apps অনুমতি চালু করো");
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

        startPage("PRIME BRODCAST STUDIO");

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

    // MATCH SETTINGS

    private void addMatchControls() {
        card("MATCH SETTINGS", "Select game and map", GOLD);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(0);

        Spinner gameSpinner = new Spinner(this);
        Spinner mapSpinner = new Spinner(this);

        String[] games = {
            "Game 1", "Game 2", "Game 3",
            "Game 4", "Game 5", "Game 6"
        };

        String[] maps = {
            "Bermuda", "Purgatory", "Kalahari",
            "Nexterra", "Solara"
        };

        ArrayAdapter<String> gameAdapter =
            new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, games);

        ArrayAdapter<String> mapAdapter =
            new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, maps);

        gameSpinner.setAdapter(gameAdapter);
        mapSpinner.setAdapter(mapAdapter);

        row.addView(gameSpinner,
            new LinearLayout.LayoutParams(0, dp(50), 1));

        row.addView(mapSpinner,
            new LinearLayout.LayoutParams(0, dp(50), 1));

        page.addView(row);

        Button saveSettings =
            button("SAVE MATCH SETTINGS", GOLD, page);

        saveSettings.setOnClickListener(v -> {
            Map<String,Object> data = new HashMap<>();
            data.put("game", gameSpinner.getSelectedItem().toString());
            data.put("map", mapSpinner.getSelectedItem().toString());
            data.put("updatedAt", System.currentTimeMillis());

            matchInfoRef().updateChildren(data)
                .addOnSuccessListener(a ->
                    toast("Match settings saved"))
                .addOnFailureListener(e ->
                    toast("Settings save failed: " + e.getMessage()));
        });

        matchInfoRef().get().addOnSuccessListener(snap -> {
            String savedGame = readText(snap, "game");
            String savedMap = readText(snap, "map");

            int gi = Arrays.asList(games).indexOf(savedGame);
            int mi = Arrays.asList(maps).indexOf(savedMap);

            if (gi >= 0) gameSpinner.setSelection(gi);
            if (mi >= 0) mapSpinner.setSelection(mi);
        });
    }

    // LOAD 12 TEAMS

    private void loadTeams() {
        if (status != null) status.setText("Loading teams...");

        myTeams().get().addOnSuccessListener(snapshot -> {
            teams.clear();

            for (int i = 0; i < 12; i++) {
                Team team = new Team();
                DataSnapshot item = snapshot.child(String.valueOf(i));

                team.name = readText(item, "name");
                team.logo = readText(item, "logo");

                Long kills = item.child("kills").getValue(Long.class);
                team.kills = kills == null ? 0 : kills.intValue();

                Boolean eliminated =
                    item.child("eliminated").getValue(Boolean.class);

                team.eliminated =
                    eliminated != null && eliminated;

                if (team.name.isEmpty()) {
                    team.name = "TEAM " + (i + 1);
                }

                teams.add(team);
            }

            if (status != null) {
                status.setText("12 Teams Loaded Successfully");
            }

            renderTeams();

        }).addOnFailureListener(e -> {
            if (status != null) status.setText("Team loading failed");
            toast("Firebase error: " + e.getMessage());
        });
    }

    // RENDER TEAM CARDS

    private void renderTeams() {
        if (teamList == null) return;

        teamList.removeAllViews();

        for (int i = 0; i < teams.size(); i++) {
            final int index = i;
            Team team = teams.get(i);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(1);
            box.setPadding(dp(12), dp(10), dp(12), dp(10));
            box.setBackground(shape(CARD, GOLD));

            LinearLayout.LayoutParams boxParams =
                new LinearLayout.LayoutParams(-1, -2);

            boxParams.topMargin = dp(10);
            teamList.addView(box, boxParams);

            box.addView(label("TEAM " + (i + 1), 16, GOLD));

            EditText nameInput = new EditText(this);
            nameInput.setSingleLine(true);
            nameInput.setText(team.name);
            nameInput.setHint("Team name");
            nameInput.setTextColor(WHITE);
            nameInput.setHintTextColor(Color.LTGRAY);
            nameInput.setBackground(shape(BG, 0));

            box.addView(nameInput,
                new LinearLayout.LayoutParams(-1, dp(48)));

            EditText logoInput = new EditText(this);
            logoInput.setSingleLine(true);
            logoInput.setText(team.logo);
            logoInput.setHint("Team logo image URL");
            logoInput.setTextColor(WHITE);
            logoInput.setHintTextColor(Color.LTGRAY);
            logoInput.setBackground(shape(BG, 0));

            LinearLayout.LayoutParams logoParams =
                new LinearLayout.LayoutParams(-1,dp(45));
            logoParams.topMargin = dp(5);
            box.addView(logoInput,logoParams);

            box.addView(label("KILLS: " + team.kills, 18, WHITE));

            box.addView(label(
                team.eliminated ? "ELIMINATED" : "ACTIVE",
                13,
                team.eliminated ? RED : GOLD
            ));

            LinearLayout controls = new LinearLayout(this);
            controls.setOrientation(0);
            box.addView(controls);

            Button minus = smallButton("− KILL", CARD, controls);
            Button plus = smallButton("+ KILL", RED, controls);
            Button eliminate = smallButton("ELIMINATE", GOLD, controls);

            Button saveName = button("SAVE TEAM DETAILS", CARD, box);

            minus.setOnClickListener(v -> {
                if (teams.get(index).kills > 0) {
                    teams.get(index).kills--;
                    updateTeam(index);
                    renderTeams();
                }
            });

            plus.setOnClickListener(v -> {
                teams.get(index).kills++;
                updateTeam(index);
                renderTeams();
            });

            eliminate.setOnClickListener(v -> {
                teams.get(index).eliminated =
                    !teams.get(index).eliminated;
                updateTeam(index);
                renderTeams();
            });

            saveName.setOnClickListener(v -> {
                String name = nameInput.getText().toString().trim();
                String logo = logoInput.getText().toString().trim();

                if (name.isEmpty()) {
                    toast("Team name লিখো");
                    return;
                }

                if (!logo.isEmpty() &&
                    !(logo.startsWith("https://") ||
                      logo.startsWith("http://"))) {
                    toast("Logo URL সঠিক নয়");
                    return;
                }

                teams.get(index).name = name;
                teams.get(index).logo = logo;

                updateTeam(index);
                renderTeams();
                toast("Team details saved");
            });
        }
    }

    // UPDATE ONE TEAM

    private void updateTeam(int index) {
        if (index < 0 || index >= teams.size()) return;

        Team team = teams.get(index);

        Map<String,Object> data = new HashMap<>();
        data.put("name", team.name);
        data.put("logo", team.logo);
        data.put("kills", team.kills);
        data.put("eliminated", team.eliminated);

        String key = String.valueOf(index);

        myTeams().child(key).updateChildren(data)
            .addOnFailureListener(e ->
                toast("Team update failed"));

        publicTeams().child(key).updateChildren(data)
            .addOnFailureListener(e ->
                toast("Public team update failed"));
    }

    // SAVE ALL TEAMS

    private void saveTeams() {
        Map<String,Object> all = new HashMap<>();

        for (int i = 0; i < teams.size(); i++) {
            Team team = teams.get(i);

            Map<String,Object> data = new HashMap<>();
            data.put("name", team.name);
            data.put("logo", team.logo);
            data.put("kills", team.kills);
            data.put("eliminated", team.eliminated);

            all.put(String.valueOf(i), data);
        }

        myTeams().setValue(all)
            .addOnSuccessListener(a -> {
                publicTeams().setValue(all)
                    .addOnSuccessListener(b ->
                        toast("All 12 teams saved"))
                    .addOnFailureListener(e ->
                        toast("Public save failed"));
            })
            .addOnFailureListener(e ->
                toast("Save failed: " + e.getMessage()));
    }

    // RESET MATCH

    private void resetMatch() {
        if (!isAdmin()) {
            toast("Only Admin can reset match");
            return;
        }

        new AlertDialog.Builder(this)
            .setTitle("RESET MATCH?")
            .setMessage("সব Team-এর Kill এবং Elimination reset হবে।")
            .setNegativeButton("CANCEL", (d,w) -> d.dismiss())
            .setPositiveButton("RESET", (d,w) -> {
                for (Team team : teams) {
                    team.kills = 0;
                    team.eliminated = false;
                }
                saveTeams();
                renderTeams();
                toast("Match reset completed");
            })
            .show();
    }

    // RESET FULL TOURNAMENT

    private void resetTournament() {
        if (!isAdmin()) {
            toast("Only Admin can reset tournament");
            return;
        }

        new AlertDialog.Builder(this)
            .setTitle("RESET TOURNAMENT?")
            .setMessage("সব 12 Team-এর data reset হবে।")
            .setNegativeButton("CANCEL", (d,w) -> d.dismiss())
            .setPositiveButton("RESET ALL", (d,w) -> {
                for (int i = 0; i < teams.size(); i++) {
                    Team team = teams.get(i);
                    team.name = "TEAM " + (i + 1);
                    team.logo = "";
                    team.kills = 0;
                    team.eliminated = false;
                }
                saveTeams();
                renderTeams();
                toast("Tournament reset completed");
            })
            .show();
    }


    // ORGANIZATION CASTER DESK + LIVE POINT TABLE

    private void organizationCasterDesk() {
        activeTab = "CASTER";

        if (!hasAccess()) {
            loginScreen();
            return;
        }

        startPage("PRIME BRODCAST STUDIO • CASTER");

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

        card("LIVE POINT TABLE",
            "Paste a direct PNG/JPG image URL to show it on the broadcast overlay.",
            GOLD);

        EditText pointTableUrl =
            input("Point table image URL (https://...)", false);

        publicBroadcastRef().child("pointTableUrl").get()
            .addOnSuccessListener(snap -> {
                String saved = snap.getValue(String.class);
                pointTableUrl.setText(saved == null ? "" : saved);
            });

        Button showPoints =
            button("SET POINT TABLE LIVE", RED, page);

        showPoints.setOnClickListener(v -> {
            String url = pointTableUrl.getText().toString().trim();

            if (!(url.startsWith("https://") ||
                  url.startsWith("http://"))) {
                toast("Enter a valid image URL first");
                return;
            }

            Map<String,Object> liveData = new HashMap<>();
            liveData.put("pointTableUrl", url);
            liveData.put("screenMode", "POINTS");

            publicBroadcastRef().updateChildren(liveData)
                .addOnSuccessListener(a ->
                    toast("Point table is now LIVE"))
                .addOnFailureListener(e ->
                    toast("Could not show point table"));
        });

        Button backMatch =
            button("BACK TO MATCH", GOLD, page);

        backMatch.setOnClickListener(v ->
            publicBroadcastRef().child("screenMode")
                .setValue("MATCH")
                .addOnSuccessListener(a -> toast("Back to match"))
                .addOnFailureListener(e -> toast("Could not switch screen"))
        );

        Button backCaster =
            button("BACK TO CASTER", CARD, page);

        backCaster.setOnClickListener(v ->
            publicBroadcastRef().child("screenMode")
                .setValue("CASTER")
                .addOnSuccessListener(a -> toast("Back to caster desk"))
                .addOnFailureListener(e -> toast("Could not switch screen"))
        );
    }

    // OVERLAY CONTROL SYSTEM

    private void overlayControlScreen() {
        activeTab = "OVERLAY";

        if (!hasAccess()) {
            loginScreen();
            return;
        }

        startPage("PRIME • OVERLAY CONTROL");

        card("LIVE OVERLAY SETTINGS",
            "Change your broadcast overlay design and publish it live.",
            GOLD);

        EditText orgName =
            input("Organization Name", false);

        EditText orgLogo =
            input("Organization Logo URL", false);

        EditText footer =
            input("Footer Text", false);

        card("SCOREBOARD POSITION",
            "Select where the scoreboard will appear.", GOLD);

        String[] positions = {
            "TOP RIGHT",
            "MIDDLE RIGHT",
            "BOTTOM RIGHT",
            "TOP LEFT",
            "MIDDLE LEFT",
            "BOTTOM LEFT"
        };

        Spinner positionSpinner = new Spinner(this);

        ArrayAdapter<String> positionAdapter =
            new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                positions);

        positionSpinner.setAdapter(positionAdapter);
        page.addView(positionSpinner,
            new LinearLayout.LayoutParams(-1, dp(50)));

        card("SCOREBOARD SIZE",
            "Choose the scoreboard display size.", GOLD);

        String[] sizes = {
            "SMALL",
            "NORMAL",
            "LARGE"
        };

        Spinner sizeSpinner = new Spinner(this);

        ArrayAdapter<String> sizeAdapter =
            new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                sizes);

        sizeSpinner.setAdapter(sizeAdapter);
        page.addView(sizeSpinner,
            new LinearLayout.LayoutParams(-1, dp(50)));

        DatabaseReference settingsRef =
            publicBroadcastRef().child("overlaySettings");

        settingsRef.get().addOnSuccessListener(snap -> {
            orgName.setText(readText(snap, "organizationName"));
            orgLogo.setText(readText(snap, "organizationLogo"));
            footer.setText(readText(snap, "footerText"));

            String savedPosition =
                readText(snap, "scoreboardPosition");

            String savedSize =
                readText(snap, "scoreboardSize");

            int pi = Arrays.asList(positions).indexOf(savedPosition);
            int si = Arrays.asList(sizes).indexOf(savedSize);

            if (pi >= 0) positionSpinner.setSelection(pi);
            if (si >= 0) sizeSpinner.setSelection(si);
        });

        Button save = button(
            "SAVE & PUBLISH OVERLAY", RED, page
        );

        save.setOnClickListener(v -> {
            String name = orgName.getText().toString().trim();
            String logo = orgLogo.getText().toString().trim();
            String footerText = footer.getText().toString().trim();

            if (name.isEmpty()) {
                toast("Organization name লিখো");
                return;
            }

            if (!logo.isEmpty() &&
                !(logo.startsWith("https://") ||
                  logo.startsWith("http://"))) {
                toast("Logo URL সঠিক নয়");
                return;
            }

            Map<String,Object> data = new HashMap<>();
            data.put("organizationName", name);
            data.put("organizationLogo", logo);
            data.put("footerText", footerText);
            data.put("scoreboardPosition",
                positionSpinner.getSelectedItem().toString());
            data.put("scoreboardSize",
                sizeSpinner.getSelectedItem().toString());
            data.put("updatedAt", System.currentTimeMillis());

            save.setEnabled(false);

            settingsRef.setValue(data)
                .addOnSuccessListener(a -> {
                    save.setEnabled(true);
                    toast("Overlay settings published!");
                })
                .addOnFailureListener(e -> {
                    save.setEnabled(true);
                    toast("Publish failed: " + e.getMessage());
                });
        });

        Button open = button("OPEN MY LIVE OVERLAY", GOLD, page);
        open.setOnClickListener(v -> openOfficialOverlay());

        Button copy = button("COPY LIVE OVERLAY URL", CARD, page);
        copy.setOnClickListener(v -> copyOverlayUrl());

        card("IMPORTANT",
            "Settings Firebase-এ সংরক্ষণ হবে। ওয়েব Overlay-তেও এই settings পড়ার কোড থাকতে হবে।",
            GOLD);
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
                "PRIME BRODCAST STUDIO"
            );

            shareIntent.putExtra(
                Intent.EXTRA_TEXT,
                "PRIME BRODCAST STUDIO\n\nDownload latest APK:\n"
                + apkLink
            );

            startActivity(Intent.createChooser(
                shareIntent, "Share PRIME BRODCAST STUDIO"
            ));

        } catch (Exception e) {
            toast("Share করা যায়নি");
        }
    }

    // 12 TEAM THUMBNAIL MAKER

    private void thumbnailMaker() {
        startPage("12 TEAM THUMBNAIL MAKER");

        card("TOURNAMENT THUMBNAIL",
            "১২টি টিমের নাম ও লোগো দিয়ে প্রিমিয়াম ম্যাচ থাম্বনেইল তৈরি করো।",
            GOLD);

        EditText tournamentInput =
            input("Tournament name", false);

        EditText matchInput =
            input("Match number (Example: MATCH 01)", false);

        EditText titleInput =
            input("Main thumbnail title", false);

        EditText subtitleInput =
            input("Subtitle / Date", false);

        LinearLayout teamInputs = new LinearLayout(this);
        teamInputs.setOrientation(1);

        LinearLayout.LayoutParams teamInputParams =
            new LinearLayout.LayoutParams(-1,-2);

        teamInputParams.topMargin = dp(10);
        page.addView(teamInputs,teamInputParams);

        EditText[] teamNames = new EditText[12];
        EditText[] teamLogos = new EditText[12];

        for (int i = 0; i < 12; i++) {
            final int index = i;

            LinearLayout teamCard = new LinearLayout(this);
            teamCard.setOrientation(1);
            teamCard.setPadding(dp(10),dp(8),dp(10),dp(8));
            teamCard.setBackground(shape(CARD,GOLD));

            LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1,-2);
            lp.topMargin = dp(7);

            teamInputs.addView(teamCard,lp);

            teamCard.addView(label(
                "TEAM " + (i + 1),15,GOLD
            ));

            teamNames[i] = new EditText(this);
            teamNames[i].setSingleLine(true);
            teamNames[i].setHint("Team " + (i + 1) + " name");
            teamNames[i].setTextColor(WHITE);
            teamNames[i].setHintTextColor(Color.LTGRAY);
            teamNames[i].setBackground(shape(BG,0));
            teamCard.addView(teamNames[i],
                new LinearLayout.LayoutParams(-1,dp(45)));

            teamLogos[i] = new EditText(this);
            teamLogos[i].setSingleLine(true);
            teamLogos[i].setHint("Team " + (i + 1) + " logo URL");
            teamLogos[i].setTextColor(WHITE);
            teamLogos[i].setHintTextColor(Color.LTGRAY);
            teamLogos[i].setBackground(shape(BG,0));

            LinearLayout.LayoutParams logoLp =
                new LinearLayout.LayoutParams(-1,dp(45));
            logoLp.topMargin = dp(5);
            teamCard.addView(teamLogos[i],logoLp);
        }

        TextView loadStatus =
            label("Firebase থেকে ১২ টিমের তথ্য লোড হচ্ছে...",12,GOLD);
        page.addView(loadStatus);

        // Load saved team names and logo URLs from Firebase.
        myTeams().get().addOnSuccessListener(snapshot -> {
            for (int i = 0; i < 12; i++) {
                DataSnapshot item =
                    snapshot.child(String.valueOf(i));

                String savedName = readText(item,"name");
                String savedLogo = readText(item,"logo");

                teamNames[i].setText(
                    savedName.isEmpty() ? "TEAM " + (i + 1) : savedName
                );

                teamLogos[i].setText(savedLogo);
            }

            loadStatus.setText("১২টি টিমের তথ্য লোড হয়েছে।");
        }).addOnFailureListener(e -> {
            loadStatus.setText("Firebase থেকে তথ্য লোড হয়নি।");
        });

        ImageView preview = new ImageView(this);
        preview.setBackground(shape(CARD,GOLD));
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);

        LinearLayout.LayoutParams previewParams =
            new LinearLayout.LayoutParams(-1,dp(210));

        previewParams.topMargin = dp(14);
        page.addView(preview,previewParams);

        Button create =
            button("CREATE 12 TEAM THUMBNAIL",RED,page);

        create.setOnClickListener(v -> {
            String tournament =
                tournamentInput.getText().toString().trim();

            String match =
                matchInput.getText().toString().trim();

            String title =
                titleInput.getText().toString().trim();

            String subtitle =
                subtitleInput.getText().toString().trim();

            if (title.isEmpty()) {
                toast("Thumbnail title লিখো");
                return;
            }

            Team[] thumbnailTeams = new Team[12];

            for (int i = 0; i < 12; i++) {
                Team team = new Team();

                team.name = teamNames[i].getText()
                    .toString().trim();

                team.logo = teamLogos[i].getText()
                    .toString().trim();

                if (team.name.isEmpty()) {
                    team.name = "TEAM " + (i + 1);
                }

                if (!team.logo.isEmpty() &&
                    !(team.logo.startsWith("https://") ||
                      team.logo.startsWith("http://"))) {
                    toast("TEAM " + (i + 1) + " এর Logo URL সঠিক নয়");
                    return;
                }

                thumbnailTeams[i] = team;
            }

            create.setEnabled(false);
            create.setText("CREATING...");

            // Logo images are downloaded in the background.
            new Thread(() -> {
                Bitmap[] logos = new Bitmap[12];

                for (int i = 0; i < 12; i++) {
                    String url = thumbnailTeams[i].logo;

                    if (url.isEmpty()) continue;

                    try {
                        URL imageUrl = new URL(url);
                        InputStream stream =
                            imageUrl.openStream();

                        logos[i] =
                            BitmapFactory.decodeStream(stream);

                        stream.close();

                    } catch (Exception ignored) {
                        logos[i] = null;
                    }
                }

                Bitmap bitmap = Bitmap.createBitmap(
                    1280,720,Bitmap.Config.ARGB_8888
                );

                Canvas canvas = new Canvas(bitmap);
                canvas.drawColor(Color.rgb(9,9,16));

                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

                // Background decorative panels.
                paint.setColor(Color.rgb(24,18,25));
                canvas.drawRect(0,0,1280,720,paint);

                paint.setColor(Color.rgb(40,12,20));
                canvas.drawRect(0,0,1280,160,paint);

                // Red and gold frame.
                paint.setColor(RED);
                canvas.drawRect(0,0,1280,12,paint);
                canvas.drawRect(0,708,1280,720,paint);

                paint.setColor(GOLD);
                canvas.drawRect(0,12,1280,18,paint);

                // Tournament heading.
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTypeface(Typeface.create(
                    "sans-serif-black",Typeface.BOLD
                ));
                paint.setColor(GOLD);
                paint.setTextSize(42);

                String tournamentName =
                    tournament.isEmpty()
                    ? "PRIME BRODCAST STUDIO"
                    : tournament.toUpperCase(Locale.US);

                drawFittedText(
                    canvas,tournamentName,paint,
                    640,75,1120,42
                );

                paint.setColor(WHITE);
                paint.setTextSize(60);

                drawFittedText(
                    canvas,title.toUpperCase(Locale.US),
                    paint,640,145,1150,60
                );

                // Match label.
                paint.setColor(GOLD);
                paint.setTextSize(25);

                String matchLabel =
                    match.isEmpty() ? "LIVE TOURNAMENT" : match;

                canvas.drawText(
                    matchLabel.toUpperCase(Locale.US),
                    640,190,paint
                );

                // Draw 12 team cards in 4 columns × 3 rows.
                int startX = 55;
                int startY = 225;
                int cardW = 275;
                int cardH = 135;
                int gapX = 20;
                int gapY = 20;

                for (int i = 0; i < 12; i++) {
                    int col = i % 4;
                    int row = i / 4;

                    int x = startX + col * (cardW + gapX);
                    int y = startY + row * (cardH + gapY);

                    paint.setColor(Color.rgb(28,28,39));
                    canvas.drawRoundRect(
                        x,y,x+cardW,y+cardH,
                        16,16,paint
                    );

                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(3);
                    paint.setColor(GOLD);

                    canvas.drawRoundRect(
                        x,y,x+cardW,y+cardH,
                        16,16,paint
                    );

                    paint.setStyle(Paint.Style.FILL);

                    // Team number.
                    paint.setTextAlign(Paint.Align.LEFT);
                    paint.setTypeface(Typeface.create(
                        "sans-serif-black",Typeface.BOLD
                    ));
                    paint.setTextSize(20);
                    paint.setColor(GOLD);

                    canvas.drawText(
                        String.format(Locale.US,"%02d",i+1),
                        x+14,y+28,paint
                    );

                    // Team logo.
                    Bitmap logo = logos[i];

                    if (logo != null) {
                        RectF logoRect = new RectF(
                            x+12,y+40,x+88,y+116
                        );

                        paint.setColor(WHITE);
                        paint.setFilterBitmap(true);

                        canvas.drawBitmap(
                            logo,null,logoRect,paint
                        );

                    } else {
                        paint.setColor(Color.rgb(55,55,65));

                        canvas.drawRoundRect(
                            x+12,y+40,x+88,y+116,
                            10,10,paint
                        );

                        paint.setColor(GOLD);
                        paint.setTextAlign(Paint.Align.CENTER);
                        paint.setTextSize(29);

                        canvas.drawText(
                            "★",x+50,y+88,paint
                        );
                    }

                    // Team name.
                    paint.setTextAlign(Paint.Align.CENTER);
                    paint.setColor(WHITE);
                    paint.setTextSize(25);

                    drawFittedText(
                        canvas,
                        thumbnailTeams[i].name.toUpperCase(Locale.US),
                        paint,
                        x+185,y+85,
                        175,27
                    );

                    paint.setColor(GOLD);
                    paint.setTextSize(13);

                    canvas.drawText(
                        "TEAM " + (i+1),
                        x+185,y+111,paint
                    );
                }

                // Footer text.
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setColor(GOLD);
                paint.setTextSize(22);

                String footer = subtitle.isEmpty()
                    ? "OFFICIAL TOURNAMENT BROADCAST"
                    : subtitle;

                drawFittedText(
                    canvas,footer,paint,
                    640,685,1150,22
                );

                runOnUiThread(() -> {
                    preview.setImageBitmap(bitmap);
                    create.setEnabled(true);
                    create.setText("CREATE 12 TEAM THUMBNAIL");

                    Button save = button(
                        "SAVE THUMBNAIL PNG",
                        GOLD,
                        page
                    );

                    save.setOnClickListener(saveView -> {
                        try {
                            String fileName =
                                "PRIME_12_TEAM_" +
                                System.currentTimeMillis() + ".png";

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
                                    "Pictures/PrimeBrodcastStudio"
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

                            OutputStream output =
                                getContentResolver().openOutputStream(uri);

                            if (output != null) {
                                bitmap.compress(
                                    Bitmap.CompressFormat.PNG,
                                    100,
                                    output
                                );

                                output.close();
                                toast("12 Team Thumbnail saved!");
                            }

                        } catch (Exception e) {
                            toast("Save failed: " + e.getMessage());
                        }
                    });
                });

            }).start();
        });
    }

    // FIT TEXT INSIDE THUMBNAIL

    private void drawFittedText(
        Canvas canvas,
        String text,
        Paint paint,
        float x,
        float y,
        float maxWidth,
        float maxTextSize
    ) {
        if (text == null) text = "";

        float originalSize = paint.getTextSize();
        float size = maxTextSize;

        paint.setTextSize(size);

        while (size > 18 && paint.measureText(text) > maxWidth) {
            size -= 2;
            paint.setTextSize(size);
        }

        canvas.drawText(text,x,y,paint);
        paint.setTextSize(originalSize);
    }

}
