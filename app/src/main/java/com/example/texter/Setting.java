package com.example.texter;

import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.squareup.picasso.Picasso;

public class Setting extends AppCompatActivity {

    ImageView settingprofile, sasuke;
    EditText settingname, settingstatus;
    FirebaseAuth auth;
    FirebaseDatabase database;
    FirebaseStorage storage;
    String email, password;
    Uri setImageUri;
    Button done;
    ProgressDialog dialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_setting);

        settingprofile = findViewById(R.id.settingprofile);
        settingname = findViewById(R.id.settingname);
        settingstatus = findViewById(R.id.settingstatus);
        sasuke = findViewById(R.id.sasuke);
        done = findViewById(R.id.donebut);

        settingname.setTextColor(Color.BLACK);
        settingstatus.setTextColor(Color.BLACK);

        auth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();
        storage = FirebaseStorage.getInstance();

        dialog = new ProgressDialog(this);
        dialog.setMessage("Updating profile...");
        dialog.setCancelable(false);
        settingprofile.setImageResource(R.drawable.kingss);

        DatabaseReference reference = database.getReference().child("Users").child(auth.getUid());
        StorageReference storageReference = storage.getReference().child("Upload").child(auth.getUid());

        // Load user data
        reference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) return;

                email = snapshot.child("email").getValue(String.class);
                password = snapshot.child("password").getValue(String.class);
                String name = snapshot.child("username").getValue(String.class);
                String profile = snapshot.child("imageURL").getValue(String.class);
                String status = snapshot.child("status").getValue(String.class);

                settingname.setText(name);
                settingstatus.setText(status);

                if (profile != null && !profile.isEmpty()) {
                    Picasso.get()
                            .load(profile)
                            .placeholder(R.drawable.kingss)
                            .error(R.drawable.kingss)
                            .into(settingprofile);
                } else {
                    settingprofile.setImageResource(R.drawable.kingss);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(Setting.this, "Failed to load data", Toast.LENGTH_SHORT).show();
            }
        });

        // Go back
        sasuke.setOnClickListener(v -> {
            startActivity(new Intent(Setting.this, MainActivity.class));
            finish();
        });

        // Choose image
        settingprofile.setOnClickListener(v -> {
            Intent in = new Intent();
            in.setType("image/*");
            in.setAction(Intent.ACTION_GET_CONTENT);
            startActivityForResult(Intent.createChooser(in, "Select picture"), 1);
        });

        // Save button
        done.setOnClickListener(v -> {
            String name = settingname.getText().toString().trim();
            String status = settingstatus.getText().toString().trim();

            if (name.isEmpty() || status.isEmpty()) {
                Toast.makeText(Setting.this, "Name and status cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            dialog.show();

            reference.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (!snapshot.exists()) {
                        dialog.dismiss();
                        Toast.makeText(Setting.this, "User not found", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String currentImageURL = snapshot.child("imageURL").getValue(String.class);
                    String fcmToken = snapshot.child("fcmToken").getValue(String.class);
                    boolean onlineStatus = Boolean.TRUE.equals(snapshot.child("onlineStatus").getValue(Boolean.class));
                    boolean hasUnseenMessages = Boolean.TRUE.equals(snapshot.child("hasUnseenMessages").getValue(Boolean.class));

                    if (setImageUri != null) {
                        storageReference.putFile(setImageUri)
                                .addOnSuccessListener(taskSnapshot -> storageReference.getDownloadUrl()
                                        .addOnSuccessListener(uri -> {
                                            String imageUrl = uri.toString();
                                            saveUserData(reference, imageUrl, name, status, onlineStatus, hasUnseenMessages, fcmToken);
                                        }))
                                .addOnFailureListener(e -> {
                                    dialog.dismiss();
                                    Toast.makeText(Setting.this, "Image Upload Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                    e.printStackTrace();
                                });
                    } else {
                        saveUserData(reference, currentImageURL, name, status, onlineStatus, hasUnseenMessages, fcmToken);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    dialog.dismiss();
                    Toast.makeText(Setting.this, "Failed to load user data", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    // Saving user data to Firebase
    private void saveUserData(DatabaseReference reference, String imageUrl, String name, String status,
                              boolean onlineStatus, boolean hasUnseenMessages, String fcmToken) {

        Users updatedUser = new Users(imageUrl, email, name, auth.getUid(), password, "", status, onlineStatus);
        updatedUser.setHasUnseenMessages(hasUnseenMessages);
        updatedUser.setFcmToken(fcmToken);

        reference.setValue(updatedUser).addOnCompleteListener(task -> {
            dialog.dismiss();
            if (task.isSuccessful()) {
                Toast.makeText(Setting.this, "Data Updated", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(Setting.this, MainActivity.class));
                finish();
            } else {
                Toast.makeText(Setting.this, "Error in Updation", Toast.LENGTH_SHORT).show();
            }
        });
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 1 && data != null && data.getData() != null) {
            setImageUri = data.getData();
            settingprofile.setImageURI(setImageUri);
        }
    }
}
