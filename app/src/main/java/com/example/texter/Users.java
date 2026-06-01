package com.example.texter;

public class Users {
    private String imageURL;
    private String email;
    private String username;
    private String uid;
    private String password;
    private String token;
    private String status;
    private Boolean onlineStatus;
    private boolean hasUnseenMessages;
    private boolean isHighlighted;
    private long lastMessageTime;
    private Long lastSeen;
    private boolean hasNewMessage = false;
    private String fcmToken;

    public Users() {}

    public Users(String imageURL, String email, String username, String uid,
                 String password, String token, String status, boolean onlineStatus) {
        this.imageURL = imageURL;
        this.email = email;
        this.username = username;
        this.uid = uid;
        this.password = password;
        this.token = token;
        this.status = status;
        this.onlineStatus = onlineStatus;
    }

    // ✅ getters & setters (unchanged)
    public String getFcmToken() { return fcmToken; }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }
    public boolean isHasNewMessage() { return hasNewMessage; }
    public void setHasNewMessage(boolean hasNewMessage) { this.hasNewMessage = hasNewMessage; }
    public String getImageURL() { return imageURL != null ? imageURL : ""; }
    public String getEmail() { return email != null ? email : ""; }
    public String getUsername() { return username != null ? username : ""; }
    public String getUid() { return uid != null ? uid : ""; }
    public String getPassword() { return password != null ? password : ""; }
    public String getToken() { return token != null ? token : ""; }
    public String getStatus() { return status != null ? status : ""; }
    public Boolean isOnlineStatus() { return onlineStatus != null && onlineStatus; }
    public Long getLastSeen() { return lastSeen != null ? lastSeen : 0L; }
    public boolean hasUnseenMessages() { return hasUnseenMessages; }
    public boolean isHighlighted() { return isHighlighted; }
    public long getLastMessageTime() { return lastMessageTime; }
    public String getprofilepic() { return getImageURL(); }
    public String getUserId() { return getUid(); }

    public void setImageURL(String imageURL) { this.imageURL = imageURL; }
    public void setEmail(String email) { this.email = email; }
    public void setUsername(String username) { this.username = username; }
    public void setUid(String uid) { this.uid = uid; }
    public void setPassword(String password) { this.password = password; }
    public void setToken(String token) { this.token = token; }
    public void setStatus(String status) { this.status = status; }
    public void setOnlineStatus(Boolean onlineStatus) { this.onlineStatus = onlineStatus; }
    public void setLastSeen(Long lastSeen) { this.lastSeen = lastSeen; }
    public void setHasUnseenMessages(boolean hasUnseenMessages) { this.hasUnseenMessages = hasUnseenMessages; }
    public void setLastMessageTime(long lastMessageTime) { this.lastMessageTime = lastMessageTime; }
    public void setHighlighted(boolean highlighted) { this.isHighlighted = highlighted; }

    // ✅ FIXED equals & hashCode (only UID matters)
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Users)) return false;

        Users other = (Users) obj;
        return getUserId().equals(other.getUserId());
    }

    @Override
    public int hashCode() {
        return getUserId().hashCode();
    }
}
