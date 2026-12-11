
package com.example.myapplication1;

import static com.example.myapplication1.UserStaticInfo.*;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import android.os.Vibrator;
import android.content.Context;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class SignActivity extends AppCompatActivity {

    static final String DATABASE_URL = "https://myapplication1-5c464-default-rtdb.firebaseio.com/";

    private EditText LoginTextView;
    private EditText PasswordTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign);

        Init();
    }

    private void Init() {
        LoginTextView = findViewById(R.id.LoginTextView);
        PasswordTextView = findViewById(R.id.PasswordTextView);
    }

    public void SignIn(View view) {

        if (!Transform.StringNoNull(getPassword())
                || !Transform.StringNoNull(getLogin())) {

            Transform.Vibrate(this);

            Toast.makeText(
                    SignActivity.this,
                    getResources().getString(R.string.NullParametersMessage),
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String login = getLogin();

        FirebaseDatabase database = FirebaseDatabase.getInstance(DATABASE_URL);

        DatabaseReference myRef =
                database.getReference(USERS_SIGN_IN_INFO);

        myRef.addListenerForSingleValueEvent(new ValueEventListener() {

            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {

                DataSnapshot userSnapshot = dataSnapshot.child(login);

                if (!userSnapshot.exists()) {
                    CantSignIn();
                    return;
                }

                Object value = userSnapshot
                        .child(PASSWORD)
                        .getValue();

                if (value != null &&
                        value.toString().equals(getPassword())) {

                    Object id = userSnapshot
                            .child(PROFILE_ID)
                            .getValue();

                    if (id == null) {
                        CantSignIn();
                        return;
                    }

                    getIext(id.toString());
                } else {
                    CantSignIn();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(
                        SignActivity.this,
                        "Ошибка Firebase: " + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void getIext(String profileId) {

        UserStaticInfo.profileId = profileId;

        Intent intent = new Intent(
                SignActivity.this,
                MainActivity.class
        );
        intent.putExtra(PROFILE_ID, profileId);

        startActivity(intent);
        finish();
    }

    private void CantSignIn() {
        Toast.makeText(
                SignActivity.this,
                getResources().getString(R.string.CantSignInMessage),
                Toast.LENGTH_SHORT
        ).show();
    }

    private String getLogin() {
        return LoginTextView.getText().toString().trim();
    }

    private String getPassword() {
        return PasswordTextView.getText().toString();
    }
}
