package com.example.texter;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class splash extends AppCompatActivity {

    TextView name,o1,o2;
    ImageView logo;
    Animation top,bottom;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);

        name = findViewById(R.id.namesplash);
        o1 = findViewById(R.id.owner1);
        o2 = findViewById(R.id.owner2);
        logo = findViewById(R.id.logosplash);

        top = AnimationUtils.loadAnimation(this,R.anim.top_animation);
        bottom = AnimationUtils.loadAnimation(this,R.anim.bottom_animation);
        logo.setAnimation(top);
        name.setAnimation(bottom);
        o1.setAnimation(bottom);
        o2.setAnimation(bottom);







        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

                if (currentUser != null) {
                    startActivity(new Intent(splash.this, MainActivity.class));
                } else {
                    startActivity(new Intent(splash.this, login.class));
                }

                finish(); // End splash
            }
        }, 3000);
    }
}