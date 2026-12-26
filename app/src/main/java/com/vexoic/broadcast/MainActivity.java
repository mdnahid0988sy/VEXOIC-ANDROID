
package com.vexoic.broadcast;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {

    int BG = Color.rgb(7, 7, 10);
    int RED = Color.rgb(235, 25, 42);
    int WHITE = Color.WHITE;
    int MUTED = Color.LTGRAY;
    int PANEL = Color.rgb(22, 22, 28);

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        // সরাসরি Login Screen
        login();
    }

    GradientDrawable shape(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(22);

        if (stroke != 0) {
            d.setStroke(2, stroke);
        }

        return d;
    }

    TextView txt(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    LinearLayout layout() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(22, 24, 22, 24);
        l.setBackgroundColor(BG);
        return l;
    }

    void space(LinearLayout l, int height) {
        View v = new View(this);
        l.addView(v, new LinearLayout.LayoutParams(1, height));
    }

    Button btn(String value, boolean primary, Runnable action) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextColor(WHITE);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTypeface(null, Typeface.BOLD);

        b.setBackground(shape(
            primary ? RED : PANEL,
            primary ? RED : Color.DKGRAY
        ));

        b.setOnClickListener(v -> action.run());
        return b;
    }

    void addButton(LinearLayout l, String value,
                   boolean primary, Runnable action) {
        l.addView(btn(value, primary, action),
            new LinearLayout.LayoutParams(-1, 58));
    }

    void login() {
        LinearLayout l = layout();
        l.setGravity(Gravity.CENTER_HORIZONTAL);

        space(l, 35);
        l.addView(txt("VEXOIC", 42, WHITE));
        l.addView(txt("ESPORTS BROADCAST SYSTEM", 13, RED));

        space(l, 35);

        l.addView(txt("WELCOME BACK", 25, WHITE));
        l.addView(txt("Sign in to continue", 14, MUTED));

        space(l, 25);

        EditText email = new EditText(this);
        email.setHint("Email / Username");
        email.setTextColor(WHITE);
        email.setHintTextColor(MUTED);
        email.setSingleLine(true);
        email.setBackground(shape(PANEL, Color.DKGRAY));

        l.addView(email,
            new LinearLayout.LayoutParams(-1, 58));

        space(l, 12);

        EditText password = new EditText(this);
        password.setHint("Password");
        password.setTextColor(WHITE);
        password.setHintTextColor(MUTED);
        password.setInputType(129);
        password.setSingleLine(true);
        password.setBackground(shape(PANEL, Color.DKGRAY));

        l.addView(password,
            new LinearLayout.LayoutParams(-1, 58));

        space(l, 20);

        addButton(l, "LOGIN", true, () ->
            dashboard()
        );

        space(l, 12);

        addButton(l, "CREATE ACCOUNT", false, () ->
            dashboard()
        );

        space(l, 12);

        addButton(l, "CONTINUE AS GUEST", false, () ->
            dashboard()
        );

        space(l, 25);
        l.addView(txt("VEXOIC • NEXT ERA", 12, RED));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(l);
        setContentView(scroll);
    }

    void dashboard() {
        LinearLayout l = layout();

        l.addView(txt("VEXOIC", 36, WHITE));
        l.addView(txt("ESPORTS BROADCAST SYSTEM", 13, RED));

        space(l, 30);

        l.addView(txt("WELCOME TO VEXOIC", 20, WHITE));
        l.addView(txt("Your broadcast starts here.", 14, MUTED));

        space(l, 25);

        addButton(l, "START BROADCAST", true, () ->
            broadcast()
        );

        space(l, 12);

        addButton(l, "TOURNAMENT", false, () ->
            info("Tournament")
        );

        space(l, 12);

        addButton(l, "MY TEAM", false, () ->
            info("My Team")
        );

        space(l, 12);

        addButton(l, "SETTINGS", false, () ->
            info("Settings")
        );

        space(l, 25);

        l.addView(txt("2 DAYS FREE TRIAL", 18, WHITE));
        l.addView(txt("Premium: ৳300 / 30 Days", 14, RED));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(l);
        setContentView(scroll);
    }

    void broadcast() {
        LinearLayout l = layout();

        addButton(l, "BACK", false, () -> dashboard());

        space(l, 25);

        l.addView(txt("BROADCAST CONTROL", 25, WHITE));
        l.addView(txt("LIVE PRODUCTION PANEL", 13, RED));

        space(l, 25);

        addButton(l, "START SCREEN CAPTURE", true,
            () -> info("Screen capture is not connected yet.")
        );

        space(l, 12);

        addButton(l, "CASTER DESK 1 / 2", false,
            () -> info("Two Caster Desk")
        );

        space(l, 12);

        addButton(l, "TEAM / MATCH CONTROL", false,
            () -> info("Team and Match Control")
        );

        space(l, 12);

        addButton(l, "OVERLAY POSITION", false,
            () -> info("Overlay Editor")
        );

        space(l, 20);

        l.addView(txt(
            "Preview only. Streaming is not active yet.",
            12, MUTED
        ));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(l);
        setContentView(scroll);
    }

    void info(String title) {
        LinearLayout l = layout();

        l.addView(txt(title, 28, WHITE));

        space(l, 20);

        l.addView(txt(
            "This feature will be connected in a future update.",
            14, MUTED
        ));

        space(l, 25);

        addButton(l, "BACK TO HOME", true,
            () -> dashboard()
        );

        setContentView(l);
    }
}
