package com.example.texter;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.*;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import de.hdodenhof.circleimageview.CircleImageView;

public class signup extends AppCompatActivity {

    FirebaseDatabase database;
    FirebaseStorage storage;
    FirebaseAuth auth;
    ImageView sasuke;
    Button b1;
    EditText userx, emailx, passwordx;
    RadioGroup genderGroup;
    RadioButton radioMale, radioFemale;
    CircleImageView cv;
    Uri imageuri;
    String ImageURI = "No Image";
    ProgressDialog dialog;
    String emailPattern = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}$";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_signup);

        dialog = new ProgressDialog(this);
        dialog.setMessage("Almost there");
        dialog.setCancelable(false);

        auth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();
        storage = FirebaseStorage.getInstance();

        // UI Components
        sasuke = findViewById(R.id.imageView);
        b1 = findViewById(R.id.sbtn);
        userx = findViewById(R.id.suser);
        emailx = findViewById(R.id.semail);
        passwordx = findViewById(R.id.spass);
        genderGroup = findViewById(R.id.genderGroup);
        radioMale = findViewById(R.id.radioMale);
        radioFemale = findViewById(R.id.radioFemale);
        cv = findViewById(R.id.circularImage0);

        userx.setTextColor(Color.BLACK);
        emailx.setTextColor(Color.BLACK);
        passwordx.setTextColor(Color.BLACK);

        sasuke.setOnClickListener(v -> {
            startActivity(new Intent(signup.this, login.class));
            finish();
        });

        b1.setOnClickListener(v -> {
            String user = userx.getText().toString();
            String email = emailx.getText().toString();
            String password = passwordx.getText().toString();
            String status = "HI I AM USING THIS APPLICATION";

            int selectedGenderId = genderGroup.getCheckedRadioButtonId();
            final String gender;
            if (selectedGenderId != -1) {
                RadioButton selectedRadio = findViewById(selectedGenderId);
                gender = selectedRadio.getText().toString();
            } else {
                Toast.makeText(this, "Please select gender", Toast.LENGTH_SHORT).show();
                return;
            }


            if (TextUtils.isEmpty(user)) {
                userx.setError("Username is Required");
                return;
            }
            if (TextUtils.isEmpty(email)) {
                emailx.setError("Email is Required");
                return;
            }
            if (!email.matches(emailPattern)) {
                emailx.setError("Enter proper format of Email");
                return;
            }
            if (password.length() < 6) {
                passwordx.setError("Password must be more than 6 characters");
                return;
            }
            if (TextUtils.isEmpty(gender)) {
                Toast.makeText(this, "Please select gender", Toast.LENGTH_SHORT).show();
                return;
            }

            dialog.show();

            auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            String id = task.getResult().getUser().getUid();
                            DatabaseReference r = database.getReference().child("Users").child(id);
                            StorageReference sr = storage.getReference().child("Upload").child(id);

                            if (imageuri != null) {
                                sr.putFile(imageuri).addOnCompleteListener(uploadTask -> {
                                    if (uploadTask.isSuccessful()) {
                                        sr.getDownloadUrl().addOnSuccessListener(uri -> {
                                            ImageURI = uri.toString();
                                            saveUser(r, ImageURI, email, user, id, password, status);
                                        });
                                    } else {
                                        dialog.dismiss();
                                        Toast.makeText(signup.this, "Image Upload Failed", Toast.LENGTH_SHORT).show();
                                    }
                                });
                            } else {
                                // Set default gender image
                                if (gender.equalsIgnoreCase("Male")) {
                                    ImageURI = "https://firebasestorage.googleapis.com/v0/b/texter-df92f.firebasestorage.app/o/public%2Fman.png?alt=media&token=1c8ff526-99f1-4b65-989c-6668a653e3b5";
                                } else if (gender.equalsIgnoreCase("Female")) {
                                    ImageURI = "https://firebasestorage.googleapis.com/v0/b/texter-df92f.firebasestorage.app/o/public%2Fimagef2.png?alt=media&token=f643950b-f242-4571-8b8a-9ed2e6cfeffe";
                                }
                                saveUser(r, ImageURI, email, user, id, password, status);
                            }
                        } else {
                            dialog.dismiss();
                            Toast.makeText(signup.this, "Signup Failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        cv.setOnClickListener(v -> {
            Intent in = new Intent();
            in.setType("image/*");
            in.setAction(Intent.ACTION_GET_CONTENT);
            startActivityForResult(Intent.createChooser(in, "Select Picture"), 1);
        });
    }

    private void saveUser(DatabaseReference r, String imageUri, String email, String user, String id, String password, String status) {
        Users users = new Users(imageUri, email, user, id, password, "", status, true);
        r.setValue(users).addOnCompleteListener(dbTask -> {
            dialog.dismiss();
            if (dbTask.isSuccessful()) {
                issueNotification();
                Toast.makeText(signup.this, "Signup Successful", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(signup.this, MainActivity.class));
                finish();
            } else {
                Toast.makeText(signup.this, "Database Error", Toast.LENGTH_SHORT).show();
            }
        });
    }

    public void issueNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            String user = userx.getText().toString();
            NotificationChannel channel = new NotificationChannel("01", "Greetings", NotificationManager.IMPORTANCE_HIGH);
            NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "01")
                    .setSmallIcon(R.drawable.t_icon_trimmed)
                    .setContentTitle("Greetings")
                    .setContentText("Welcome to the Texter Family " + user);
            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            manager.createNotificationChannel(channel);
            manager.notify(0, builder.build());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            imageuri = data.getData();
            cv.setImageURI(imageuri);
        }
    }
}
