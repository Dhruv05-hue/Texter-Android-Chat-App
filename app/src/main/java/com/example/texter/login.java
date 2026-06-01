package com.example.texter;

import android.app.Dialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.Objects;

public class login extends AppCompatActivity {

    Button blog;
    EditText emailx, passwordx;
    FirebaseAuth auth;
    FirebaseDatabase database;
    TextView s;
    String emailPattern = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}$";
    ProgressDialog dialog;

    String name;
    String c;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        dialog = new ProgressDialog(this);
        dialog.setMessage("Logging you in...");
        dialog.setCancelable(false);

        database = FirebaseDatabase.getInstance();
        auth = FirebaseAuth.getInstance();

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        blog = findViewById(R.id.logbtn);
        emailx = findViewById(R.id.lemail);
        passwordx = findViewById(R.id.lpassword);
        s = findViewById(R.id.sign);

        emailx.setTextColor(Color.BLACK);
        passwordx.setTextColor(Color.BLACK);

        s.setOnClickListener(v -> {
            Intent in = new Intent(login.this, signup.class);
            startActivity(in);
            finish();
        });

        blog.setOnClickListener(v -> {

            String email = emailx.getText().toString();
            String password = passwordx.getText().toString();

            if (TextUtils.isEmpty(email)) {
                Toast.makeText(login.this, "Please enter the Email", Toast.LENGTH_LONG).show();
            } else if (TextUtils.isEmpty(password)) {
                Toast.makeText(login.this, "Please enter the Password", Toast.LENGTH_LONG).show();
            } else if (!email.matches(emailPattern)) {
                emailx.setError("Email Format is Incorrect");
            } else if (password.length() < 6) {
                passwordx.setError("Must be more than 6 characters");
            } else {
                dialog.show();

                auth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                c = Objects.requireNonNull(auth.getCurrentUser()).getUid();

                                // Fetching user data before moving to MainActivity
                                DatabaseReference d = database.getReference().child("Users").child(c);
                                d.addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override
                                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                                        dialog.dismiss();

                                        if (snapshot.exists()) {
                                            name = snapshot.child("username").getValue(String.class);
                                            issueNotification(name);
                                        }

                                        Intent in = new Intent(login.this, MainActivity.class);
                                        startActivity(in);
                                        finish();
                                    }

                                    @Override
                                    public void onCancelled(@NonNull DatabaseError error) {
                                        dialog.dismiss();
                                        Toast.makeText(login.this, "Login failed: " + error.getMessage(), Toast.LENGTH_LONG).show();
                                    }
                                });

                            } else {
                                dialog.dismiss();
                                Toast.makeText(login.this, task.getException().getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
            }
        });
    }

    public void issueNotification(String name) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            NotificationChannel channel = new NotificationChannel("02", "Greetings", NotificationManager.IMPORTANCE_HIGH);
            NotificationCompat.Builder builder = new NotificationCompat.Builder(login.this, "02")
                    .setSmallIcon(R.drawable.t_icon_trimmed)
                    .setContentTitle("Greetings")
                    .setContentText("Welcome back to the Texter Family " + name)
                    .setAutoCancel(true);

            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            manager.createNotificationChannel(channel);
            manager.notify(0, builder.build());
        }
    }
}
