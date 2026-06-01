package com.example.texter;

import android.content.Context;
import android.os.Handler;
import android.util.Log;
import android.widget.Toast;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.messaging.FirebaseMessaging;

public class FcmTokenManager {

    public static void fetchAndStoreFcmToken(Context context) {
        fetchToken(context, 1);
    }

    private static void fetchToken(Context context, int attempt) {
        if (FirebaseApp.getApps(context).isEmpty()) {
            Log.e("FCM_TOKEN", "FirebaseApp is not initialized");
            if (attempt < 3) {
                new Handler().postDelayed(() -> fetchToken(context, attempt + 1), 2000);
            }
            return;
        }

        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String token = task.getResult();
                        Log.d("FCM_TOKEN", "Token retrieved: " + token);
                        String uid = FirebaseAuth.getInstance().getUid();
                        if (uid != null) {
                            DatabaseReference tokenRef = FirebaseDatabase.getInstance().getReference("tokens").child(uid);
                            tokenRef.setValue(token);
                        }
                    } else {
                        Exception e = task.getException();
                        Log.e("FCM_TOKEN", "Failed to get FCM token", e);
                        if (attempt < 3) {
                            new Handler().postDelayed(() -> fetchToken(context, attempt + 1), 2000);
                        } else {
                            Toast.makeText(context, "FCM token failed after retries", Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }
}
