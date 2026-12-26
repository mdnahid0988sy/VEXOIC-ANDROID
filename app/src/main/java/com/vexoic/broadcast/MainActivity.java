
package com.vexoic.broadcast;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        main.setGravity(Gravity.CENTER);
        main.setPadding(24, 24, 24, 24);
        main.setBackgroundColor(Color.rgb(8, 8, 18));

        TextView title = new TextView(this);
        title.setText("VEXOIC");
        title.setTextColor(Color.WHITE);
        title.setTextSize(36);
        title.setGravity(Gravity.CENTER);

        TextView subtitle = new TextView(this);
        subtitle.setText("ESPORTS BROADCAST SYSTEM");
        subtitle.setTextColor(Color.rgb(0, 220, 180));
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);

        main.addView(title);
        main.addView(subtitle);

        setContentView(main);
    }
}
