package com.example.texter;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;

public class AppLifecycleObserver implements Application.ActivityLifecycleCallbacks {

    private FirebaseDatabase database;

    public AppLifecycleObserver(FirebaseDatabase database) {
        this.database = database;
    }

    @Override
    public void onActivityStarted(Activity activity) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            database.getReference("Users").child(user.getUid()).child("onlineStatus").setValue(true);
        }
    }

    @Override
    public void onActivityStopped(Activity activity) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            database.getReference("Users").child(user.getUid()).child("onlineStatus").setValue(false);
        }
    }

    // Other lifecycle methods can be empty
    @Override public void onActivityCreated(Activity activity, Bundle savedInstanceState) {}
    @Override public void onActivityResumed(Activity activity) {}
    @Override public void onActivityPaused(Activity activity) {}
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}
    @Override public void onActivityDestroyed(Activity activity) {}
}
