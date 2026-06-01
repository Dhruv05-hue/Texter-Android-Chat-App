package com.example.texter;


import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.widget.TextView;

import androidx.annotation.Nullable;

public class ChatPopupActivity extends Activity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Use a simple layout with transparent background
        setContentView(R.layout.activity_chat_popup);

        // Get message data
        String title = getIntent().getStringExtra("title");
        String body = getIntent().getStringExtra("body");

        TextView tvTitle = findViewById(R.id.popup_title);
        TextView tvBody = findViewById(R.id.popup_body);

        tvTitle.setText(title);
        tvBody.setText(body);

        // Auto-dismiss after 3 seconds
        new Handler().postDelayed(this::finish, 3000);
    }
}
