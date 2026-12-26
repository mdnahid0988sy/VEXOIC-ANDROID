
package com.vexoic.broadcast;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import com.google.firebase.auth.*;
import com.google.firebase.database.*;

public class MainActivity extends Activity {

    private static final String ADMIN_UID =
            "m3fZtpCcXibxOwCQK7sgXURSvFz2";

    private static final String DB_URL =
            "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private final int BG = Color.rgb(7,7,11);
    private final int CARD = Color.rgb(24,24,32);
    private final int RED = Color.rgb(225,20,40);
    private final int GOLD = Color.rgb(255,185,0);
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.LTGRAY;

    private FirebaseAuth auth;
    private DatabaseReference db;
    private LinearLayout page;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        auth = FirebaseAuth.getInstance();
        db = FirebaseDatabase.getInstance(DB_URL).getReference();

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        FirebaseUser u = auth.getCurrentUser();

        if (u == null) loginScreen();
        else {
            if (ADMIN_UID.equals(u.getUid())) {
                loginScreen();
            } else {
                userDashboard(u);
            }
        }
    }

    private int dp(int n) {
        return (int)(n * getResources()
                .getDisplayMetrics().density + .5f);
    }

    private GradientDrawable shape(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(18));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private void startPage(String title) {
        page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(dp(18),dp(18),dp(18),dp(22));
        page.setBackgroundColor(BG);

        TextView h = label(title,25,WHITE);
        page.addView(h);

        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.addView(page);
        setContentView(s);
    }

    private TextView label(String value,int size,int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(null,Typeface.BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(5),dp(8),dp(5),dp(8));
        return t;
    }

    private EditText input(String hint,boolean password) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(WHITE);
        e.setHintTextColor(MUTED);
        e.setSingleLine(true);
        e.setPadding(dp(14),0,dp(14),0);
        e.setBackground(shape(CARD,0));
        e.setInputType(password ? 129 : 33);

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1,dp(54));
        lp.topMargin = dp(10);
        page.addView(e,lp);
        return e;
    }

    private Button btn(String title,int color) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextColor(color == GOLD ? Color.BLACK : WHITE);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTypeface(null,Typeface.BOLD);
        b.setBackground(shape(color,color));
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1,dp(54));
        lp.topMargin = dp(11);
        page.addView(b,lp);
        return b;
    }

    private void card(String title,String detail,int accent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(1);
        c.setPadding(dp(15),dp(12),dp(15),dp(12));
        c.setBackground(shape(CARD,accent));

        c.addView(label(title,18,accent));
        c.addView(label(detail,13,WHITE));

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin = dp(12);
        page.addView(c,lp);
    }

    private void loginScreen() {
        startPage("♛  VEXOIC");
        page.addView(label("LIVE  •  STREAM  •  GROW",12,RED));

        EditText email = input("Email address",false);
        EditText pass = input("Password",true);

        Button userLogin = btn("USER LOGIN",RED);
        userLogin.setOnClickListener(v -> {
            String e=email.getText().toString().trim();
            String p=pass.getText().toString();

            auth.signInWithEmailAndPassword(e,p)
                .addOnCompleteListener(task -> {
                    if(task.isSuccessful()) {
                        FirebaseUser u=auth.getCurrentUser();
                        if(u != null &&
                           ADMIN_UID.equals(u.getUid())) {
                            auth.signOut();
                            toast("Admin Login ব্যবহার করো");
                        } else {
                            userDashboard(u);
                        }
                    } else toast("Login failed");
                });
        });

        Button create = btn("CREATE USER ACCOUNT",CARD);
        create.setOnClickListener(v -> {
            String e=email.getText().toString().trim();
            String p=pass.getText().toString();

            if(e.isEmpty() || p.length()<6) {
                toast("Email ও ৬ অক্ষরের Password দাও");
                return;
            }

            auth.createUserWithEmailAndPassword(e,p)
                .addOnCompleteListener(task -> {
                    if(task.isSuccessful()) {
                        FirebaseUser u=auth.getCurrentUser();
                        if(u!=null) {
                            db.child("users").child(u.getUid())
                                .child("email").setValue(u.getEmail());
                            userDashboard(u);
                        }
                    } else toast("Account তৈরি হয়নি");
                });
        });

        card("ADMIN ACCESS",
             "Administrator-এর জন্য আলাদা Login",GOLD);

        Button admin = btn("ADMIN LOGIN",GOLD);
        admin.setOnClickListener(v -> adminLogin(email,pass));
    }

    private void adminLogin(EditText email,EditText pass) {
        String e=email.getText().toString().trim();
        String p=pass.getText().toString();

        if(e.isEmpty() || p.isEmpty()) {
            toast("Admin Email ও Password দাও");
            return;
        }

        auth.signInWithEmailAndPassword(e,p)
            .addOnCompleteListener(task -> {
                if(task.isSuccessful()) {
                    FirebaseUser u=auth.getCurrentUser();

                    if(u!=null &&
                       ADMIN_UID.equals(u.getUid())) {
                        adminDashboard(u);
                    } else {
                        auth.signOut();
                        toast("তুমি Admin নও");
                    }
                } else toast("Admin Login failed");
            });
    }

    private void userDashboard(FirebaseUser u) {
        if(u==null) return;

        startPage("♛  VEXOIC");
        page.addView(label("LIVE  •  STREAM  •  GROW",12,RED));

        card("WELCOME BACK",
             u.getEmail()==null?"VEXOIC USER":u.getEmail(),RED);

        LinearLayout live = new LinearLayout(this);
        live.setOrientation(1);
        live.setPadding(dp(16),dp(14),dp(16),dp(14));
        live.setBackground(shape(Color.rgb(35,8,13),RED));

        live.addView(label("● LIVE STUDIO",13,RED));
        live.addView(label("START BROADCASTING",23,WHITE));
        live.addView(label("Your personal broadcast studio",14,MUTED));

        Button start=btn("GO LIVE NOW",RED);
        live.addView(start);
        start.setOnClickListener(v -> broadcastStudio());

        page.addView(live);

        card("♛ GO PREMIUM",
             "7 Days ৳160  |  30 Days ৳300",GOLD);

        Button premium=btn("BUY PREMIUM",GOLD);
        premium.setOnClickListener(v -> premiumPage());

        Button history=btn("BROADCAST HISTORY",CARD);
        history.setOnClickListener(v ->
                toast("History পরে যুক্ত হবে"));

        Button settings=btn("SETTINGS",CARD);
        settings.setOnClickListener(v ->
                toast("Account: "+u.getEmail()));

        Button logout=btn("LOG OUT",RED);
        logout.setOnClickListener(v -> {
            auth.signOut();
            loginScreen();
        });
    }

    private void adminDashboard(FirebaseUser u) {
        startPage("♛  VEXOIC ADMIN");

        card("ADMIN CONTROL CENTER",
             u.getEmail(),GOLD);

        card("PREMIUM PLANS",
             "7 Days ৳160 | 30 Days ৳300",GOLD);

        TextView count=label("TOTAL USERS: Loading...",16,WHITE);
        page.addView(count);

        db.child("users").get()
            .addOnSuccessListener(s ->
                count.setText("TOTAL USERS: "+s.getChildrenCount()));

        Button broadcast=btn("ADMIN BROADCAST STUDIO",RED);
        broadcast.setOnClickListener(v -> broadcastStudio());

        Button users=btn("VIEW USER LIST",CARD);
        users.setOnClickListener(v -> {
            db.child("users").get().addOnSuccessListener(s -> {
                StringBuilder list=new StringBuilder();
                for(DataSnapshot c:s.getChildren()) {
                    String mail=c.child("email").getValue(String.class);
                    list.append(mail==null?"Unknown":mail).append("\\n");
                }
                new android.app.AlertDialog.Builder(this)
                    .setTitle("VEXOIC USERS")
                    .setMessage(list.toString())
                    .setPositiveButton("OK",null).show();
            });
        });

        Button out=btn("ADMIN LOG OUT",RED);
        out.setOnClickListener(v -> {
            auth.signOut();
            loginScreen();
        });
    }

    private void broadcastStudio() {
        startPage("VEXOIC BROADCAST STUDIO");

        card("STREAM STATUS",
             "Not connected — streaming service required",RED);

        card("BROADCAST SETUP",
             "Camera and microphone streaming will be connected after selecting a streaming provider.",GOLD);

        Button start=btn("START LIVE",RED);
        start.setOnClickListener(v ->
            toast("Streaming SDK এখনো যুক্ত করা হয়নি"));

        Button stop=btn("STOP LIVE",CARD);
        stop.setOnClickListener(v ->
            toast("কোনো লাইভ স্ট্রিম চালু নেই"));

        Button back=btn("BACK TO DASHBOARD",CARD);
        back.setOnClickListener(v -> {
            FirebaseUser u=auth.getCurrentUser();
            if(u!=null && ADMIN_UID.equals(u.getUid()))
                adminDashboard(u);
            else userDashboard(u);
        });
    }

    private void premiumPage() {
        startPage("VEXOIC PREMIUM");

        card("7 DAYS PREMIUM","৳160 / 7 Days",GOLD);
        card("30 DAYS PREMIUM","৳300 / 30 Days",GOLD);
        card("FREE TRIAL","2 Days - First time only",RED);

        card("ACTIVATION",
             "Payment verification-এর পর Admin Premium চালু করবেন।",MUTED);

        Button back=btn("BACK",RED);
        back.setOnClickListener(v ->
            userDashboard(auth.getCurrentUser()));
    }

    private void toast(String s) {
        Toast.makeText(this,s,Toast.LENGTH_SHORT).show();
    }
}
