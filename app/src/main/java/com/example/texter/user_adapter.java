package com.example.texter;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.*;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.squareup.picasso.Picasso;

import java.text.SimpleDateFormat;
import java.util.*;

import de.hdodenhof.circleimageview.CircleImageView;

public class user_adapter extends RecyclerView.Adapter<user_adapter.ViewHolder> {

    private final Context context;
    private List<Users> userList;
    private final FirebaseAuth auth;
    private Map<String, Boolean> unseenMap = new HashMap<>();
    private Map<String, Boolean> typingMap = new HashMap<>();
    private OnUserClickListener listener;

    public user_adapter(Context context, List<Users> userList) {
        this.context = context;
        this.userList = new ArrayList<>(userList);
        this.auth = FirebaseAuth.getInstance();
        setHasStableIds(true);
    }

    // Interface for user click callback
    public interface OnUserClickListener {
        void onUserClick(Users user);
    }

    public void setOnUserClickListener(OnUserClickListener listener) {
        this.listener = listener;
    }

    public void setUsers(List<Users> newUsers) {
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return userList.size(); }
            @Override public int getNewListSize() { return newUsers.size(); }
            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return userList.get(oldItemPosition).getUserId()
                        .equals(newUsers.get(newItemPosition).getUserId());
            }
            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return userList.get(oldItemPosition).equals(newUsers.get(newItemPosition));
            }
        });

        this.userList = new ArrayList<>(newUsers);
        diffResult.dispatchUpdatesTo(this);
    }

    public void setUnseenMap(Map<String, Boolean> unseenMap) {
        this.unseenMap = unseenMap;
        notifyDataSetChanged();
    }

    public void setTypingMap(Map<String, Boolean> typingMap) {
        this.typingMap = typingMap;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.user_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Users user = userList.get(position);
        String currentUserId = auth.getCurrentUser().getUid();

        holder.username.setText(user.getUsername());
        holder.userstatus.setText(user.getStatus());

        String profilePicUrl = user.getprofilepic();
        if (profilePicUrl != null && !profilePicUrl.isEmpty()) {
            holder.profileImageProgress.setVisibility(View.VISIBLE);
            Picasso.get()
                    .load(profilePicUrl)
                    .error(R.drawable.kings)
                    .into(holder.circularImage0, new com.squareup.picasso.Callback() {
                        @Override public void onSuccess() { holder.profileImageProgress.setVisibility(View.GONE); }
                        @Override public void onError(Exception e) {
                            holder.profileImageProgress.setVisibility(View.GONE);
                            holder.circularImage0.setImageResource(R.drawable.kings);
                        }
                    });
        } else {
            holder.circularImage0.setImageResource(R.drawable.kings);
            holder.profileImageProgress.setVisibility(View.GONE);
        }

        Boolean unseen = unseenMap.get(user.getUserId());
        holder.hi.setVisibility((unseen != null && unseen) ? View.VISIBLE : View.GONE);

        Boolean isTyping = typingMap.get(user.getUserId());
        if (isTyping != null && isTyping) {
            holder.onlineStatusIndicator.setText("typing...");
            holder.onlineStatusIndicator.setTextColor(Color.MAGENTA);
        } else {
            if (user.isOnlineStatus()) {
                holder.onlineStatusIndicator.setText("Online");
                holder.onlineStatusIndicator.setTextColor(Color.GREEN);
            } else {
                long lastSeen = user.getLastSeen();
                holder.onlineStatusIndicator.setText("Last seen: " + getTimeAgo(lastSeen));
                holder.onlineStatusIndicator.setTextColor(Color.GRAY);
            }
        }

        holder.itemView.setOnClickListener(v -> {
            holder.hi.setVisibility(View.GONE);
            if (listener != null) listener.onUserClick(user);
        });
    }

    @Override
    public int getItemCount() { return userList.size(); }

    @Override
    public long getItemId(int position) { return userList.get(position).getUserId().hashCode(); }

    private String getTimeAgo(long time) {
        long now = System.currentTimeMillis();
        long diff = now - time;
        long seconds = diff / 1000;
        long minutes = seconds / 60;

        Calendar messageTime = Calendar.getInstance();
        messageTime.setTimeInMillis(time);
        Calendar nowTime = Calendar.getInstance();

        boolean is24Hour = android.text.format.DateFormat.is24HourFormat(context);
        String timePattern = is24Hour ? "HH:mm" : "h:mm a";

        SimpleDateFormat timeFormat = new SimpleDateFormat(timePattern, Locale.getDefault());
        SimpleDateFormat fullDateFormat = new SimpleDateFormat("MMM d yyyy", Locale.getDefault());

        if (seconds < 60) return "Just now";
        else if (minutes < 60) return minutes + " min ago";
        else if (isSameDay(nowTime, messageTime)) return "Today at " + timeFormat.format(messageTime.getTime());
        else if (isYesterday(nowTime, messageTime)) return "Y'day at " + timeFormat.format(messageTime.getTime());
        else return fullDateFormat.format(messageTime.getTime());
    }

    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    private boolean isYesterday(Calendar now, Calendar date) {
        Calendar yesterday = (Calendar) now.clone();
        yesterday.add(Calendar.DATE, -1);
        return isSameDay(yesterday, date);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        CircleImageView circularImage0;
        ProgressBar profileImageProgress;
        TextView username, userstatus, onlineStatusIndicator;
        ImageView hi;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            circularImage0 = itemView.findViewById(R.id.circularImage0);
            profileImageProgress = itemView.findViewById(R.id.profile_image_progress);
            username = itemView.findViewById(R.id.username);
            userstatus = itemView.findViewById(R.id.userstatus);
            onlineStatusIndicator = itemView.findViewById(R.id.onlineStatusIndicator);
            hi = itemView.findViewById(R.id.himg);
        }
    }
}
