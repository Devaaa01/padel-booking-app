package com.example.booking_padel;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.booking_padel.data.FirestoreHelper;
import com.example.booking_padel.util.BookingLogic;
import com.example.booking_padel.util.Preferences;
import com.example.booking_padel.util.TopBarHelper;
import com.google.firebase.auth.FirebaseUser;

import java.util.Locale;

/**
 * Login / Sign up screen matching Screen 1 of padel-ui.
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";
    private static final String STATE_REGISTER_MODE = "state_register_mode";

    public static final String EXTRA_USER_NAME = "extra_user_name";
    public static final String EXTRA_USER_EMAIL = "extra_user_email";

    private View topBarInclude;
    private LinearLayout loginScrollContent;
    private TextView tabLogin;
    private TextView tabSignup;
    private LinearLayout groupFullName;
    private EditText edtFullName;
    private EditText edtEmail;
    private EditText edtPassword;
    private TextView btnTogglePassword;
    private TextView txtAuthError;
    private Button btnAuthSubmit;

    private boolean isRegisterMode = false;
    private boolean isPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Preferences.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");

        FirebaseUser currentUser = FirestoreHelper.getCurrentUser();
        if (currentUser != null) {
            String savedName = Preferences.getUserName(this);
            String email = currentUser.getEmail() != null ? currentUser.getEmail() : "";
            launchMainActivity(savedName, email);
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        if (savedInstanceState != null) {
            isRegisterMode = savedInstanceState.getBoolean(STATE_REGISTER_MODE, false);
        }

        bindViews();
        applyEdgeToEdgeInsets();
        TopBarHelper.bind(this, topBarInclude, false, null);
        setupListeners();
        updateAuthModeUi(false);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        TopBarHelper.syncThemeSwitch(this, topBarInclude);
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop");
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_REGISTER_MODE, isRegisterMode);
    }

    private void bindViews() {
        topBarInclude = findViewById(R.id.topBarInclude);
        loginScrollContent = findViewById(R.id.loginScrollContent);
        tabLogin = findViewById(R.id.tabLogin);
        tabSignup = findViewById(R.id.tabSignup);
        groupFullName = findViewById(R.id.groupFullName);
        edtFullName = findViewById(R.id.edtFullName);
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        btnTogglePassword = findViewById(R.id.btnTogglePassword);
        txtAuthError = findViewById(R.id.txtAuthError);
        btnAuthSubmit = findViewById(R.id.btnAuthSubmit);
    }

    private void applyEdgeToEdgeInsets() {
        final int topBarLeft = topBarInclude.getPaddingLeft();
        final int topBarTop = topBarInclude.getPaddingTop();
        final int topBarRight = topBarInclude.getPaddingRight();
        final int topBarBottom = topBarInclude.getPaddingBottom();

        final int contentLeft = loginScrollContent.getPaddingLeft();
        final int contentTop = loginScrollContent.getPaddingTop();
        final int contentRight = loginScrollContent.getPaddingRight();
        final int contentBottom = loginScrollContent.getPaddingBottom();

        View rootView = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets combined = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime()
            );
            topBarInclude.setPadding(
                    topBarLeft + combined.left,
                    topBarTop + combined.top,
                    topBarRight + combined.right,
                    topBarBottom
            );
            loginScrollContent.setPadding(
                    contentLeft + combined.left,
                    contentTop,
                    contentRight + combined.right,
                    contentBottom + combined.bottom
            );
            return insets;
        });
    }

    private void setupListeners() {
        tabLogin.setOnClickListener(v -> {
            if (isRegisterMode) {
                isRegisterMode = false;
                updateAuthModeUi(true);
            }
        });

        tabSignup.setOnClickListener(v -> {
            if (!isRegisterMode) {
                isRegisterMode = true;
                updateAuthModeUi(true);
            }
        });

        btnTogglePassword.setOnClickListener(v -> togglePasswordVisibility());

        btnAuthSubmit.setOnClickListener(v -> attemptAuthSubmit());

        edtPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptAuthSubmit();
                return true;
            }
            return false;
        });
    }

    private void updateAuthModeUi(boolean clearError) {
        int selectedTextColor = ContextCompat.getColor(this, R.color.color_bg);
        int unselectedTextColor = ContextCompat.getColor(this, R.color.color_muted);

        if (isRegisterMode) {
            tabLogin.setBackgroundResource(0);
            tabLogin.setTextColor(unselectedTextColor);
            tabLogin.setSelected(false);

            tabSignup.setBackgroundResource(R.drawable.bg_seg_selected);
            tabSignup.setTextColor(selectedTextColor);
            tabSignup.setSelected(true);

            groupFullName.setVisibility(View.VISIBLE);
            btnAuthSubmit.setText(R.string.btn_create_account);
        } else {
            tabLogin.setBackgroundResource(R.drawable.bg_seg_selected);
            tabLogin.setTextColor(selectedTextColor);
            tabLogin.setSelected(true);

            tabSignup.setBackgroundResource(0);
            tabSignup.setTextColor(unselectedTextColor);
            tabSignup.setSelected(false);

            groupFullName.setVisibility(View.GONE);
            btnAuthSubmit.setText(R.string.btn_login);
        }

        if (clearError) {
            txtAuthError.setText("");
        }
    }

    private void togglePasswordVisibility() {
        int selectionStart = edtPassword.getSelectionStart();
        int selectionEnd = edtPassword.getSelectionEnd();

        isPasswordVisible = !isPasswordVisible;
        if (isPasswordVisible) {
            edtPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            btnTogglePassword.setText(R.string.action_hide);
        } else {
            edtPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            btnTogglePassword.setText(R.string.action_show);
        }

        if (selectionStart >= 0 && selectionEnd >= 0) {
            edtPassword.setSelection(selectionStart, selectionEnd);
        }
    }

    private void attemptAuthSubmit() {
        if (!btnAuthSubmit.isEnabled()) {
            return;
        }

        String name = edtFullName.getText().toString().trim();
        String email = edtEmail.getText().toString().trim().toLowerCase(Locale.US);
        String password = edtPassword.getText().toString();

        if (isRegisterMode) {
            String nameError = BookingLogic.validateName(name);
            if (nameError != null) {
                txtAuthError.setText(nameError);
                edtFullName.requestFocus();
                return;
            }
        }

        String emailError = BookingLogic.validateEmail(email);
        if (emailError != null) {
            txtAuthError.setText(emailError);
            edtEmail.requestFocus();
            return;
        }

        String passwordError = BookingLogic.validatePassword(password);
        if (passwordError != null) {
            txtAuthError.setText(passwordError);
            edtPassword.requestFocus();
            return;
        }

        txtAuthError.setText("");
        btnAuthSubmit.setEnabled(false);

        FirestoreHelper.AuthCallback authCallback = new FirestoreHelper.AuthCallback() {
            @Override
            public void onSuccess(String uid, String resolvedName, String resolvedEmail) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Preferences.setUserName(LoginActivity.this, resolvedName);
                launchMainActivity(resolvedName, resolvedEmail);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                btnAuthSubmit.setEnabled(true);
                txtAuthError.setText(message != null && !message.trim().isEmpty()
                        ? message
                        : getString(R.string.err_auth_failed));
            }
        };

        if (isRegisterMode) {
            FirestoreHelper.register(name, email, password, authCallback);
        } else {
            FirestoreHelper.login(email, password, authCallback);
        }
    }

    private void launchMainActivity(String name, String email) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(EXTRA_USER_NAME, name);
        intent.putExtra(EXTRA_USER_EMAIL, email);
        startActivity(intent);
        finish();
    }
}
