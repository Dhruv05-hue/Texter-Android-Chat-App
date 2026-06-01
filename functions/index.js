const { onValueCreated } = require("firebase-functions/v2/database");
const { initializeApp } = require("firebase-admin/app");
const { getDatabase } = require("firebase-admin/database");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

exports.sendNotification = onValueCreated("/chats/{chatId}/messages/{messageId}", async (event) => {
  const messageData = event.data.val();
  if (!messageData) {
    console.log("No message data found.");
    return;
  }

  const receiverId = messageData.receiverId;
  const senderId = messageData.senderId || "";
  const message = messageData.message || "";

  if (!receiverId) {
    console.log("No receiver ID found in message data.");
    return;
  }

  const db = getDatabase();

  // ✅ Get FCM token of receiver
  const tokenSnapshot = await db.ref(`/tokens/${receiverId}`).get();
  const token = tokenSnapshot.val();

  if (!token) {
    console.log(`No token found for receiverId: ${receiverId}`);
    return;
  }

  // ✅ Get sender's username from /Users/{senderId}/username
  let senderName = "New Message";
  try {
    const usernameSnap = await db.ref(`/Users/${senderId}/username`).get();
    if (usernameSnap.exists()) {
      senderName = usernameSnap.val();
    }
  } catch (error) {
    console.log("Failed to fetch sender name, using fallback.");
  }

  const payload = {
    notification: {
      title: senderName,
      body: message,
    },
    data: {
      senderId: senderId,
      receiverId: receiverId,
    },
    token: token,
  };

  try {
    const response = await getMessaging().send(payload);
    console.log(`✅ Notification sent to ${receiverId}. Response:`, response);
  } catch (error) {
    console.error("❌ Error sending notification:", error);
  }
});
