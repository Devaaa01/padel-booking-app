package com.example.booking_padel.util;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.example.booking_padel.R;
import com.example.booking_padel.data.FirestoreHelper;

/**
 * Helper to wire top bar interactions consistently across activities:
 * - Brand heading and styling
 * - Real Sun/Moon Light/Dark theme toggle pill
 * - Optional logout action with session and auth cleanup
 */
public final class TopBarHelper {

    private static final String TAG = "TopBarHelper";

    private TopBarHelper() {
        // Utility class
    }

    /**
     * Binds top bar views without custom logout action.
     */
    public static void bind(@NonNull AppCompatActivity activity, @NonNull View topBarRoot, boolean showLogout) {
        bind(activity, topBarRoot, showLogout, null);
    }

    /**
     * Binds top bar views with optional custom logout callback.
     *
     * @param activity   Host AppCompatActivity
     * @param topBarRoot Root view of the included view_topbar layout
     * @param showLogout Whether the logout button should be visible
     * @param onLogout   Optional callback run upon clicking logout (after auth + session cleared)
     */
    public static void bind(
            @NonNull final AppCompatActivity activity,
            @NonNull View topBarRoot,
            boolean showLogout,
            @Nullable final Runnable onLogout
    ) {
        View btnLogout = topBarRoot.findViewById(R.id.btnLogout);
        if (btnLogout != null) {
            btnLogout.setVisibility(showLogout ? View.VISIBLE : View.GONE);
            if (showLogout) {
                btnLogout.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        performLogout(activity, onLogout);
                    }
                });
            } else {
                btnLogout.setOnClickListener(null);
            }
        }

        final View btnThemeToggle = topBarRoot.findViewById(R.id.btnThemeToggle);
        if (btnThemeToggle != null) {
            syncThemeSwitch(activity, topBarRoot);
            btnThemeToggle.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean nextDark = !Preferences.isDarkMode(activity);
                    Log.d(TAG, "Theme toggle changed by user to dark=" + nextDark);
                    Preferences.setDarkMode(activity, nextDark);
                    Preferences.applySavedTheme(activity);
                }
            });
        }
    }

    public static void syncThemeSwitch(@NonNull Activity activity, @Nullable View topBarRoot) {
        if (topBarRoot == null) {
            return;
        }
        View btnThemeToggle = topBarRoot.findViewById(R.id.btnThemeToggle);
        View pillSun = topBarRoot.findViewById(R.id.pillSun);
        View pillMoon = topBarRoot.findViewById(R.id.pillMoon);
        ImageView imgSun = topBarRoot.findViewById(R.id.imgThemeSun);
        ImageView imgMoon = topBarRoot.findViewById(R.id.imgThemeMoon);

        boolean darkMode = Preferences.isDarkMode(activity);
        int activeIconColor = ContextCompat.getColor(activity, R.color.color_lime_ink);
        int inactiveIconColor = ContextCompat.getColor(activity, R.color.color_muted);

        if (pillSun != null) {
            pillSun.setBackgroundResource(darkMode ? 0 : R.drawable.bg_theme_pill_active);
        }
        if (pillMoon != null) {
            pillMoon.setBackgroundResource(darkMode ? R.drawable.bg_theme_pill_active : 0);
        }
        if (imgSun != null) {
            ImageViewCompat.setImageTintList(
                    imgSun,
                    ColorStateList.valueOf(darkMode ? inactiveIconColor : activeIconColor)
            );
        }
        if (imgMoon != null) {
            ImageViewCompat.setImageTintList(
                    imgMoon,
                    ColorStateList.valueOf(darkMode ? activeIconColor : inactiveIconColor)
            );
        }
        if (btnThemeToggle != null) {
            btnThemeToggle.setSelected(darkMode);
        }
    }

    /**
     * Clears Firebase auth, removes user session in Preferences, and runs onLogout callback if provided.
     */
    public static void performLogout(@NonNull Activity activity, @Nullable Runnable onLogout) {
        FirestoreHelper.signOut(activity);
        Preferences.clearSession(activity);
        Log.d(TAG, "User logged out");

        if (onLogout != null) {
            onLogout.run();
        }
    }

    /**
     * Convenience method to perform logout and navigate to an Activity destination class.
     * Ensures clean compilation when the target class is passed dynamically.
     */
    public static void logoutTo(@NonNull Activity activity, @NonNull Class<? extends Activity> destinationClass) {
        performLogout(activity, null);
        Intent intent = new Intent(activity, destinationClass);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
