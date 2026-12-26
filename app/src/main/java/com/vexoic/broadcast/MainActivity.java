
package com.vexoic.broadcast;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class MainActivity extends Activity {

    private static final String ADMIN_UID =
            "S6dwCNqih0VrRTbHJo6n6dK0NUr1";

    private static final String DATABASE_URL =
            "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private final int BG = Color.rgb(9, 9, 14);
    private final int RED = Color.rgb(220, 35, 48);
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.rgb(165, 165, 175);

    private FirebaseAuth auth;
    private DatabaseReference database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        database = FirebaseDatabase
                .getInstance(DATABASE_URL)
                .getReference();

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            login();
        } else {
            openDashboard(user);
        }
    }

    private int dp(float value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (stroke != 0) {
            d.setStroke(dp(1), stroke);
        }
        return d;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(5), dp(7), dp(5), dp(7));
        if (bold) {
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return t;
    }

    private void space(LinearLayout parent, int height) {
        View v = new View(this);
        parent.addView(v, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private Button button(String name) {
        Button b = new Button(this);
        b.setText(name);
        b.setTextColor(WHITE);
        b.setTextSize(14);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setAllCaps(false);
        b.setBackground(shape(RED, RED, 12));
        return b;
    }

    private LinearLayout.LayoutParams buttonParams() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private EditText input(String hint, boolean password) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setTextSize(15);
        e.setTextColor(WHITE);
        e.setHintTextColor(MUTED);
        e.setHint(hint);
        e.setPadding(dp(14), 0, dp(14), 0);
        e.setBackground(shape(Color.rgb(20, 20, 29), MUTED, 12));

        if (password) {
            e.setInputType(InputType.TYPE_CLASS_TEXT |
                    InputType.TYPE_TEXT_VARIATION_PASSWORD);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT |
                    InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        }
        return e;
    }

    private void login() {
        LinearLayout page = column();
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setPadding(dp(24), dp(35), dp(24), dp(25));
        page.setBackgroundColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);

        space(page, 35);
        page.addView(text("V", 48, RED, true));
        page.addView(text("VEXOIC", 30, WHITE, true));
        page.addView(text("ESPORTS BROADCAST SYSTEM", 12, MUTED, true));

        space(page, 35);

        EditText email = input("Enter your email", false);
        page.addView(email, buttonParams());

        space(page, 14);

        EditText password = input("Enter your password", true);
        page.addView(password, buttonParams());

        space(page, 20);

        Button login = button("LOGIN");
        page.addView(login, buttonParams());

        login.setOnClickListener(v -> {
            String address = email.getText().toString().trim();
            String pass = password.getText().toString();

            if (address.isEmpty() || pass.length() < 6) {
                toast("Enter valid email and password.");
                return;
            }

            login.setEnabled(false);

            auth.signInWithEmailAndPassword(address, pass)
                    .addOnCompleteListener(task -> {
                        login.setEnabled(true);
                        if (task.isSuccessful()) {
                            openDashboard(auth.getCurrentUser());
                        } else {
                            toast("Login failed. Check your details.");
                        }
                    });
        });

        space(page, 12);

        Button create = button("CREATE ACCOUNT");
        create.setBackground(shape(
                Color.rgb(30, 30, 40), RED, 12));
        page.addView(create, buttonParams());

        create.setOnClickListener(v -> {
            String address = email.getText().toString().trim();
            String pass = password.getText().toString();

            if (address.isEmpty() || pass.length() < 6) {
                toast("Enter email and password (minimum 6 characters).");
                return;
            }

            create.setEnabled(false);

            auth.createUserWithEmailAndPassword(address, pass)
                    .addOnCompleteListener(task -> {
                        create.setEnabled(true);
                        if (task.isSuccessful()) {
                            openDashboard(auth.getCurrentUser());
                        } else {
                            toast("Account creation failed.");
                        }
                    });
        });

        space(page, 18);
        page.addView(text("POWERED BY VEXOIC", 11, MUTED, true));

        setContentView(scroll);
    }

    private void openDashboard(FirebaseUser user) {
        if (user == null) {
            login();
            return;
        }

        if (ADMIN_UID.equals(user.getUid())) {
            adminPanel(user);
        } else {
            userDashboard(user);
        }
    }

    // ADMIN PANEL - ONLY ADMIN UID CAN OPEN THIS SCREEN
    private void adminPanel(FirebaseUser user) {
        LinearLayout page = column();
        page.setPadding(dp(20), dp(25), dp(20), dp(25));
        page.setBackgroundColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);

        page.addView(text("VEXOIC", 30, WHITE, true));
        page.addView(text("ADMIN CONTROL PANEL", 17, RED, true));

        space(page, 15);
        page.addView(text("Welcome, Administrator", 18, WHITE, true));
        page.addView(text(user.getEmail(), 13, MUTED, false));

        space(page, 25);

        page.addView(text("DASHBOARD OVERVIEW", 17, RED, true));

        LinearLayout card = column();
        card.setPadding(dp(15), dp(15), dp(15), dp(15));
        card.setBackground(shape(
                Color.rgb(22, 22, 32), Color.rgb(65, 65, 80), 14));

        page.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(100)));

        TextView total = text("TOTAL USERS: Loading...", 18, WHITE, true);
        card.addView(total);

        space(page, 20);

        Button users = button("VIEW USER LIST");
        page.addView(users, buttonParams());

        users.setOnClickListener(v -> loadUsers(page));

        space(page, 12);

        Button refresh = button("REFRESH USER COUNT");
        page.addView(refresh, buttonParams());

        refresh.setOnClickListener(v -> {
            total.setText("TOTAL USERS: Loading...");
            loadUserCount(total);
        });

        loadUserCount(total);

        space(page, 25);

        page.addView(text("SUBSCRIPTION SETTINGS", 17, RED, true));
        page.addView(text(
                "Free trial: 2 days (first time)",
                15, WHITE, true));
        page.addView(text(
                "Premium: ৳300 / 1 month",
                15, WHITE, true));
        page.addView(text(
                "Trial and Premium activation requires secure server-side setup.",
                12, MUTED, false));

        space(page, 25);

        Button logout = button("LOG OUT");
        page.addView(logout, buttonParams());

        logout.setOnClickListener(v -> {
            auth.signOut();
            login();
        });

        setContentView(scroll);
    }

    private void loadUserCount(TextView total) {
        database.child("users").get()
                .addOnSuccessListener(snapshot -> {
                    total.setText("TOTAL USERS: " +
                            snapshot.getChildrenCount());
                })
                .addOnFailureListener(e -> {
                    total.setText("TOTAL USERS: Unavailable");
                    toast("Database read failed. Check Rules.");
                });
    }

    private void loadUsers(LinearLayout page) {
        database.child("users").get()
                .addOnSuccessListener(snapshot -> {
                    StringBuilder result = new StringBuilder();
                    int count = 0;

                    for (DataSnapshot child : snapshot.getChildren()) {
                        count++;

                        String email = child.child("email")
                                .getValue(String.class);
                        String plan = child.child("plan")
                                .getValue(String.class);

                        result.append("\nUser ")
                                .append(count)
                                .append("\nUID: ")
                                .append(child.getKey())
                                .append("\nEmail: ")
                                .append(email == null ? "Not saved" : email)
                                .append("\nPlan: ")
                                .append(plan == null ? "Not set" : plan)
                                .append("\n--------------------\n");
                    }

                    if (count == 0) {
                        result.append("No user profiles found yet.");
                    }

                    TextView list = text(
                            result.toString(), 13, WHITE, false);
                    list.setGravity(Gravity.LEFT);
                    list.setBackground(shape(
                            Color.rgb(22, 22, 32), MUTED, 12));
                    list.setPadding(dp(14), dp(14), dp(14), dp(14));

                    page.addView(list);
                    toast("User list loaded.");
                })
                .addOnFailureListener(e ->
                        toast("Could not load users."));
    }

    private void userDashboard(FirebaseUser user) {
        LinearLayout page = column();
        page.setPadding(dp(22), dp(30), dp(22), dp(30));
        page.setBackgroundColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);

        page.addView(text("VEXOIC", 30, WHITE, true));
        page.addView(text("USER DASHBOARD", 17, RED, true));

        space(page, 25);
        page.addView(text("WELCOME", 23, WHITE, true));
        page.addView(text(
                user.getEmail(), 14, MUTED, false));

        space(page, 25);

        page.addView(text("YOUR MEMBERSHIP", 18, RED, true));
        page.addView(text(
                "Trial / Premium status will appear here after secure subscription setup.",
                14, WHITE, false));

        space(page, 20);

        Button broadcast = button("START BROADCAST");
        page.addView(broadcast, buttonParams());
        broadcast.setOnClickListener(v ->
                toast("Broadcast feature is not connected yet."));

        space(page, 12);

        Button logout = button("LOG OUT");
        page.addView(logout, buttonParams());
        logout.setOnClickListener(v -> {
            auth.signOut();
            login();
        });

        setContentView(scroll);
    }
}
