package com.example.myapplication1;

import static com.example.myapplication1.UserStaticInfo.POSITION;
import static com.example.myapplication1.UserStaticInfo.users;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    ListView listView;
    Context context;
    LayoutInflater layoutInflater;
    static UserListAdapter userListAdapter;

    FrameLayout UserPanel;
    static TextView NameTextView, StateTextView, AgeTextView;
    int positionActiveUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        new UserStaticInfo();
        Init();
    }

    private void Init() {
        UserPanel = findViewById(R.id.userPanel);
        NameTextView = findViewById(R.id.NameTextView);
        StateTextView = findViewById(R.id.StateTextView);
        AgeTextView = findViewById(R.id.AgeTextView);
        listView = findViewById(R.id.listView);
        context = this;
        layoutInflater = LayoutInflater.from(context);
        userListAdapter = new UserListAdapter();
        listView.setAdapter(userListAdapter);
        findViewById(R.id.openChat).setOnClickListener(this::chooseChat);
    }

    private void chooseChat(View button) {
        String myId = getIntent().getStringExtra(UserStaticInfo.PROFILE_ID);
        if (myId == null || myId.isEmpty()) {
            Toast.makeText(this, R.string.chat_login_required, Toast.LENGTH_SHORT).show();
            return;
        }

        button.setEnabled(false);
        FirebaseDatabase.getInstance(SignActivity.DATABASE_URL)
                .getReference(UserStaticInfo.USERS_PROFILE_INFO).get()
                .addOnCompleteListener(this, task -> {
                    if (isFinishing()) {
                        return;
                    }
                    button.setEnabled(true);
                    if (!task.isSuccessful()) {
                        Toast.makeText(this, R.string.chat_profiles_error, Toast.LENGTH_LONG).show();
                        return;
                    }

                    List<String> ids = new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (DataSnapshot profile : task.getResult().getChildren()) {
                        String id = profile.getKey();
                        if (id == null || id.equals(myId)) {
                            continue;
                        }
                        Object name = profile.child(UserStaticInfo.NAME).getValue();
                        ids.add(id);
                        names.add(name instanceof String && !((String) name).trim().isEmpty()
                                ? (String) name : id);
                    }

                    if (ids.isEmpty()) {
                        Toast.makeText(this, R.string.chat_no_profiles, Toast.LENGTH_LONG).show();
                        return;
                    }
                    new AlertDialog.Builder(this)
                            .setTitle(R.string.chat_choose_profile)
                            .setItems(names.toArray(new String[0]), (dialog, index) ->
                                    startActivity(ChatActivity.intent(this, myId, ids.get(index),
                                            names.get(index))))
                            .show();
                });
    }

    @Override
    protected void onStart() {
        super.onStart();
        findViewById(R.id.openChat).setEnabled(true);
    }

    private void UserVisibility(boolean visible) {
        if (visible)
            UserPanel.setVisibility(View.VISIBLE);
        else
            UserPanel.setVisibility(View.GONE);
    }

    public void BackToList(View view) {
        UserVisibility(false);
    }

    public void EditUser(View view) {
        GoToUserProfile(positionActiveUser);
    }

    public void GoToUserProfile(int position) {
        Intent intent = new Intent(context, UserActivity.class);
        intent.putExtra(POSITION, position);
        startActivity(intent);
    }

    public static void UpdateListAndUserPanel(User user) {
        userListAdapter.notifyDataSetChanged();
        InitPanel(user);
    }

    private static void InitPanel(User item) {
        NameTextView.setText(item.getName());
        StateTextView.setText(item.getState());
        AgeTextView.setText(String.valueOf(item.getAge()));
    }

    private class UserListAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return users.size();
        }

        @Override
        public User getItem(int position) {
            return users.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @SuppressLint("ViewHolder")
        @Override
        public View getView(final int position, View currentView, ViewGroup parent) {
            User currentUser = getItem(position);
            currentView = layoutInflater.inflate(R.layout.item_user, parent, false);

            TextView nameView = currentView.findViewById(R.id.NameTextView);
            TextView stateView = currentView.findViewById(R.id.StateTextView);
            FrameLayout StateRound = currentView.findViewById(R.id.StateRound);

            nameView.setText(currentUser.getName());
            stateView.setText(currentUser.getState());

            switch (currentUser.getStateSignal()) {
                case 0:
                    StateRound.setBackgroundResource(R.drawable.back_offline);
                    break;
                case 1:
                    StateRound.setBackgroundResource(R.drawable.back_online);
                    break;
                case 2:
                    StateRound.setBackgroundResource(R.drawable.back_departed);
                    break;
            }

            currentView.setOnClickListener((view) -> {
                positionActiveUser = position;
                InitPanel(getItem(position));
                UserVisibility(true);
            });

            return currentView;
        }
    }
}
