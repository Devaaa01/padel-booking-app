package com.example.booking_padel.ui;

import android.content.Context;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.booking_padel.R;
import com.example.booking_padel.data.FirestoreHelper;
import com.example.booking_padel.model.Booking;
import com.example.booking_padel.model.CourtInfo;
import com.example.booking_padel.util.BookingLogic;
import com.example.booking_padel.util.Preferences;
import com.google.firebase.auth.FirebaseUser;

import java.util.Calendar;
import java.util.List;

/**
 * Home screen fragment matching Screen 2 of padel-ui.
 * Shows hero court view, greeting, 3 court cards with real-time slot meters,
 * and next booking ticket card or empty state.
 */
public class HomeFragment extends Fragment {

    public interface OnCourtSelectedListener {
        void onCourtSelected(String courtType);
    }

    private OnCourtSelectedListener listener;

    private TextView txtHomeGreet;
    private View cardOutdoor;
    private View cardIndoor;
    private View cardGlass;
    private TextView txtSlotsOutdoor;
    private TextView txtSlotsIndoor;
    private TextView txtSlotsGlass;
    private ProgressBar progressOutdoor;
    private ProgressBar progressIndoor;
    private ProgressBar progressGlass;
    private FrameLayout containerNextBooking;
    private boolean skipNextResumeFetch = false;

