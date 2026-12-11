package com.example.myapplication1;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ChatActivity extends AppCompatActivity {
    private static final String PEER_ID = "peerId";
    private static final String PEER_NAME = "peerName";
    private static final String CAMERA_FILE = "cameraFile";
    private static final int MAX_JPEG_BYTES = 256 * 1024;

    private final ActivityResultLauncher<Uri> camera = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), this::onPhotoTaken);

    private DatabaseReference messages;
    private Query recent;
    private ValueEventListener listener;
    private MessageAdapter adapter;
    private ListView list;
    private EditText input;
    private TextView status;
    private File cameraFile;
    private String myId;
    private String peerName;
    private boolean started;
    private boolean connecting;
    private boolean ready;
    private boolean uploading;
    private boolean sending;

    static Intent intent(Context context, String myId, String peerId, String peerName) {
        return new Intent(context, ChatActivity.class)
                .putExtra(UserStaticInfo.PROFILE_ID, myId)
                .putExtra(PEER_ID, peerId)
                .putExtra(PEER_NAME, peerName);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_chat);
        myId = getIntent().getStringExtra(UserStaticInfo.PROFILE_ID);
        String peerId = getIntent().getStringExtra(PEER_ID);
        peerName = getIntent().getStringExtra(PEER_NAME);
        if (myId == null || peerId == null || myId.equals(peerId)) {
            finish();
            return;
        }

        String pair = myId.compareTo(peerId) < 0 ? myId + "\n" + peerId : peerId + "\n" + myId;
        String chatId = UUID.nameUUIDFromBytes(pair.getBytes(StandardCharsets.UTF_8)).toString();
        messages = FirebaseDatabase.getInstance(SignActivity.DATABASE_URL)
                .getReference("PhotoChats").child(chatId).child("messages");
        recent = messages.limitToLast(100);

        if (state != null && state.getString(CAMERA_FILE) != null) {
            cameraFile = new File(state.getString(CAMERA_FILE));
        }

        ((TextView) findViewById(R.id.chatTitle)).setText(peerName);
        list = findViewById(R.id.chatMessages);
        input = findViewById(R.id.chatInput);
        status = findViewById(R.id.chatStatus);
        adapter = new MessageAdapter();
        list.setAdapter(adapter);
        findViewById(R.id.chatBack).setOnClickListener(v -> finish());
        findViewById(R.id.chatSend).setOnClickListener(v -> sendText());
        findViewById(R.id.chatCamera).setOnClickListener(v -> openCamera());
        findViewById(R.id.chatRetry).setOnClickListener(v -> connect());
        updateButtons();
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        if (recent != null) {
            connect();
        }
    }

    @Override
    protected void onStop() {
        started = false;
        stopListening();
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (cameraFile != null) {
            outState.putString(CAMERA_FILE, cameraFile.getPath());
        }
    }

    private void connect() {
        if (connecting || listener != null) {
            return;
        }
        showStatus(R.string.chat_loading, false);
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            listen();
            return;
        }

        connecting = true;
        auth.signInAnonymously().addOnCompleteListener(task -> {
            connecting = false;
            if (!started) {
                return;
            }
            if (task.isSuccessful()) {
                listen();
            } else {
                showStatus(R.string.chat_auth_error, true);
            }
        });
    }

    private void listen() {
        listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (listener != this) {
                    return;
                }
                List<DataSnapshot> rows = new ArrayList<>();
                for (DataSnapshot message : snapshot.getChildren()) {
                    rows.add(message);
                }
                boolean scrollToEnd = adapter.isEmpty()
                        || list.getLastVisiblePosition() >= adapter.getCount() - 2;
                adapter.setNotifyOnChange(false);
                adapter.clear();
                adapter.addAll(rows);
                adapter.notifyDataSetChanged();
                if (scrollToEnd && !rows.isEmpty()) {
                    list.setSelection(rows.size() - 1);
                }
                showStatus(rows.isEmpty() ? R.string.chat_empty : 0, false);
                ready = true;
                updateButtons();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (listener == this) {
                    stopListening();
                    showStatus(R.string.chat_read_error, true);
                }
            }
        };
        recent.addValueEventListener(listener);
    }

    private void stopListening() {
        if (listener != null) {
            recent.removeEventListener(listener);
            listener = null;
        }
        ready = false;
        if (recent != null) {
            updateButtons();
        }
    }

    private void sendText() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }
        sending = true;
        updateButtons();
        Map<String, Object> message = newMessage("text");
        message.put("text", text);
        messages.push().setValue(message).addOnCompleteListener(task -> {
            sending = false;
            updateButtons();
            if (task.isSuccessful()) {
                if (input.getText().toString().trim().equals(text)) {
                    input.getText().clear();
                }
                list.setSelection(adapter.getCount() - 1);
            } else {
                showError(R.string.chat_send_error);
            }
        });
    }

    private void openCamera() {
        File directory = new File(getCacheDir(), "chat-camera");
        try {
            if (!directory.isDirectory() && !directory.mkdirs()) {
                throw new IOException("Cannot create camera cache");
            }
            cameraFile = File.createTempFile("photo-", ".jpg", directory);
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".chatcamera", cameraFile);
            updateButtons();
            camera.launch(uri);
        } catch (IOException | ActivityNotFoundException | SecurityException error) {
            if (cameraFile != null) {
                cameraFile.delete();
                cameraFile = null;
            }
            updateButtons();
            showError(R.string.chat_camera_error);
        }
    }

    private void onPhotoTaken(boolean confirmed) {
        File photo = cameraFile;
        cameraFile = null;
        updateButtons();
        if (photo == null) {
            return;
        }
        if (!confirmed) {
            photo.delete();
            return;
        }
        if (photo.length() == 0) {
            showError(R.string.chat_photo_error);
            photo.delete();
            return;
        }
        sendPhoto(photo);
    }

    private void sendPhoto(File photo) {
        uploading = true;
        updateButtons();
        CompletableFuture.supplyAsync(() -> encodePhoto(photo))
                .whenComplete((image, failure) -> runOnUiThread(() -> {
                if (failure != null || image == null) {
                    finishUpload(photo, R.string.chat_photo_error);
                    return;
                }
                Map<String, Object> message = newMessage("image");
                message.put("image", image);
                messages.push().setValue(message).addOnCompleteListener(write -> {
                    if (write.isSuccessful()) {
                        list.setSelection(adapter.getCount() - 1);
                    }
                    finishUpload(photo, write.isSuccessful() ? 0 : R.string.chat_send_error);
                });
        }));
    }

    private static String encodePhoto(File photo) {
        ImageDecoder.Source source = ImageDecoder.createSource(photo);
        for (int limit : new int[]{1024, 640, 384}) {
            try {
                Bitmap bitmap = ImageDecoder.decodeBitmap(source, (decoder, info, ignored) -> {
                    int width = info.getSize().getWidth();
                    int height = info.getSize().getHeight();
                    float scale = Math.min(1f, (float) limit / Math.max(width, height));
                    decoder.setTargetSize(Math.max(1, Math.round(width * scale)),
                            Math.max(1, Math.round(height * scale)));
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
                ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
                boolean compressed = bitmap.compress(Bitmap.CompressFormat.JPEG, 75, jpeg);
                bitmap.recycle();
                if (compressed && jpeg.size() <= MAX_JPEG_BYTES) {
                    return Base64.encodeToString(jpeg.toByteArray(), Base64.NO_WRAP);
                }
            } catch (IOException error) {
                return null;
            }
        }
        return null;
    }

    private Map<String, Object> newMessage(String type) {
        Map<String, Object> message = new HashMap<>();
        message.put("senderId", myId);
        message.put("type", type);
        message.put("timestamp", ServerValue.TIMESTAMP);
        return message;
    }

    private void finishUpload(File photo, int error) {
        photo.delete();
        uploading = false;
        updateButtons();
        if (error != 0) {
            showError(error);
        }
    }

    private void updateButtons() {
        findViewById(R.id.chatCamera).setEnabled(ready && cameraFile == null && !uploading);
        findViewById(R.id.chatSend).setEnabled(ready && !sending);
        findViewById(R.id.chatUploading).setVisibility(uploading ? View.VISIBLE : View.GONE);
    }

    private void showStatus(int message, boolean retry) {
        status.setVisibility(message == 0 ? View.GONE : View.VISIBLE);
        if (message != 0) {
            status.setText(message);
        }
        findViewById(R.id.chatRetry).setVisibility(retry ? View.VISIBLE : View.GONE);
    }

    private void showError(int message) {
        if (!isDestroyed() && !isFinishing()) {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }

    private class MessageAdapter extends ArrayAdapter<DataSnapshot> {
        MessageAdapter() {
            super(ChatActivity.this, R.layout.item_chat_message);
        }

        @NonNull
        @Override
        public View getView(int position, View row, @NonNull ViewGroup parent) {
            if (row == null) {
                row = getLayoutInflater().inflate(R.layout.item_chat_message, parent, false);
            }
            DataSnapshot message = getItem(position);
            TextView sender = row.findViewById(R.id.messageSender);
            TextView text = row.findViewById(R.id.messageText);
            ImageView image = row.findViewById(R.id.messagePhoto);

            sender.setText(myId.equals(message.child("senderId").getValue())
                    ? getString(R.string.chat_me) : peerName);
            boolean photo = "image".equals(message.child("type").getValue());
            image.setVisibility(photo ? View.VISIBLE : View.GONE);
            text.setVisibility(photo ? View.GONE : View.VISIBLE);
            if (photo) {
                Object encoded = message.child("image").getValue();
                Object url = message.child("url").getValue();
                String source = encoded instanceof String
                        ? "data:image/jpeg;base64," + encoded
                        : url instanceof String ? (String) url : null;
                Glide.with(ChatActivity.this)
                        .load(source)
                        .placeholder(android.R.drawable.ic_menu_camera)
                        .error(android.R.drawable.ic_menu_report_image)
                        .fitCenter()
                        .into(image);
            } else {
                Glide.with(ChatActivity.this).clear(image);
                Object value = message.child("text").getValue();
                text.setText(value instanceof String ? (String) value : "");
            }
            return row;
        }
    }
}
