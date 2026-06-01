package com.example.texter;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.squareup.picasso.Picasso;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

import de.hdodenhof.circleimageview.CircleImageView;

public class Madapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    Context context;
    ArrayList<msgModel> messageadapterarraylist;
    String currentUid;

    int item_send = 1;
    int item_receive = 2;

    String senderimg;
    String receiverimg;
    String roomId; // 🔹 pass roomId from your ChatActivity

    public Madapter(Context context,
                    ArrayList<msgModel> messageadapterarraylist,
                    String currentUid,
                    String senderimg,
                    String receiverimg,
                    String roomId) {
        this.context = context;
        this.messageadapterarraylist = messageadapterarraylist;
        this.currentUid = currentUid;
        this.senderimg = senderimg;
        this.receiverimg = receiverimg;
        this.roomId = roomId;
    }

    @Override
    public int getItemViewType(int position) {
        msgModel messages = messageadapterarraylist.get(position);
        return currentUid != null && currentUid.equals(messages.getSenderId()) ? item_send : item_receive;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == item_send) {
            View view = LayoutInflater.from(context).inflate(R.layout.sender_layout, parent, false);
            return new senderviewholder(view);
        } else {
            View view = LayoutInflater.from(context).inflate(R.layout.reciever_layout, parent, false);
            return new receiverviewholder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        msgModel messages = messageadapterarraylist.get(position);

        // Format timestamp
        String timeFormatted = "";
        String dateFormatted = "";
        if (messages.getTimestamp() != 0) {
            Date date = new Date(messages.getTimestamp());
            SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault());
            timeFormatted = timeFormat.format(date);
            dateFormatted = dateFormat.format(date);
        }

        // Date header
        boolean showDateHeader = true;
        if (position > 0) {
            msgModel previousMessage = messageadapterarraylist.get(position - 1);
            String previousDateFormatted = "";
            if (previousMessage.getTimestamp() != 0) {
                Date prevDate = new Date(previousMessage.getTimestamp());
                SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault());
                previousDateFormatted = dateFormat.format(prevDate);
            }
            showDateHeader = !dateFormatted.equals(previousDateFormatted);
        }

        if (holder.getClass() == receiverviewholder.class) {
            receiverviewholder viewholder = (receiverviewholder) holder;

            // Deleted state
            if (messages.getDeleted() != null && messages.getDeleted()) {
                viewholder.msgtext.setText("This message was deleted");
                viewholder.msgtext.setTypeface(null, Typeface.ITALIC);
            } else {
                viewholder.msgtext.setText(messages.getMessage());
            }

            viewholder.timeTextView.setText(timeFormatted);

            if (showDateHeader) {
                viewholder.dv.setVisibility(View.VISIBLE);
                viewholder.dv.setText(dateFormatted);
            } else {
                viewholder.dv.setVisibility(View.GONE);
            }

            if (viewholder.cv.getTag() == null || !viewholder.cv.getTag().equals(receiverimg)) {
                Picasso.get().load(receiverimg)
                        .placeholder(R.drawable.kings)
                        .error(R.drawable.kings)
                        .into(viewholder.cv);
                viewholder.cv.setTag(receiverimg);
            }

        } else if (holder.getClass() == senderviewholder.class) {
            senderviewholder viewholder = (senderviewholder) holder;

            // Deleted state
            if (messages.getDeleted() != null && messages.getDeleted()) {
                viewholder.msgtext.setText("This message was deleted");
                viewholder.msgtext.setTypeface(null, Typeface.ITALIC);
            } else {
                viewholder.msgtext.setText(messages.getMessage());
            }

            viewholder.timeTextView.setText(timeFormatted);

            if (showDateHeader) {
                viewholder.dateview.setVisibility(View.VISIBLE);
                viewholder.dateview.setText(dateFormatted);
            } else {
                viewholder.dateview.setVisibility(View.GONE);
            }

            if (viewholder.cv.getTag() == null || !viewholder.cv.getTag().equals(senderimg)) {
                Picasso.get().load(senderimg)
                        .placeholder(R.drawable.kings)
                        .error(R.drawable.kings)
                        .into(viewholder.cv);
                viewholder.cv.setTag(senderimg);
            }

            if (messages.getSeen() != null && messages.getSeen()) {
                viewholder.v1.setImageResource(R.drawable.open2);
            } else {
                viewholder.v1.setImageResource(R.drawable.closeeye);
            }

            // ✅ Only sender can long-press delete
            viewholder.itemView.setOnLongClickListener(v -> {
                showDeleteDialog(messages);
                return true;
            });
        }
    }

    @Override
    public int getItemCount() {
        return messageadapterarraylist.size();
    }

    // Sender ViewHolder
    static class senderviewholder extends RecyclerView.ViewHolder {
        CircleImageView cv;
        TextView msgtext, timeTextView, dateview;
        ImageView v1;

        public senderviewholder(@NonNull View itemView) {
            super(itemView);
            cv = itemView.findViewById(R.id.profilerggg);
            msgtext = itemView.findViewById(R.id.msgsendertyp);
            timeTextView = itemView.findViewById(R.id.timesend);
            v1 = itemView.findViewById(R.id.eyeindicater);
            dateview = itemView.findViewById(R.id.datesend);
        }
    }

    // Receiver ViewHolder
    static class receiverviewholder extends RecyclerView.ViewHolder {
        CircleImageView cv;
        TextView msgtext, timeTextView, dv;

        public receiverviewholder(@NonNull View itemView) {
            super(itemView);
            cv = itemView.findViewById(R.id.pro);
            msgtext = itemView.findViewById(R.id.recivertextset);
            timeTextView = itemView.findViewById(R.id.message_time);
            dv = itemView.findViewById(R.id.message_date);
        }
    }

    // 🔹 Delete dialog (sender only)
    private void showDeleteDialog(msgModel message) {
        long TEN_MIN = 10 * 60 * 1000; // 10 minutes
        long currentTime = System.currentTimeMillis();

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Delete Message");

        if ((currentTime - message.getTimestamp()) <= TEN_MIN) {
            builder.setMessage("Delete this message for everyone?");
            builder.setPositiveButton("Delete for everyone", (dialog, which) -> {
                deleteMessageForEveryone(message.getMessageId());
            });
        } else {
            Toast.makeText(context, "You can only delete within 10 minutes", Toast.LENGTH_SHORT).show();
            return; // 🚫 Do not show dialog
        }

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    // 🔹 Delete for everyone (shared room)
    private void deleteMessageForEveryone(String messageId) {
        DatabaseReference ref = FirebaseDatabase.getInstance()
                .getReference("chats")
                .child(roomId)
                .child("messages")
                .child(messageId);

        HashMap<String, Object> map = new HashMap<>();
        map.put("message", "This message was deleted");
        map.put("deleted", true);

        ref.updateChildren(map);
    }

    public void setSenderImage(String senderImage) {
        this.senderimg = senderImage;
        notifyDataSetChanged();
    }

}
