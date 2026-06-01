package com.example.texter;

import android.app.Dialog;
import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.SearchView;
import android.widget.Toast;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.Group;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.*;

public class MainActivity extends AppCompatActivity {

    FirebaseAuth auth;
    FirebaseDatabase database;
    RecyclerView mainuser_recyclerview;
    user_adapter adapter;
    ArrayList<Users> chatUserList;
    ArrayList<Users> fullUserList = new ArrayList<>();
    ImageView log, camera_button, settings_button, info;
    SearchView searchView;
    ProgressDialog dialog;
    Button b1,b2;

    Map<String, Boolean> unseenMap = new HashMap<>();
    Map<String, ValueEventListener> messageListenerMap = new HashMap<>();
    Map<String, Boolean> typingMap = new HashMap<>();
    String currentUid;

    private Dialog logoutDialog;

    private boolean isDialogShown = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root_layout), (v, insets) -> {

            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            v.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );

            return insets;
        });


        dialog = new ProgressDialog(this);
        dialog.setMessage("Almost there");
        dialog.setCancelable(true);
        dialog.show();
        isDialogShown = true;
        auth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();
        chatUserList = new ArrayList<>();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1001);
            }
        }

        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> {
            if (token != null) {
                FirebaseDatabase.getInstance().getReference("tokens")
                        .child(FirebaseAuth.getInstance().getUid())
                        .setValue(token);
            }
        });

        log = findViewById(R.id.logout);
        camera_button = findViewById(R.id.camera_button);
        settings_button = findViewById(R.id.settings_button);
        searchView = findViewById(R.id.searchid);
        info = findViewById(R.id.info);

        info.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, Rules.class)));
        camera_button.setOnClickListener(v -> startActivity(new Intent(MediaStore.ACTION_IMAGE_CAPTURE)));
        settings_button.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, Setting.class)));

        mainuser_recyclerview = findViewById(R.id.mainuser_recyclerview);
        mainuser_recyclerview.setLayoutManager(new LinearLayoutManager(this));
        mainuser_recyclerview.setHasFixedSize(true);

        adapter = new user_adapter(MainActivity.this, chatUserList);
        adapter.setTypingMap(typingMap);
        adapter.setOnUserClickListener(user -> startChatIfNotExists(user));
        mainuser_recyclerview.setAdapter(adapter);



        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchUsers(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                searchUsers(newText);
                return true;
            }
        });

        log.setOnClickListener(v -> showLogoutDialog());

        if (auth.getCurrentUser() == null) {
            redirectToLogin();
            return;
        }

        currentUid = auth.getCurrentUser().getUid();

        fetchChatUsers();  // Only fetch chat users
        fetchAllUsers();   // Fetch all users for search

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "chat_notif", "Chat Notifications", NotificationManager.IMPORTANCE_HIGH);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }

        requestIgnoreBatteryOptimizations();
    }

    private void redirectToLogin() {
        Intent intent = new Intent(MainActivity.this, login.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showLogoutDialog() {
        if (isFinishing() || isDestroyed()) return;
        logoutDialog = new Dialog(MainActivity.this, R.style.dialog);
        logoutDialog.setContentView(R.layout.dialoglay);

        Button y = logoutDialog.findViewById(R.id.yesbtn);
        Button n = logoutDialog.findViewById(R.id.nobtn);
        logoutDialog.show();

        y.setOnClickListener(view -> {
            FirebaseUser currentUser = auth.getCurrentUser();
            if (currentUser != null) {
                String currentUid = currentUser.getUid();
                DatabaseReference userRef = database.getReference("Users").child(currentUid);
                userRef.child("onlineStatus").setValue(false);
                userRef.child("lastSeen").setValue(ServerValue.TIMESTAMP).addOnCompleteListener(task -> {
                    if (adapter != null) adapter.setUsers(new ArrayList<>());
                    chatUserList.clear();
                    auth.signOut();
                    if (logoutDialog != null && logoutDialog.isShowing()) logoutDialog.dismiss();
                    redirectToLogin();
                });
            } else redirectToLogin();
        });
        n.setOnClickListener(view -> logoutDialog.dismiss());
    }

    private void fetchChatUsers() {
        DatabaseReference chatsRef = database.getReference("chats");

        chatsRef.addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                String chatId = snapshot.getKey();
                if (chatId != null && chatId.contains(currentUid)) {
                    String otherUid = chatId.replace(currentUid, "");
                    database.getReference("Users").child(otherUid)
                            .addValueEventListener(new ValueEventListener() {
                                @Override
                                public void onDataChange(@NonNull DataSnapshot snapshot) {
                                    Users user = snapshot.getValue(Users.class);
                                    if (user != null) {
                                        Boolean isOnline = snapshot.child("onlineStatus").getValue(Boolean.class);
                                        Long lastSeen = snapshot.child("lastSeen").getValue(Long.class);

                                        if (isOnline != null) user.setOnlineStatus(isOnline);
                                        if (lastSeen != null) user.setLastSeen(lastSeen);

                                        boolean found = false;
                                        for (int i = 0; i < chatUserList.size(); i++) {
                                            if (chatUserList.get(i).getUserId().equals(user.getUserId())) {
                                                chatUserList.set(i, user);
                                                found = true;
                                                break;
                                            }
                                        }
                                        if (!found) chatUserList.add(user);

                                        attachMessageListener(user, currentUid);
                                        attachTypingListener(user);
                                        sortUsersByLastMessage();
                                        adapter.setUsers(chatUserList);
                                        adapter.notifyDataSetChanged();

                                        // Dismiss dialog after first batch of data
                                        if (isDialogShown) {
                                            dialog.dismiss();
                                            isDialogShown = false;
                                        }
                                    }
                                }

                                @Override
                                public void onCancelled(@NonNull DatabaseError error) {}
                            });
                }
            }

            @Override public void onChildChanged(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}
            @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {}
            @Override public void onChildMoved(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }


    private void fetchAllUsers() {
        database.getReference("Users").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                fullUserList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Users user = ds.getValue(Users.class);
                    if (user != null && !user.getUserId().equals(currentUid)) {
                        fullUserList.add(user);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void searchUsers(String query) {
        if (query.isEmpty()) {
            adapter.setUsers(chatUserList);
        } else {
            ArrayList<Users> filteredList = new ArrayList<>();
            for (Users user : fullUserList) {
                if (user.getUsername().toLowerCase().contains(query.toLowerCase())) {
                    filteredList.add(user);
                }
            }
            adapter.setUsers(filteredList);
        }
        adapter.notifyDataSetChanged();
    }

    private void attachTypingListener(Users user) {
        database.getReference("Users").child(user.getUserId()).child("typingTo")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String typingTo = snapshot.getValue(String.class);
                        typingMap.put(user.getUserId(), currentUid.equals(typingTo));
                        adapter.setTypingMap(typingMap);
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void attachMessageListener(Users user, String currentUid) {
        String chatId = currentUid.compareTo(user.getUserId()) < 0 ?
                currentUid + user.getUserId() : user.getUserId() + currentUid;

        if (messageListenerMap.containsKey(chatId)) return;

        DatabaseReference msgRef = database.getReference("chats").child(chatId).child("messages");
        ValueEventListener messageListener = msgRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                long lastTimestamp = 0;
                boolean hasUnseen = false;
                for (DataSnapshot snap : snapshot.getChildren()) {
                    Long timestamp = snap.child("timestamp").getValue(Long.class);
                    String senderId = snap.child("senderId").getValue(String.class);
                    Boolean seen = snap.child("seen").getValue(Boolean.class);
                    if (timestamp != null && timestamp > lastTimestamp) lastTimestamp = timestamp;
                    if (!currentUid.equals(senderId) && (seen == null || !seen)) hasUnseen = true;
                }

                unseenMap.put(user.getUserId(), hasUnseen);
                user.setLastMessageTime(lastTimestamp);

                sortUsersByLastMessage();
                adapter.setUnseenMap(unseenMap);
                adapter.setUsers(chatUserList);
                adapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
        messageListenerMap.put(chatId, messageListener);
    }

    private void sortUsersByLastMessage() {
        Collections.sort(chatUserList, (u1, u2) -> Long.compare(u2.getLastMessageTime(), u1.getLastMessageTime()));
    }

    private void startChatIfNotExists(Users user) {
        String chatId = currentUid.compareTo(user.getUserId()) < 0 ?
                currentUid + user.getUserId() : user.getUserId() + currentUid;

        DatabaseReference chatRef = database.getReference("chats").child(chatId);
        chatRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) chatRef.child("messages").setValue("");
                if (!chatUserList.contains(user)) {
                    chatUserList.add(user);
                    sortUsersByLastMessage();
                    adapter.setUsers(chatUserList);
                    adapter.notifyDataSetChanged();
                }
                Intent intent = new Intent(MainActivity.this, chatwin.class);
                intent.putExtra("uid", user.getUserId());
                intent.putExtra("nameee", user.getUsername());
                intent.putExtra("recevingimg", user.getprofilepic());
                startActivity(intent);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }




    private void requestIgnoreBatteryOptimizations() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            String pkg = getPackageName();
            if (!pm.isIgnoringBatteryOptimizations(pkg)) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                intent.setData(Uri.parse("package:" + pkg));
                startActivity(intent);
            }
        }
    }
}
