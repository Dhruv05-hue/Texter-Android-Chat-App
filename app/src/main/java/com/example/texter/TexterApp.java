package com.example.texter;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

public class TexterApp extends Application implements Application.ActivityLifecycleCallbacks {

    private int activityCount = 0;
    private boolean isInForeground = false;

    @Override
    public void onCreate() {
        super.onCreate();
        registerActivityLifecycleCallbacks(this);
    }

    private void setUserOnlineStatus(boolean isOnline) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("Users").child(user.getUid());
            userRef.child("onlineStatus").setValue(isOnline);
            if (!isOnline) {
                userRef.child("lastSeen").setValue(ServerValue.TIMESTAMP);
            }
            userRef.child("onlineStatus").onDisconnect().setValue(false);
            userRef.child("lastSeen").onDisconnect().setValue(ServerValue.TIMESTAMP);
        }
    }

    @Override
    public void onActivityResumed(Activity activity) {
        if (!isInForeground) {
            isInForeground = true;
            setUserOnlineStatus(true);
        }
    }

    @Override
    public void onActivityPaused(Activity activity) {
        // Using onActivityStopped for better tracking
    }

    @Override
    public void onActivityStarted(Activity activity) {
        activityCount++;
        if (activityCount == 1) {
            setUserOnlineStatus(true);
        }
    }

    @Override
    public void onActivityStopped(Activity activity) {
        activityCount--;
        if (activityCount == 0) {
            isInForeground = false;
            setUserOnlineStatus(false);
        }
    }

    // Unused lifecycle methods
    @Override public void onActivityCreated(Activity activity, Bundle savedInstanceState) {}
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}
    @Override public void onActivityDestroyed(Activity activity) {}
}
