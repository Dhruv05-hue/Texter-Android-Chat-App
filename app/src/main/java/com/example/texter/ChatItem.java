package com.example.texter;

public abstract class ChatItem {
    public static final int TYPE_DATE_HEADER = 0;
    public static final int TYPE_SENDER = 1;
    public static final int TYPE_RECEIVER = 2;

    public abstract int getType();
}

