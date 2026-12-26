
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

public class MainActivity extends Activity {

    private final int BG = Color.rgb(9, 9, 14);
    private final int RED = Color.rgb(220, 35, 48);
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.rgb(165, 165, 175);

    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        login();
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int strokeColor,
                                   int strokeWidth, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (strokeWidth > 0) {
            d.setStroke(dp(strokeWidth), strokeColor);
        }
        return d;
    }

    private TextView text(String value, int size, int color,
                          boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(2);
        t.setIncludeFontPadding(true);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void space(LinearLayout parent, int height) {
        View v = new View(this);
        parent.addView(v, new LinearLayout.LayoutParams(
                1, dp(height)));
    }

    private void login() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout root = column();
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24), dp(28), dp(24), dp(28));
        root.setBackgroundColor(BG);

        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView logo = text("V", 48, RED, true);
        root.addView(logo, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(62)));

        root.addView(text("VEXOIC", 30, WHITE, true));
        root.addView(text(
                "ESPORTS BROADCAST SYSTEM", 12, MUTED, true));

        space(root, 28);

        LinearLayout card = column();
        card.setPadding(dp(20), dp(24), dp(20), dp(24));
        card.setBackground(shape(
                Color.rgb(19, 19, 27),
                Color.rgb(65, 65, 78), 1, 18));

        root.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        card.addView(text("WELCOME BACK", 22, WHITE, true));
        card.addView(text(
                "Login to your broadcast account",
                13, MUTED, false));

        space(card, 24);
        label(card, "EMAIL");

        EditText email = input(
                "Enter your email", false);
        card.addView(email, fieldParams());

        space(card, 16);
        label(card, "PASSWORD");

        EditText password = input(
                "Enter your password", true);
        card.addView(password, fieldParams());

        space(card, 10);

        TextView forgot = text(
                "Forgot password?", 13, RED, true);
        forgot.setGravity(
                Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        card.addView(forgot, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));

        forgot.setOnClickListener(v -> {
            String address = email.getText().toString().trim();

            if (address.isEmpty()) {
                toast("Enter your email first.");
                return;
            }

            auth.sendPasswordResetEmail(address)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            toast("Password reset email sent.");
                        } else {
                            toast("Could not send reset email. Check your email.");
                        }
                    });
        });

        space(card, 14);

        Button login = button("LOGIN", RED, WHITE);
        card.addView(login, buttonParams());

        login.setOnClickListener(v -> {
            String address = email.getText().toString().trim();
            String pass = password.getText().toString();

            if (address.isEmpty() || pass.isEmpty()) {
                toast("Enter email and password.");
                return;
            }

            if (pass.length() < 6) {
                toast("Password must be at least 6 characters.");
                return;
            }

            setBusy(login, true);

            auth.signInWithEmailAndPassword(address, pass)
                    .addOnCompleteListener(task -> {
                        setBusy(login, false);

                        if (task.isSuccessful()) {
                            dashboard();
                        } else {
                            toast("Login failed. Check email and password.");
                        }
                    });
        });

        space(card, 12);

        Button create = button(
                "CREATE ACCOUNT",
                Color.rgb(27, 27, 37), WHITE);
        create.setBackground(shape(
                Color.rgb(27, 27, 37), RED, 1, 12));
        card.addView(create, buttonParams());

        create.setOnClickListener(v -> {
            String address = email.getText().toString().trim();
            String pass = password.getText().toString();

            if (address.isEmpty() || pass.isEmpty()) {
                toast("Enter email and password.");
                return;
            }

            if (pass.length() < 6) {
                toast("Password must be at least 6 characters.");
                return;
            }

            setBusy(create, true);

            auth.createUserWithEmailAndPassword(address, pass)
                    .addOnCompleteListener(task -> {
                        setBusy(create, false);

                        if (task.isSuccessful()) {
                            toast("Account created successfully.");
                            dashboard();
                        } else {
                            toast("Account creation failed. Check your email.");
                        }
                    });
        });

        space(card, 12);

        Button guest = button(
                "CONTINUE AS GUEST",
                Color.rgb(27, 27, 37), WHITE);
        guest.setBackground(shape(
                Color.rgb(27, 27, 37),
                Color.rgb(115, 115, 130), 1, 12));
        card.addView(guest, buttonParams());

        guest.setOnClickListener(v -> dashboard());

        space(root, 24);

        root.addView(text(
                "POWERED BY VEXOIC  •  VERSION 1.0",
                10, MUTED, true));

        setContentView(scroll);
    }

    private void label(LinearLayout parent, String value) {
        TextView t = text(value, 12, MUTED, true);
        t.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        parent.addView(t, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(28)));
    }

    private EditText input(String hint, boolean isPassword) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setTextSize(15);
        e.setTextColor(WHITE);
        e.setHintTextColor(MUTED);
        e.setHint(hint);
        e.setPadding(dp(15), 0, dp(15), 0);
        e.setIncludeFontPadding(true);
        e.setBackground(shape(
                Color.rgb(12, 12, 19),
                Color.rgb(85, 85, 100), 1, 12));

        if (isPassword) {
            e.setInputType(
                    InputType.TYPE_CLASS_TEXT |
                    InputType.TYPE_TEXT_VARIATION_PASSWORD);
        } else {
            e.setInputType(
                    InputType.TYPE_CLASS_TEXT |
                    InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        }

        return e;
    }

    private LinearLayout.LayoutParams fieldParams() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
    }

    private Button button(String value, int background, int color) {
        Button b = new Button(this);
        b.setText(value);
        b.setTag(value);
        b.setTextSize(14);
        b.setTextColor(color);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setIncludeFontPadding(true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(8), 0, dp(8), 0);
        b.setBackground(shape(background, background, 0, 12));
        return b;
    }

    private LinearLayout.LayoutParams buttonParams() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
    }

    private void setBusy(Button button, boolean busy) {
        button.setEnabled(!busy);
        button.setText(busy ? "PLEASE WAIT..." :
                button.getTag().toString());
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void dashboard() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout page = column();
        page.setPadding(dp(22), dp(30), dp(22), dp(30));

        scroll.addView(page);

        page.addView(text("VEXOIC", 30, WHITE, true));
        page.addView(text(
                "ESPORTS BROADCAST SYSTEM", 12, RED, true));

        space(page, 30);

        page.addView(text(
                "WELCOME TO VEXOIC", 23, WHITE, true));

        space(page, 8);

        page.addView(text(
                "Your broadcast dashboard",
                14, MUTED, false));

        space(page, 28);

        addMenu(page, "START BROADCAST");
        addMenu(page, "TOURNAMENT");
        addMenu(page, "MY TEAM");
        addMenu(page, "SETTINGS");

        space(page, 25);

        page.addView(text(
                "PREMIUM PLAN", 18, RED, true));

        page.addView(text(
                "Premium features coming soon",
                15, WHITE, true));

        space(page, 20);

        Button logout = button(
                "LOG OUT",
                Color.rgb(30, 30, 40), WHITE);
        page.addView(logout, buttonParams());

        logout.setOnClickListener(v -> {
            auth.signOut();
            login();
        });

        setContentView(scroll);
    }

    private void addMenu(LinearLayout page, String name) {
        space(page, 10);
        Button b = button(name, RED, WHITE);
        page.addView(b, buttonParams());

        b.setOnClickListener(v ->
                toast(name + " - Coming soon"));
    }
}
