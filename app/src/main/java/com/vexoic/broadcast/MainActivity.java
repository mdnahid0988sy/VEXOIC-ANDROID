
package com.vexoic.broadcast;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private final int BG = Color.rgb(9, 9, 14);
    private final int RED = Color.rgb(220, 35, 48);
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.rgb(165, 165, 175);

    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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
        scroll.setFitsSystemWindows(true);

        root = column();
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24), dp(28), dp(24), dp(28));
        root.setBackgroundColor(BG);

        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        TextView logo = text("V", 48, RED, true);
        root.addView(logo, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(62)));

        TextView title = text("VEXOIC", 30, WHITE, true);
        root.addView(title);

        TextView subtitle = text(
                "ESPORTS BROADCAST SYSTEM", 12, MUTED, true);
        root.addView(subtitle);

        space(root, 28);

        LinearLayout card = column();
        card.setPadding(dp(20), dp(24), dp(20), dp(24));
        card.setBackground(shape(
                Color.rgb(19, 19, 27),
                Color.rgb(65, 65, 78), 1, 18));

        root.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView heading = text("WELCOME BACK", 22, WHITE, true);
        card.addView(heading);

        TextView description = text(
                "Login to your broadcast account",
                13, MUTED, false);
        card.addView(description);

        space(card, 24);

        label(card, "EMAIL / USERNAME");

        EditText email = input("Enter email or username", false);
        card.addView(email, fieldParams());

        space(card, 16);

        label(card, "PASSWORD");

        EditText password = input("Enter your password", true);
        card.addView(password, fieldParams());

        space(card, 10);

        TextView forgot = text(
                "Forgot password?", 13, RED, true);
        forgot.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        card.addView(forgot, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));

        forgot.setOnClickListener(v ->
                Toast.makeText(this,
                        "Password recovery is not connected yet.",
                        Toast.LENGTH_SHORT).show());

        space(card, 14);

        Button login = button("LOGIN", RED, WHITE);
        card.addView(login, buttonParams());

        login.setOnClickListener(v -> dashboard());

        space(card, 12);

        Button create = button(
                "CREATE ACCOUNT",
                Color.rgb(27, 27, 37), WHITE);
        create.setBackground(shape(
                Color.rgb(27, 27, 37), RED, 1, 12));
        card.addView(create, buttonParams());

        create.setOnClickListener(v ->
                Toast.makeText(this,
                        "Account registration is not connected yet.",
                        Toast.LENGTH_SHORT).show());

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

        TextView footer = text(
                "POWERED BY VEXOIC  •  VERSION 1.0",
                10, MUTED, true);
        root.addView(footer);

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
                    android.text.InputType.TYPE_CLASS_TEXT |
                    android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        } else {
            e.setInputType(
                    android.text.InputType.TYPE_CLASS_TEXT |
                    android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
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

    private void dashboard() {

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        scroll.setFitsSystemWindows(true);

        LinearLayout page = column();
        page.setPadding(dp(22), dp(30), dp(22), dp(30));

        scroll.addView(page);

        TextView logo = text("VEXOIC", 30, WHITE, true);
        page.addView(logo);

        TextView sub = text(
                "ESPORTS BROADCAST SYSTEM",
                12, RED, true);
        page.addView(sub);

        space(page, 30);

        TextView welcome = text(
                "WELCOME TO VEXOIC",
                23, WHITE, true);
        page.addView(welcome);

        space(page, 8);

        TextView trial = text(
                "Your 2-day free trial concept",
                14, MUTED, false);
        page.addView(trial);

        space(page, 28);

        addMenu(page, "START BROADCAST");
        addMenu(page, "TOURNAMENT");
        addMenu(page, "MY TEAM");
        addMenu(page, "SETTINGS");

        space(page, 25);

        TextView premium = text(
                "PREMIUM PLAN",
                18, RED, true);
        page.addView(premium);

        TextView price = text(
                "৳300 / 30 DAYS",
                22, WHITE, true);
        page.addView(price);

        space(page, 20);

        Button logout = button(
                "BACK TO LOGIN",
                Color.rgb(30, 30, 40), WHITE);
        page.addView(logout, buttonParams());
        logout.setOnClickListener(v -> login());

        setContentView(scroll);
    }

    private void addMenu(LinearLayout page, String name) {
        space(page, 10);
        Button b = button(name, RED, WHITE);
        page.addView(b, buttonParams());

        b.setOnClickListener(v ->
                Toast.makeText(this,
                        name + " - Coming soon",
                        Toast.LENGTH_SHORT).show());
    }
}