    public static HomeFragment newInstance() {
        return new HomeFragment();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnCourtSelectedListener) {
            listener = (OnCourtSelectedListener) context;
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        listener = null;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        txtHomeGreet = view.findViewById(R.id.txtHomeGreet);
        cardOutdoor = view.findViewById(R.id.cardOutdoor);
        cardIndoor = view.findViewById(R.id.cardIndoor);
        cardGlass = view.findViewById(R.id.cardGlass);

        txtSlotsOutdoor = view.findViewById(R.id.txtSlotsOutdoor);
        txtSlotsIndoor = view.findViewById(R.id.txtSlotsIndoor);
        txtSlotsGlass = view.findViewById(R.id.txtSlotsGlass);

        progressOutdoor = view.findViewById(R.id.progressOutdoor);
        progressIndoor = view.findViewById(R.id.progressIndoor);
        progressGlass = view.findViewById(R.id.progressGlass);

        containerNextBooking = view.findViewById(R.id.containerNextBooking);

        cardOutdoor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onCourtSelected(CourtInfo.TYPE_OUTDOOR);
                }
            }
        });

        cardIndoor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onCourtSelected(CourtInfo.TYPE_INDOOR);
                }
            }
        });

        cardGlass.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onCourtSelected(CourtInfo.TYPE_GLASS);
                }
            }
        });

        updateGreeting();
        skipNextResumeFetch = true;
        loadHomeData();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateGreeting();
        if (skipNextResumeFetch) {
            skipNextResumeFetch = false;
            return;
        }
        loadHomeData();
    }

    private void updateGreeting() {
        if (!isAdded() || getContext() == null) {
            return;
        }
        FirebaseUser user = FirestoreHelper.getCurrentUser();
        String email = user != null ? user.getEmail() : "";
        String fullName = Preferences.getUserName(requireContext());
        if ((fullName == null || Preferences.DEFAULT_USER_NAME.equals(fullName))
                && user != null && user.getDisplayName() != null && !user.getDisplayName().trim().isEmpty()) {
            fullName = user.getDisplayName();
        }
        String first = BookingLogic.firstName(fullName, email);
        txtHomeGreet.setText(getString(R.string.home_greet_format, first));
    }

    private void loadHomeData() {
        if (!isAdded() || getContext() == null) {
            return;
        }

        String todayYmd = BookingLogic.ymdOffset(0);
        Calendar now = Calendar.getInstance();
        final int nowHour = now.get(Calendar.HOUR_OF_DAY);

        // Load today's schedule for slot meters
        FirestoreHelper.fetchBookingsByDate(todayYmd, new FirestoreHelper.BookingsCallback() {
            @Override
            public void onSuccess(List<Booking> bookings) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                renderCourtSlots(bookings, todayYmd, nowHour);
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                // Fallback to empty calculations if network failure
                renderCourtSlots(null, todayYmd, nowHour);
            }
        });

        // Load user's bookings for next booking card
        FirebaseUser user = FirestoreHelper.getCurrentUser();
        if (user != null) {
            FirestoreHelper.fetchUserBookings(user.getUid(), new FirestoreHelper.BookingsCallback() {
                @Override
                public void onSuccess(List<Booking> bookings) {
                    if (!isAdded() || getContext() == null) {
                        return;
                    }
                    Booking next = BookingLogic.findNextBooking(bookings, todayYmd, nowHour);
                    renderNextBooking(next);
                }

                @Override
                public void onError(String message) {
                    if (!isAdded() || getContext() == null) {
                        return;
                    }
                    renderNextBooking(null);
                }
            });
        } else {
            renderNextBooking(null);
        }
    }

    private void renderCourtSlots(List<Booking> bookings, String todayYmd, int nowHour) {
        if (!isAdded() || getContext() == null) {
            return;
        }

        // Outdoor
        int[] outdoor = BookingLogic.countFreeSlotsToday(bookings, CourtInfo.TYPE_OUTDOOR, todayYmd, nowHour);
        int outdoorPct = BookingLogic.freePercent(outdoor[0], outdoor[1]);
        txtSlotsOutdoor.setText(getSlotString(outdoor[0]));
        progressOutdoor.setProgress(outdoorPct);

        // Indoor
        int[] indoor = BookingLogic.countFreeSlotsToday(bookings, CourtInfo.TYPE_INDOOR, todayYmd, nowHour);
        int indoorPct = BookingLogic.freePercent(indoor[0], indoor[1]);
        txtSlotsIndoor.setText(getSlotString(indoor[0]));
        progressIndoor.setProgress(indoorPct);

        // Glass
        int[] glass = BookingLogic.countFreeSlotsToday(bookings, CourtInfo.TYPE_GLASS, todayYmd, nowHour);
        int glassPct = BookingLogic.freePercent(glass[0], glass[1]);
        txtSlotsGlass.setText(getSlotString(glass[0]));
        progressGlass.setProgress(glassPct);
    }

    private String getSlotString(int count) {
        if (count == 1) {
            return getString(R.string.open_slots_today_singular, count);
        } else {
            return getString(R.string.open_slots_today_plural, count);
        }
    }

    private void renderNextBooking(Booking next) {
        if (!isAdded() || getContext() == null || containerNextBooking == null) {
            return;
        }

        containerNextBooking.removeAllViews();
        Context ctx = requireContext();

        if (next == null) {
            // Render dashed empty state
            TextView emptyView = new TextView(ctx);
            emptyView.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            emptyView.setBackgroundResource(R.drawable.bg_empty_dashed);
            int pad = dpToPx(22);
            emptyView.setPadding(pad, pad, pad, pad);
            emptyView.setGravity(Gravity.CENTER);
            emptyView.setText(R.string.home_empty_next);
            emptyView.setTextColor(ContextCompat.getColor(ctx, R.color.color_muted));
            emptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            containerNextBooking.addView(emptyView);
        } else {
            // Render styled booking card (matching padel-ui bookingCard(next, false) without cancel button)
            LinearLayout card = new LinearLayout(ctx);
            card.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_booking_card);
            int pad = dpToPx(16);
            card.setPadding(pad, pad, pad, pad);

            // Row 1: Court label + Court number left, Total price right
            RelativeLayout row1 = new RelativeLayout(ctx);
            row1.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));

            CourtInfo info = CourtInfo.getCourt(next.getType());
            String courtLabel = info != null ? info.getLabel() : next.getType();
            TextView txtTitle = new TextView(ctx);
            RelativeLayout.LayoutParams lpTitle = new RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lpTitle.addRule(RelativeLayout.ALIGN_PARENT_START);
            txtTitle.setLayoutParams(lpTitle);
            txtTitle.setText(getString(R.string.booking_card_title_format, courtLabel, next.getCourt()));
            txtTitle.setTextColor(ContextCompat.getColor(ctx, R.color.color_ink));
            txtTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            txtTitle.setTypeface(txtTitle.getTypeface(), android.graphics.Typeface.BOLD);
            row1.addView(txtTitle);

            TextView txtTotal = new TextView(ctx);
            RelativeLayout.LayoutParams lpTotal = new RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lpTotal.addRule(RelativeLayout.ALIGN_PARENT_END);
            txtTotal.setLayoutParams(lpTotal);
            txtTotal.setText(BookingLogic.formatRupiah(next.getTotal()));
            txtTotal.setTextColor(ContextCompat.getColor(ctx, R.color.color_ink));
            txtTotal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            txtTotal.setTypeface(txtTotal.getTypeface(), android.graphics.Typeface.BOLD);
            row1.addView(txtTotal);

            card.addView(row1);

            // Row 2: Meta description (Date, start-end time, extras)
            TextView txtMeta = new TextView(ctx);
            LinearLayout.LayoutParams lpMeta = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lpMeta.topMargin = dpToPx(4);
            txtMeta.setLayoutParams(lpMeta);

            String prettyDate = BookingLogic.prettyDate(next.getDate());
            String startTime = BookingLogic.formatHour(next.getStart());
            String endTime = BookingLogic.formatHour(next.getStart() + next.getHours());
            StringBuilder extrasSb = new StringBuilder();
            if (next.getExtras() != null && !next.getExtras().isEmpty()) {
                extrasSb.append(" + ");
                for (int i = 0; i < next.getExtras().size(); i++) {
                    if (i > 0) extrasSb.append(", ");
                    String extraKey = next.getExtras().get(i);
                    extrasSb.append(CourtInfo.getExtraLabel(extraKey).toLowerCase());
                }
            }
            txtMeta.setText(getString(R.string.booking_card_meta_format, prettyDate, startTime, endTime, extrasSb.toString()));
            txtMeta.setTextColor(ContextCompat.getColor(ctx, R.color.color_muted));
            txtMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            card.addView(txtMeta);

            // Row 3: Code + Payment method
            TextView txtCodePay = new TextView(ctx);
            LinearLayout.LayoutParams lpCode = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lpCode.topMargin = dpToPx(4);
            txtCodePay.setLayoutParams(lpCode);
            String payLabel = CourtInfo.getPaymentLabel(next.getPay());
            txtCodePay.setText(getString(R.string.booking_card_code_pay_format, next.getCode(), payLabel));
            txtCodePay.setTextColor(ContextCompat.getColor(ctx, R.color.color_muted));
            txtCodePay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            card.addView(txtCodePay);

            containerNextBooking.addView(card);
        }
    }

    private int dpToPx(int dp) {
        if (getContext() == null) return dp;
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }
}
