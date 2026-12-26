
package com.vexoic.broadcast;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

public class MainActivity extends Activity {

    private static final String ADMIN_UID =
            "m3fZtpCcXibxOwCQK7sgXURSvFz2";

    private static final String DB_URL =
            "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private final int BG = Color.rgb(9, 9, 15);
    private final int CARD = Color.rgb(24, 24, 34);
    private final int RED = Color.rgb(220, 30, 48);
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.rgb(165, 165, 180);

    private FirebaseAuth auth;
    private DatabaseReference db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseDatabase.getInstance(DB_URL).getReference();

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) login();
        else openHome(user);
    }

    private int dp(int n) {
        return (int)(n * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable bg(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(16));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private LinearLayout layout() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private TextView label(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(6), dp(8), dp(6), dp(8));
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void gap(LinearLayout l, int h) {
        View v = new View(this);
        l.addView(v, new LinearLayout.LayoutParams(1, dp(h)));
    }

    private Button makeButton(String title) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextColor(WHITE);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTypeface(null, Typeface.BOLD);
        b.setBackground(bg(RED, RED));
        return b;
    }

    private void addButton(LinearLayout l, Button b) {
        l.addView(b, new LinearLayout.LayoutParams(
                -1, dp(54)));
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private EditText field(String hint, boolean password) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextColor(WHITE);
        e.setHintTextColor(MUTED);
        e.setTextSize(15);
        e.setPadding(dp(15), 0, dp(15), 0);
        e.setBackground(bg(CARD, MUTED));

        e.setInputType(password
                ? 129 : 33);

        return e;
    }

    private void show(LinearLayout page) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);
        setContentView(scroll);
    }

    private LinearLayout newPage() {
        LinearLayout p = layout();
        p.setPadding(dp(20), dp(24), dp(20), dp(30));
        p.setBackgroundColor(BG);
        return p;
    }

    private void login() {
        LinearLayout p = newPage();
        p.setGravity(Gravity.CENTER_HORIZONTAL);

        gap(p, 35);
        p.addView(label("♛", 48, RED));
        p.addView(label("VEXOIC", 34, WHITE));
        p.addView(label("ESPORTS BROADCAST SYSTEM", 12, MUTED));

        gap(p, 35);

        EditText email = field("Email address", false);
        p.addView(email, new LinearLayout.LayoutParams(-1, dp(55)));

        gap(p, 12);

        EditText pass = field("Password", true);
        p.addView(pass, new LinearLayout.LayoutParams(-1, dp(55)));

        gap(p, 20);

        Button login = makeButton("LOGIN");
        addButton(p, login);

        login.setOnClickListener(v -> {
            String e = email.getText().toString().trim();
            String pw = pass.getText().toString();

            if (e.isEmpty() || pw.length() < 6) {
                toast("Enter valid email and password");
                return;
            }

            login.setEnabled(false);

            auth.signInWithEmailAndPassword(e, pw)
                    .addOnCompleteListener(task -> {
                        login.setEnabled(true);
                        if (task.isSuccessful()) {
                            openHome(auth.getCurrentUser());
                        } else {
                            toast("Login failed");
                        }
                    });
        });

        gap(p, 12);

        Button create = makeButton("CREATE ACCOUNT");
        create.setBackground(bg(CARD, RED));
        addButton(p, create);

        create.setOnClickListener(v -> {
            String e = email.getText().toString().trim();
            String pw = pass.getText().toString();

            if (e.isEmpty() || pw.length() < 6) {
                toast("Enter email and password");
                return;
            }

            create.setEnabled(false);

            auth.createUserWithEmailAndPassword(e, pw)
                    .addOnCompleteListener(task -> {
                        create.setEnabled(true);

                        if (task.isSuccessful()) {
                            FirebaseUser u = auth.getCurrentUser();
                            if (u != null) saveProfile(u);
                            openHome(u);
                        } else {
                            toast("Account creation failed");
                        }
                    });
        });

        gap(p, 25);
        p.addView(label("POWERED BY VEXOIC", 11, MUTED));

        show(p);
    }

    private void saveProfile(FirebaseUser user) {
        if (user == null) return;

        String uid = user.getUid();

        db.child("users").child(uid).child("email")
                .setValue(user.getEmail());

        db.child("users").child(uid).child("createdAt")
                .setValue(ServerValue.TIMESTAMP);
    }

    private void openHome(FirebaseUser user) {
        if (user == null) {
            login();
            return;
        }

        saveProfile(user);

        if (ADMIN_UID.equals(user.getUid())) {
            adminPanel(user);
        } else {
            userPanel(user);
        }
    }

    private void card(LinearLayout p, String title, String detail) {
        LinearLayout c = layout();
        c.setPadding(dp(14), dp(12), dp(14), dp(12));
        c.setBackground(bg(CARD, Color.rgb(65,65,78)));

        c.addView(label(title, 17, RED));
        c.addView(label(detail, 13, WHITE));

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(12);
        p.addView(c, lp);
    }

    private void userPanel(FirebaseUser user) {
        LinearLayout p = newPage();

        p.addView(label("♛ VEXOIC", 29, WHITE));
        p.addView(label("USER COMMAND CENTER", 12, RED));

        gap(p, 18);

        card(p, "WELCOME",
                user.getEmail() == null ? "VEXOIC User" : user.getEmail());

        card(p, "MEMBERSHIP",
                "Checking your membership status...");

        gap(p, 10);

        Button broadcast = makeButton("START BROADCAST");
        addButton(p, broadcast);

        broadcast.setOnClickListener(v ->
                toast("Live streaming service is not connected yet"));

        gap(p, 12);

        Button premium = makeButton("BUY PREMIUM");
        premium.setBackground(bg(CARD, RED));
        addButton(p, premium);

        premium.setOnClickListener(v -> premiumPage());

        gap(p, 12);

        Button history = makeButton("BROADCAST HISTORY");
        history.setBackground(bg(CARD, RED));
        addButton(p, history);

        history.setOnClickListener(v ->
                toast("No broadcast history available yet"));

        gap(p, 12);

        Button logout = makeButton("LOG OUT");
        addButton(p, logout);

        logout.setOnClickListener(v -> {
            auth.signOut();
            login();
        });

        show(p);
    }

    private void premiumPage() {
        LinearLayout p = newPage();

        p.addView(label("VEXOIC PREMIUM", 27, WHITE));
        p.addView(label("UNLOCK YOUR BROADCAST EXPERIENCE",
                12, RED));

        gap(p, 22);

        card(p, "7 DAYS PREMIUM", "৳160 / 7 Days");

        card(p, "30 DAYS PREMIUM", "৳300 / 30 Days");

        card(p, "FREE TRIAL", "2 Days - First time only");

        gap(p, 12);

        p.addView(label(
                "Premium activation requires payment verification by the administrator.",
                13, MUTED));

        Button back = makeButton("BACK TO DASHBOARD");
        addButton(p, back);

        back.setOnClickListener(v ->
                openHome(auth.getCurrentUser()));

        show(p);
    }

    private void adminPanel(FirebaseUser user) {
        LinearLayout p = newPage();

        p.addView(label("♛ VEXOIC", 30, WHITE));
        p.addView(label("ADMIN CONTROL CENTER", 15, RED));

        gap(p, 18);

        card(p, "ADMIN ACCOUNT",
                user.getEmail() == null ? "Administrator" : user.getEmail());

        card(p, "PREMIUM PLANS",
                "7 Days: ৳160\n30 Days: ৳300");

        TextView count = label("TOTAL USERS: Loading...", 17, WHITE);
        p.addView(count);

        db.child("users").get()
                .addOnSuccessListener(s ->
                        count.setText("TOTAL USERS: " +
                                s.getChildrenCount()))
                .addOnFailureListener(e ->
                        count.setText("USER COUNT UNAVAILABLE"));

        gap(p, 15);

        Button users = makeButton("VIEW USER LIST");
        addButton(p, users);

        users.setOnClickListener(v -> loadUsers(p));

        gap(p, 12);

        Button refresh = makeButton("REFRESH DASHBOARD");
        refresh.setBackground(bg(CARD, RED));
        addButton(p, refresh);

        refresh.setOnClickListener(v -> {
            count.setText("TOTAL USERS: Loading...");
            db.child("users").get()
                    .addOnSuccessListener(s ->
                            count.setText("TOTAL USERS: " +
                                    s.getChildrenCount()))
                    .addOnFailureListener(e ->
                            toast("Database error"));
        });

        gap(p, 12);

        Button logout = makeButton("LOG OUT");
        addButton(p, logout);

        logout.setOnClickListener(v -> {
            auth.signOut();
            login();
        });

        show(p);
    }

    private void loadUsers(LinearLayout p) {
        db.child("users").get()
                .addOnSuccessListener(snapshot -> {
                    StringBuilder result = new StringBuilder();

                    for (DataSnapshot child :
                            snapshot.getChildren()) {

                        String email = child.child("email")
                                .getValue(String.class);

                        result.append("\n")
                                .append(email == null
                                        ? "Unknown user" : email)
                                .append("\n");
                    }

                    if (result.length() == 0) {
                        result.append("No users found");
                    }

                    TextView list = label(
                            result.toString(), 14, WHITE);
                    list.setBackground(bg(CARD, RED));
                    p.addView(list);
                    toast("User list loaded");
                })
                .addOnFailureListener(e ->
                        toast("Unable to load users"));
    }
}
