package com.example.booking_padel;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentContainerView;

import com.example.booking_padel.data.FirestoreHelper;
import com.example.booking_padel.model.Booking;
import com.example.booking_padel.model.CourtInfo;
import com.example.booking_padel.ui.BookingFragment;
import com.example.booking_padel.ui.HistoryFragment;
import com.example.booking_padel.ui.HomeFragment;
import com.example.booking_padel.util.Preferences;
import com.example.booking_padel.util.TopBarHelper;

/**
 * Main tabbed shell activity hosting HomeFragment, BookingFragment, and HistoryFragment.
 * Coordinates top bar transparency, floating pill bottom bar, edge-to-edge insets,
 * and navigation to LoginActivity / SuccessActivity.
 */
public class MainActivity extends AppCompatActivity
        implements HomeFragment.OnCourtSelectedListener, BookingFragment.OnBookingConfirmedListener {

    private static final String TAG = "MainActivity";

    public static final String TAB_HOME = "home";
    public static final String TAB_BOOKING = "booking";
    public static final String TAB_HISTORY = "history";

    private static final String STATE_ACTIVE_TAB = "state_active_tab";
    private static final String STATE_COURT_TYPE = "state_court_type";

    private View mainRoot;
    private FragmentContainerView fragmentContainer;
    private View topBarInclude;
    private LinearLayout bottomTabBar;

    private LinearLayout tabHome;
    private LinearLayout tabBook;
    private LinearLayout tabHistory;
    private ImageView imgTabHome;
    private ImageView imgTabBook;
    private ImageView imgTabHistory;
    private TextView txtTabHome;
    private TextView txtTabBook;
    private TextView txtTabHistory;

    private String activeTab = TAB_HOME;
    @Nullable
    private String selectedCourtType = null;

    private int lastSystemLeft = 0;
    private int lastSystemTop = 0;
    private int lastSystemRight = 0;
    private int lastBottomInset = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Preferences.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");

        if (FirestoreHelper.getCurrentUser() == null) {
            Intent loginIntent = new Intent(this, LoginActivity.class);
            startActivity(loginIntent);
            finish();
            return;
        }

        applyIntentExtras(getIntent());

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        bindViews();
        applyEdgeToEdgeInsets();
        TopBarHelper.bind(this, topBarInclude, true, () -> TopBarHelper.logoutTo(this, LoginActivity.class));
        setupTabListeners();

        if (savedInstanceState != null) {
            activeTab = normalizeTab(savedInstanceState.getString(STATE_ACTIVE_TAB, TAB_HOME));
            selectedCourtType = savedInstanceState.getString(STATE_COURT_TYPE, null);

            Fragment existing = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
            if (existing != null) {
                updateShellForTab(activeTab);
            } else {
                switchTab(activeTab, selectedCourtType);
            }
        } else {
            String initialTab = resolveTargetTab(getIntent());
            switchTab(initialTab, null);
        }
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
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        Log.d(TAG, "onNewIntent");
        setIntent(intent);
        applyIntentExtras(intent);

        String targetTab = intent.getStringExtra(SuccessActivity.EXTRA_TARGET_TAB);
        if (targetTab != null) {
            String normalized = normalizeTab(targetTab);
            if (TAB_HISTORY.equals(normalized) || TAB_BOOKING.equals(normalized) || TAB_HOME.equals(normalized)) {
                switchTab(normalized, null);
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_ACTIVE_TAB, activeTab);
        outState.putString(STATE_COURT_TYPE, selectedCourtType);
    }

    private void bindViews() {
        mainRoot = findViewById(R.id.main);
        fragmentContainer = findViewById(R.id.fragmentContainer);
        topBarInclude = findViewById(R.id.topBarInclude);
        bottomTabBar = findViewById(R.id.bottomTabBar);

        tabHome = findViewById(R.id.tabHome);
        tabBook = findViewById(R.id.tabBook);
        tabHistory = findViewById(R.id.tabHistory);

        imgTabHome = findViewById(R.id.imgTabHome);
        imgTabBook = findViewById(R.id.imgTabBook);
        imgTabHistory = findViewById(R.id.imgTabHistory);

        txtTabHome = findViewById(R.id.txtTabHome);
        txtTabBook = findViewById(R.id.txtTabBook);
        txtTabHistory = findViewById(R.id.txtTabHistory);
    }

    private void applyEdgeToEdgeInsets() {
        final int topBarInitialStart = topBarInclude.getPaddingStart();
        final int topBarInitialTop = topBarInclude.getPaddingTop();
        final int topBarInitialEnd = topBarInclude.getPaddingEnd();
        final int topBarInitialBottom = topBarInclude.getPaddingBottom();

        final ViewGroup.MarginLayoutParams tabBarParams =
                (ViewGroup.MarginLayoutParams) bottomTabBar.getLayoutParams();
        final int tabBarInitialLeftMargin = tabBarParams.leftMargin;
        final int tabBarInitialTopMargin = tabBarParams.topMargin;
        final int tabBarInitialRightMargin = tabBarParams.rightMargin;
        final int tabBarInitialBottomMargin = tabBarParams.bottomMargin;

        ViewCompat.setOnApplyWindowInsetsListener(mainRoot, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());

            topBarInclude.setPaddingRelative(
                    topBarInitialStart + systemBars.left,
                    topBarInitialTop + systemBars.top,
                    topBarInitialEnd + systemBars.right,
                    topBarInitialBottom
            );

            ViewGroup.MarginLayoutParams lp =
                    (ViewGroup.MarginLayoutParams) bottomTabBar.getLayoutParams();
            lp.setMargins(
                    tabBarInitialLeftMargin + systemBars.left,
                    tabBarInitialTopMargin,
                    tabBarInitialRightMargin + systemBars.right,
                    tabBarInitialBottomMargin + systemBars.bottom
            );
            bottomTabBar.setLayoutParams(lp);

            lastSystemLeft = systemBars.left;
            lastSystemTop = systemBars.top;
            lastSystemRight = systemBars.right;
            lastBottomInset = Math.max(systemBars.bottom, ime.bottom);
            applyFragmentContainerInsets();

            return insets;
        });
    }

    private void applyFragmentContainerInsets() {
        if (fragmentContainer == null) {
            return;
        }
        int topPadding = TAB_HOME.equals(activeTab) ? 0 : lastSystemTop;
        fragmentContainer.setPadding(
                lastSystemLeft,
                topPadding,
                lastSystemRight,
                lastBottomInset
        );
    }

    private void setupTabListeners() {
        tabHome.setOnClickListener(v -> {
            if (!TAB_HOME.equals(activeTab)
                    || getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) == null) {
                switchTab(TAB_HOME, null);
            }
        });

        tabBook.setOnClickListener(v -> {
            if (!TAB_BOOKING.equals(activeTab)
                    || getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) == null) {
                switchTab(TAB_BOOKING, null);
            }
        });

        tabHistory.setOnClickListener(v -> {
            if (!TAB_HISTORY.equals(activeTab)
                    || getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) == null) {
                switchTab(TAB_HISTORY, null);
            }
        });
    }

    public void switchTab(String tabKey, @Nullable String preselectedCourtType) {
        String normalizedTab = normalizeTab(tabKey);
        Fragment fragment;

        if (TAB_BOOKING.equals(normalizedTab)) {
            fragment = BookingFragment.newInstance(preselectedCourtType);
            selectedCourtType = preselectedCourtType;
        } else if (TAB_HISTORY.equals(normalizedTab)) {
            fragment = HistoryFragment.newInstance();
            selectedCourtType = null;
        } else {
            fragment = HomeFragment.newInstance();
            selectedCourtType = null;
        }

        activeTab = normalizedTab;

        getSupportFragmentManager()
                .beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, fragment, normalizedTab)
                .commit();

        updateShellForTab(normalizedTab);
    }

    private void updateShellForTab(String tabKey) {
        if (TAB_HOME.equals(tabKey)) {
            topBarInclude.setBackgroundColor(Color.TRANSPARENT);
        } else {
            topBarInclude.setBackgroundColor(ContextCompat.getColor(this, R.color.color_bg));
        }

        applyFragmentContainerInsets();

        int activeColor = ContextCompat.getColor(this, R.color.color_lime_ink);
        int inactiveColor = ContextCompat.getColor(this, R.color.color_bar_ink);

        applyTabStyle(tabHome, imgTabHome, txtTabHome, TAB_HOME.equals(tabKey), activeColor, inactiveColor);
        applyTabStyle(tabBook, imgTabBook, txtTabBook, TAB_BOOKING.equals(tabKey), activeColor, inactiveColor);
        applyTabStyle(tabHistory, imgTabHistory, txtTabHistory, TAB_HISTORY.equals(tabKey), activeColor, inactiveColor);
    }

    private void applyTabStyle(
            LinearLayout tabContainer,
            ImageView icon,
            TextView label,
            boolean isActive,
            int activeColor,
            int inactiveColor
    ) {
        if (isActive) {
            tabContainer.setBackgroundResource(R.drawable.bg_tab_active);
            ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(activeColor));
            label.setTextColor(activeColor);
        } else {
            tabContainer.setBackgroundResource(0);
            ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(inactiveColor));
            label.setTextColor(inactiveColor);
        }
        tabContainer.setSelected(isActive);
    }

    @Override
    public void onCourtSelected(String courtType) {
        switchTab(TAB_BOOKING, courtType);
    }

    @Override
    public void onBookingConfirmed(Booking savedBooking) {
        if (savedBooking == null) {
            return;
        }
        CourtInfo courtInfo = CourtInfo.getCourt(savedBooking.getType());
        String courtLabel = courtInfo != null ? courtInfo.getLabel() : savedBooking.getType();

        Intent intent = new Intent(this, SuccessActivity.class);
        intent.putExtra(SuccessActivity.EXTRA_CODE, savedBooking.getCode());
        intent.putExtra(SuccessActivity.EXTRA_COURT_LABEL, courtLabel);
        intent.putExtra(SuccessActivity.EXTRA_COURT_NUM, savedBooking.getCourt());
        intent.putExtra(SuccessActivity.EXTRA_DATE, savedBooking.getDate());
        intent.putExtra(SuccessActivity.EXTRA_START, savedBooking.getStart());
        intent.putExtra(SuccessActivity.EXTRA_HOURS, savedBooking.getHours());
        intent.putExtra(SuccessActivity.EXTRA_TOTAL, savedBooking.getTotal());
        intent.putExtra(SuccessActivity.EXTRA_PAY, savedBooking.getPay());
        startActivity(intent);
    }

    private void applyIntentExtras(@Nullable Intent intent) {
        if (intent == null) {
            return;
        }
        if (intent.hasExtra(LoginActivity.EXTRA_USER_NAME)) {
            String userName = intent.getStringExtra(LoginActivity.EXTRA_USER_NAME);
            if (userName != null && !userName.trim().isEmpty()) {
                Preferences.setUserName(this, userName);
            }
        }
    }

    private String resolveTargetTab(@Nullable Intent intent) {
        if (intent != null && intent.hasExtra(SuccessActivity.EXTRA_TARGET_TAB)) {
            return normalizeTab(intent.getStringExtra(SuccessActivity.EXTRA_TARGET_TAB));
        }
        return TAB_HOME;
    }

    private String normalizeTab(@Nullable String tabKey) {
        if (TAB_BOOKING.equals(tabKey) || SuccessActivity.TAB_BOOKING.equals(tabKey)) {
            return TAB_BOOKING;
        }
        if (TAB_HISTORY.equals(tabKey) || SuccessActivity.TAB_HISTORY.equals(tabKey)) {
            return TAB_HISTORY;
        }
        return TAB_HOME;
    }
}
