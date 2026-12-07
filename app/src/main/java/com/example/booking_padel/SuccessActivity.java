package com.example.booking_padel;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.booking_padel.model.CourtInfo;
import com.example.booking_padel.ui.PadelCourtHeroView;
import com.example.booking_padel.util.BookingLogic;
import com.example.booking_padel.util.Preferences;
import com.example.booking_padel.util.TopBarHelper;

/**
 * Booking confirmation screen matching Screen 5 of padel-ui.
 * Displays celebratory hero court animation, dark ticket card, and tab navigation back to MainActivity.
 */
public class SuccessActivity extends AppCompatActivity {

    private static final String TAG = "SuccessActivity";

    public static final String EXTRA_CODE = "extra_code";
    public static final String EXTRA_COURT_LABEL = "extra_court_label";
    public static final String EXTRA_COURT_NUM = "extra_court_num";
    public static final String EXTRA_DATE = "extra_date";
    public static final String EXTRA_START = "extra_start";
    public static final String EXTRA_HOURS = "extra_hours";
    public static final String EXTRA_TOTAL = "extra_total";
    public static final String EXTRA_PAY = "extra_pay";
    public static final String EXTRA_TARGET_TAB = "extra_target_tab";
    public static final String TAB_HISTORY = "history";
    public static final String TAB_BOOKING = "booking";

    private PadelCourtHeroView heroCourt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Preferences.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_success);

        final View mainRoot = findViewById(R.id.main);
        final View topBarInclude = findViewById(R.id.topBarInclude);
        final View scrollSuccess = findViewById(R.id.scrollSuccess);

        final int topBarInitialStart = topBarInclude != null ? topBarInclude.getPaddingStart() : 0;
        final int topBarInitialTop = topBarInclude != null ? topBarInclude.getPaddingTop() : 0;
        final int topBarInitialEnd = topBarInclude != null ? topBarInclude.getPaddingEnd() : 0;
        final int topBarInitialBottom = topBarInclude != null ? topBarInclude.getPaddingBottom() : 0;

        final int scrollInitialStart = scrollSuccess != null ? scrollSuccess.getPaddingStart() : 0;
        final int scrollInitialTop = scrollSuccess != null ? scrollSuccess.getPaddingTop() : 0;
        final int scrollInitialEnd = scrollSuccess != null ? scrollSuccess.getPaddingEnd() : 0;
        final int scrollInitialBottom = scrollSuccess != null ? scrollSuccess.getPaddingBottom() : 0;

        ViewCompat.setOnApplyWindowInsetsListener(mainRoot, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            if (topBarInclude != null) {
                topBarInclude.setPaddingRelative(
                        topBarInitialStart + systemBars.left,
                        topBarInitialTop + systemBars.top,
                        topBarInitialEnd + systemBars.right,
                        topBarInitialBottom
                );
            }
            if (scrollSuccess != null) {
                scrollSuccess.setPaddingRelative(
                        scrollInitialStart + systemBars.left,
                        scrollInitialTop,
                        scrollInitialEnd + systemBars.right,
                        scrollInitialBottom + systemBars.bottom
                );
            }
            return insets;
        });

        if (topBarInclude != null) {
            TopBarHelper.bind(this, topBarInclude, false, null);
        }

        heroCourt = findViewById(R.id.heroCourt);
        if (heroCourt != null) {
            heroCourt.cheer();
        }

        bindTicketDetails(getIntent());

        Button btnViewHistory = findViewById(R.id.btnViewHistory);
        Button btnBookAgain = findViewById(R.id.btnBookAgain);

        btnViewHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                navigateToMain(TAB_HISTORY);
            }
        });

        btnBookAgain.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                navigateToMain(TAB_BOOKING);
            }
        });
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
        TopBarHelper.syncThemeSwitch(this, findViewById(R.id.topBarInclude));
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
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }

    private void bindTicketDetails(Intent intent) {
        TextView txtTicketCode = findViewById(R.id.txtTicketCode);
        TextView txtTicketCourt = findViewById(R.id.txtTicketCourt);
        TextView txtTicketDateTime = findViewById(R.id.txtTicketDateTime);
        TextView txtTicketTotalPay = findViewById(R.id.txtTicketTotalPay);

        String code = intent != null ? intent.getStringExtra(EXTRA_CODE) : null;
        if (code == null || code.trim().isEmpty()) {
            code = "SP-0000";
        }

        String courtLabel = intent != null ? intent.getStringExtra(EXTRA_COURT_LABEL) : null;
        if (courtLabel == null || courtLabel.trim().isEmpty()) {
            courtLabel = getString(R.string.court_outdoor);
        } else {
            CourtInfo info = CourtInfo.getCourt(courtLabel);
            if (info != null && info.getLabel() != null) {
                courtLabel = info.getLabel();
            }
        }

        int courtNum = intent != null ? intent.getIntExtra(EXTRA_COURT_NUM, 1) : 1;
        if (courtNum <= 0) {
            courtNum = 1;
        }

        String date = intent != null ? intent.getStringExtra(EXTRA_DATE) : null;
        if (date == null || date.trim().isEmpty()) {
            date = BookingLogic.ymdOffset(0);
        }

        int start = intent != null ? intent.getIntExtra(EXTRA_START, CourtInfo.OPEN_HOUR) : CourtInfo.OPEN_HOUR;
        int hours = intent != null ? intent.getIntExtra(EXTRA_HOURS, 1) : 1;
        if (hours <= 0) {
            hours = 1;
        }

        long total = intent != null ? intent.getLongExtra(EXTRA_TOTAL, 0L) : 0L;
        if (total < 0L) {
            total = 0L;
        }

        String pay = intent != null ? intent.getStringExtra(EXTRA_PAY) : null;
        if (pay == null || pay.trim().isEmpty()) {
            pay = "google";
        }
        String payLabel = CourtInfo.getPaymentLabel(pay);
        if (payLabel == null || payLabel.trim().isEmpty()) {
            payLabel = pay;
        }

        txtTicketCode.setText(code);
        txtTicketCourt.setText(getString(R.string.booking_card_title_format, courtLabel, courtNum));

        String prettyDate = BookingLogic.prettyDate(date);
        String startStr = BookingLogic.formatHour(start);
        String endStr = BookingLogic.formatHour(start + hours);
        txtTicketDateTime.setText(getString(R.string.booking_card_meta_format, prettyDate, startStr, endStr, ""));

        String formattedTotal = BookingLogic.formatRupiah(total);
        txtTicketTotalPay.setText(getString(R.string.ticket_total_via_format, formattedTotal, payLabel));
    }

    private void navigateToMain(String targetTab) {
        Intent intent = new Intent(SuccessActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(EXTRA_TARGET_TAB, targetTab);
        startActivity(intent);
        finish();
    }
}
