package com.example.texter;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;
import com.squareup.picasso.Picasso;

import java.util.*;

import de.hdodenhof.circleimageview.CircleImageView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class chatwin extends AppCompatActivity {

    private String rimage, ruid, rname, suid, chatRoomId;
    public static String senderimg;
    public static String receiverimg;

    private RecyclerView rview;
    private FirebaseAuth auth;
    private FirebaseDatabase database;
    private EditText textmsg;
    private CardView c1;
    private CircleImageView cr;
    private TextView recievername1;
    private TextView onlineStatusTextView;

    private ArrayList<msgModel> messagesArraylist;
    private Madapter messageAdapter;

    private DatabaseReference messagesRef;
    private ValueEventListener seenListener;

    private Handler typingHandler = new Handler();
    private Runnable typingTimeoutRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chatwin);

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


        Intent intent = getIntent();
        auth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();

        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            startActivity(new Intent(chatwin.this, login.class));
            finish();
            return;
        }

        suid = user.getUid();
        rname = intent.getStringExtra("nameee");
        ruid = intent.getStringExtra("uid");
        rimage = intent.getStringExtra("recevingimg");

        // Consistent room ID
        chatRoomId = suid.compareTo(ruid) < 0 ? suid + ruid : ruid + suid;

        cr = findViewById(R.id.profilechat);
        textmsg = findViewById(R.id.textmsg);
        c1 = findViewById(R.id.sendbtn);
        rview = findViewById(R.id.chat_recyclerview);
        recievername1 = findViewById(R.id.recievername);
        onlineStatusTextView = findViewById(R.id.onlineStatus);

        onlineStatusTextView.setText("Offline");
        onlineStatusTextView.setBackgroundResource(R.drawable.badge_offline);


        if (rimage != null && !rimage.trim().isEmpty()) {
            Picasso.get().load(rimage).error(R.drawable.kingss).into(cr);
        } else {
            cr.setImageResource(R.drawable.kingss);
        }
        recievername1.setText(rname);
        receiverimg = rimage;

        // ✅ RecyclerView & Adapter
        messagesArraylist = new ArrayList<>();
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        rview.setLayoutManager(lm);

        messageAdapter = new Madapter(chatwin.this, messagesArraylist, suid, null, receiverimg, chatRoomId);
        rview.setAdapter(messageAdapter);

        // Fetch sender image
        database.getReference("Users").child(suid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                senderimg = snapshot.child("imageURL").getValue(String.class);
                if (messageAdapter != null) {
                    messageAdapter.setSenderImage(senderimg);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        // Typing indicator
        textmsg.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                database.getReference("Users").child(suid).child("typingTo").setValue(ruid);
                typingHandler.removeCallbacks(typingTimeoutRunnable);
                typingTimeoutRunnable = () -> database.getReference("Users").child(suid).child("typingTo").setValue("");
                typingHandler.postDelayed(typingTimeoutRunnable, 500);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // ✅ FIXED Online / typing status
        // ✅ Online / typing status
        database.getReference("Users").child(ruid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    // User not found, show Offline
                    onlineStatusTextView.setText("Offline");
                    onlineStatusTextView.setBackgroundResource(R.drawable.badge_offline);
                    return;
                }

                String typingTo = snapshot.child("typingTo").getValue(String.class);
                Boolean isOnline = snapshot.child("onlineStatus").getValue(Boolean.class);

                if (typingTo != null && typingTo.equals(suid)) {
                    // Show typing status
                    onlineStatusTextView.setText("typing...");
                    onlineStatusTextView.setBackgroundResource(R.drawable.badge_online);
                } else if (isOnline != null && isOnline) {
                    // Proper online
                    onlineStatusTextView.setText("Online");
                    onlineStatusTextView.setBackgroundResource(R.drawable.badge_online);
                } else {
                    // Default to offline
                    onlineStatusTextView.setText("Offline");
                    onlineStatusTextView.setBackgroundResource(R.drawable.badge_offline);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });



        messagesRef = database.getReference("chats").child(chatRoomId).child("messages");

        loadMessagesRealTime();
        observeSeenStatus();
        attachSeenListener();

        // Send message
        c1.setOnClickListener(v -> {
            String mess = textmsg.getText().toString().trim();
            if (mess.isEmpty()) {
                Toast.makeText(chatwin.this, "Enter the Message First", Toast.LENGTH_SHORT).show();
                return;
            }

            long timestamp = new Date().getTime();
            String messageKey = messagesRef.push().getKey();
            if (messageKey == null) return;

            Map<String, Object> messageData = new HashMap<>();
            messageData.put("message", mess);
            messageData.put("senderId", suid);
            messageData.put("receiverId", ruid);
            messageData.put("timestamp", timestamp);
            messageData.put("seen", false);
            messageData.put("messageId", messageKey);

            messagesRef.child(messageKey).setValue(messageData);

            // Last message
            Map<String, Object> lastMsgObj = new HashMap<>();
            lastMsgObj.put("lastMessage", mess);
            lastMsgObj.put("lastMessageTime", timestamp);

            database.getReference("chats").child(chatRoomId).updateChildren(lastMsgObj);
            database.getReference("Users").child(suid).child("lastMessageTime").setValue(timestamp);
            database.getReference("Users").child(ruid).child("lastMessageTime").setValue(timestamp);

            textmsg.setText("");
            database.getReference("Users").child(suid).child("typingTo").setValue("");
            typingHandler.removeCallbacks(typingTimeoutRunnable);

            rview.postDelayed(() -> rview.scrollToPosition(messagesArraylist.size() - 1), 100);
        });
    }

    private void loadMessagesRealTime() {
        messagesRef.addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, String previousChildName) {
                msgModel msg = snapshot.getValue(msgModel.class);
                if (msg != null) {
                    msg.setMessageId(snapshot.getKey()); // ✅ important
                    messagesArraylist.add(msg);
                    messageAdapter.notifyItemInserted(messagesArraylist.size() - 1);
                    rview.scrollToPosition(messagesArraylist.size() - 1);
                }
            }

            @Override
            public void onChildChanged(@NonNull DataSnapshot snapshot, String previousChildName) {
                msgModel updatedMsg = snapshot.getValue(msgModel.class);
                if (updatedMsg != null) {
                    updatedMsg.setMessageId(snapshot.getKey());
                    for (int i = 0; i < messagesArraylist.size(); i++) {
                        if (messagesArraylist.get(i).getMessageId().equals(updatedMsg.getMessageId())) {
                            messagesArraylist.set(i, updatedMsg);
                            messageAdapter.notifyItemChanged(i); // 🔥 refresh only changed message
                            break;
                        }
                    }
                }
            }

            @Override
            public void onChildRemoved(@NonNull DataSnapshot snapshot) {
                String deletedId = snapshot.getKey();
                for (int i = 0; i < messagesArraylist.size(); i++) {
                    if (messagesArraylist.get(i).getMessageId().equals(deletedId)) {
                        messagesArraylist.remove(i);
                        messageAdapter.notifyItemRemoved(i);
                        break;
                    }
                }
            }

            @Override public void onChildMoved(@NonNull DataSnapshot snapshot, String previousChildName) {}
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void observeSeenStatus() {
        messagesRef.addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildChanged(@NonNull DataSnapshot snapshot, String previousChildName) {
                String messageId = snapshot.getKey();
                Boolean seen = snapshot.child("seen").getValue(Boolean.class);

                if (messageId != null && Boolean.TRUE.equals(seen)) {
                    for (int i = 0; i < messagesArraylist.size(); i++) {
                        msgModel msg = messagesArraylist.get(i);
                        if (msg.getMessageId() != null && msg.getMessageId().equals(messageId)) {
                            if (!Boolean.TRUE.equals(msg.getSeen())) {
                                msg.setSeen(true);
                                messageAdapter.notifyItemChanged(i);
                            }
                            break;
                        }
                    }
                }
            }

            @Override public void onChildAdded(@NonNull DataSnapshot snapshot, String previousChildName) {}
            @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {}
            @Override public void onChildMoved(@NonNull DataSnapshot snapshot, String previousChildName) {}
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void attachSeenListener() {
        seenListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Map<String, Object> updates = new HashMap<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String senderId = ds.child("senderId").getValue(String.class);
                    Boolean seen = ds.child("seen").getValue(Boolean.class);
                    String messageKey = ds.getKey();
                    if (senderId != null && !senderId.equals(suid) && Boolean.FALSE.equals(seen)) {
                        updates.put("/" + messageKey + "/seen", true);
                    }
                }
                if (!updates.isEmpty()) {
                    messagesRef.updateChildren(updates);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
        messagesRef.addValueEventListener(seenListener);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (messagesRef != null && seenListener != null) {
            messagesRef.removeEventListener(seenListener);
            seenListener = null;
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        Intent intent = new Intent(chatwin.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        finish();
    }
}
