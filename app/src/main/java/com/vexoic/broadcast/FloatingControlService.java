
package com.vexoic.broadcast;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DatabaseReference;

public class FloatingControlService extends Service {

    private DatabaseReference sessionRef;
    private String uid;

    @Override
    public void onCreate() {
        super.onCreate();

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            stopSelf();
            return;
        }

        uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        sessionRef = FirebaseDatabase.getInstance(
                "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/"
        ).getReference("users")
         .child(uid)
         .child("broadcast")
         .child("teams");

        Toast.makeText(this, "VEXOIC Floating Controls Ready",
                Toast.LENGTH_SHORT).show();
    }

    public static void updateTeam(
            String uid,
            int teamNumber,
            String field,
            Object value
    ) {
        if (uid == null || teamNumber < 0 || teamNumber >= 12) {
            return;
        }

        FirebaseDatabase.getInstance(
                "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/"
        ).getReference("users")
         .child(uid)
         .child("broadcast")
         .child("teams")
         .child(String.valueOf(teamNumber))
         .child(field)
         .setValue(value);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
