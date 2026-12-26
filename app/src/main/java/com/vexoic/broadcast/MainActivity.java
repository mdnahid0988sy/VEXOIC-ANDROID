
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

    int BG = Color.rgb(7,7,10);
    int RED = Color.rgb(235,25,42);
    int WHITE = Color.WHITE;
    int MUTED = Color.LTGRAY;
    int PANEL = Color.rgb(22,22,28);

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        splash();
    }

    GradientDrawable shape(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(22);
        if(stroke != 0) d.setStroke(2, stroke);
        return d;
    }

    TextView txt(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    LinearLayout layout() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(1);
        l.setPadding(22,24,22,24);
        l.setBackgroundColor(BG);
        return l;
    }

    void space(LinearLayout l, int h) {
        View v = new View(this);
        l.addView(v,new LinearLayout.LayoutParams(1,h));
    }

    Button btn(String s, boolean primary, Runnable action) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextColor(WHITE);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTypeface(null,Typeface.BOLD);
        b.setBackground(shape(primary ? RED : PANEL,
                primary ? RED : Color.DKGRAY));
        b.setOnClickListener(v -> action.run());
        return b;
    }

    void addButton(LinearLayout l, String s,
                   boolean primary, Runnable action) {
        l.addView(btn(s,primary,action),
            new LinearLayout.LayoutParams(-1,58));
    }

    void splash() {
        LinearLayout l = layout();
        l.setGravity(Gravity.CENTER);

        TextView logo = txt("V",100,RED);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(shape(Color.BLACK,RED));
        l.addView(logo,new LinearLayout.LayoutParams(190,190));

        space(l,20);
        l.addView(txt("VEXOIC",42,WHITE));
        l.addView(txt("AI BROADCAST",16,RED));
        space(l,12);
        l.addView(txt("STREAM  •  CAST  •  WIN",13,MUTED));
        l.addView(txt("NEXT ERA",16,RED));

        setContentView(l);
        new android.os.Handler().postDelayed(
            () -> login(),1500);
    }

    void login() {
        LinearLayout l = layout();
        l.setGravity(Gravity.CENTER_HORIZONTAL);

        l.addView(txt("VEXOIC",38,WHITE));
        l.addView(txt("AI BROADCAST",15,RED));
        space(l,35);

        l.addView(txt("Welcome Back",25,WHITE));
        l.addView(txt("Sign in to continue",14,MUTED));
        space(l,25);

        EditText email = new EditText(this);
        email.setHint("Email / Username");
        email.setTextColor(WHITE);
        email.setHintTextColor(MUTED);
        email.setBackground(shape(PANEL,Color.DKGRAY));
        l.addView(email,new LinearLayout.LayoutParams(-1,58));

        space(l,12);

        EditText pass = new EditText(this);
        pass.setHint("Password");
        pass.setTextColor(WHITE);
        pass.setHintTextColor(MUTED);
        pass.setInputType(129);
        pass.setBackground(shape(PANEL,Color.DKGRAY));
        l.addView(pass,new LinearLayout.LayoutParams(-1,58));

        space(l,20);
        addButton(l,"LOGIN",true,() -> dashboard());
        space(l,12);
        addButton(l,"CREATE ACCOUNT",false,() -> dashboard());
        space(l,12);
        addButton(l,"CONTINUE AS GUEST",false,() -> dashboard());

        space(l,20);
        l.addView(txt("PREVIEW MODE",12,RED));

        setContentView(l);
    }

    void dashboard() {
        LinearLayout l = layout();

        l.addView(txt("VEXOIC",32,WHITE));
        l.addView(txt("AI BROADCAST • NEXT ERA",13,RED));
        space(l,25);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(1);
        card.setPadding(18,20,18,20);
        card.setBackground(shape(PANEL,RED));

        card.addView(txt("WELCOME TO VEXOIC",13,RED));
        card.addView(txt("Your broadcast starts here.",22,WHITE));
        card.addView(txt("Manage your matches and live production.",13,MUTED));

        l.addView(card,new LinearLayout.LayoutParams(-1,-2));
        space(l,22);

        addButton(l,"● START BROADCAST",true,() -> broadcast());
        space(l,12);
        addButton(l,"TOURNAMENT",false,() -> info("Tournament"));
        space(l,12);
        addButton(l,"MY TEAM",false,() -> info("My Team"));
        space(l,12);
        addButton(l,"SETTINGS",false,() -> info("Settings"));
        space(l,20);

        l.addView(txt("YOUR PLAN",13,MUTED));
        space(l,8);
        l.addView(txt("2 DAYS FREE TRIAL",20,WHITE));
        l.addView(txt("Premium: ৳300 / 30 Days",15,RED));
        space(l,15);
        addButton(l,"LOG OUT",false,() -> login());

        ScrollView scroll = new ScrollView(this);
        scroll.addView(l);
        setContentView(scroll);
    }

    void broadcast() {
        LinearLayout l = layout();

        addButton(l,"‹ BACK",false,() -> dashboard());
        space(l,20);

        l.addView(txt("BROADCAST CONTROL",25,WHITE));
        l.addView(txt("LIVE PRODUCTION PANEL",13,RED));
        space(l,20);

        LinearLayout preview = new LinearLayout(this);
        preview.setOrientation(1);
        preview.setGravity(Gravity.CENTER);
        preview.setBackground(shape(PANEL,RED));
        preview.setMinimumHeight(170);

        preview.addView(txt("VEXOIC LIVE PREVIEW",20,WHITE));
        preview.addView(txt("Stream preview area",13,MUTED));

        l.addView(preview,new LinearLayout.LayoutParams(-1,170));
        space(l,20);

        addButton(l,"START SCREEN CAPTURE",true,
            () -> info("Screen capture will be added next."));
        space(l,12);

        addButton(l,"CASTER DESK 1 / 2",false,
            () -> info("Two Caster Desk"));
        space(l,12);

        addButton(l,"TEAM / MATCH CONTROL",false,
            () -> info("Team and Match Control"));
        space(l,12);

        addButton(l,"OVERLAY POSITION",false,
            () -> info("Overlay Editor"));

        space(l,20);
        l.addView(txt("Preview only. Streaming is not active yet.",12,MUTED));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(l);
        setContentView(scroll);
    }

    void info(String title) {
        LinearLayout l = layout();
        l.addView(txt(title,28,WHITE));
        space(l,15);
        l.addView(txt("This feature will be connected in the next development step.",15,MUTED));
        space(l,25);
        addButton(l,"BACK TO HOME",true,() -> dashboard());
        setContentView(l);
    }
}
