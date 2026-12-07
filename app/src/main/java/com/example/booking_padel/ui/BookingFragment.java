package com.example.booking_padel.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.DatePicker;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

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

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Booking form fragment matching Screen 3 of padel-ui.
 * Provides Court type Spinner, DatePickerDialog, 4-column time slot grid,
 * duration SeekBar (1-5h), equipment CheckBoxes, payment RadioGroup, and live summary.
 */
public class BookingFragment extends Fragment {

    public interface OnBookingConfirmedListener {
        void onBookingConfirmed(Booking savedBooking);
    }

    private static final String TAG = "BookingFragment";
    private static final String ARG_COURT_TYPE = "arg_court_type";

    private static final String STATE_COURT_TYPE = "state_court_type";
    private static final String STATE_DATE = "state_date";
    private static final String STATE_HOUR = "state_hour";
    private static final String STATE_HOURS = "state_hours";
    private static final String STATE_CHK_RACKET = "state_chk_racket";
    private static final String STATE_CHK_BALLS = "state_chk_balls";
    private static final String STATE_CHK_TOWEL = "state_chk_towel";
    private static final String STATE_PAY_ID = "state_pay_id";

    private static final int DEFAULT_HOURS = 2;
    private static final int MIN_HOURS = 1;
    private static final int MAX_HOURS = 5;

    @Nullable
    private OnBookingConfirmedListener listener;

    private Spinner spinnerCourtType;
    private TextView inputPlayDate;
    private TextView txtTimeRangeOut;
    private GridLayout gridTimeSlots;
    private TextView txtHoursOut;
    private SeekBar seekBarHours;
    private CheckBox chkRacket;
    private CheckBox chkBalls;
    private CheckBox chkTowel;
    private RadioGroup radioGroupPayment;
    private RadioButton radioGooglePay;
    private RadioButton radioApplePay;
    private RadioButton radioPayPal;
    private RadioButton radioVisa;
    private RadioButton radioQris;
    private TextView txtAvailability;
    private LinearLayout layoutSummaryItems;
    private TextView txtSummaryTotal;
    private Button btnBookNow;

    private final List<String> courtTypes = new ArrayList<>();
    private final List<TextView> slotChips = new ArrayList<>();
    private List<Booking> dayBookings = new ArrayList<>();

    private String selectedType = CourtInfo.TYPE_OUTDOOR;
    private String selectedDate;
    @Nullable
    private Integer selectedHour = null;
    private int hours = DEFAULT_HOURS;
    private boolean savedRacket = false;
    private boolean savedBalls = false;
    private boolean savedTowel = false;
    private int selectedPayId = R.id.radioGooglePay;

    private boolean suppressSpinnerEvent = true;
    private boolean isSubmitting = false;
    private boolean skipNextResumeFetch = false;

    public static BookingFragment newInstance(@Nullable String preselectedCourtType) {
        BookingFragment fragment = new BookingFragment();
        Bundle args = new Bundle();
        if (preselectedCourtType != null && !preselectedCourtType.isEmpty()) {
            args.putString(ARG_COURT_TYPE, preselectedCourtType);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        Log.d(TAG, "onAttach");
        if (context instanceof OnBookingConfirmedListener) {
            listener = (OnBookingConfirmedListener) context;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");

        String todayYmd = BookingLogic.ymdOffset(0);
        selectedDate = todayYmd;

        if (savedInstanceState != null) {
            String restoredType = savedInstanceState.getString(STATE_COURT_TYPE, CourtInfo.TYPE_OUTDOOR);
            if (CourtInfo.getCourt(restoredType) != null) {
                selectedType = restoredType;
            }
            String restoredDate = savedInstanceState.getString(STATE_DATE, todayYmd);
            selectedDate = BookingLogic.isValidBookingDate(restoredDate, todayYmd) ? restoredDate : todayYmd;

            int restoredHour = savedInstanceState.getInt(STATE_HOUR, -1);
            selectedHour = restoredHour >= CourtInfo.OPEN_HOUR && restoredHour < CourtInfo.CLOSE_HOUR
                    ? restoredHour
                    : null;

            int restoredHours = savedInstanceState.getInt(STATE_HOURS, DEFAULT_HOURS);
            hours = Math.max(MIN_HOURS, Math.min(MAX_HOURS, restoredHours));

            savedRacket = savedInstanceState.getBoolean(STATE_CHK_RACKET, false);
            savedBalls = savedInstanceState.getBoolean(STATE_CHK_BALLS, false);
            savedTowel = savedInstanceState.getBoolean(STATE_CHK_TOWEL, false);
            selectedPayId = savedInstanceState.getInt(STATE_PAY_ID, R.id.radioGooglePay);
        } else if (getArguments() != null) {
            String argType = getArguments().getString(ARG_COURT_TYPE);
            if (argType != null && CourtInfo.getCourt(argType) != null) {
                selectedType = argType;
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView");
        return inflater.inflate(R.layout.fragment_booking, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated");

        spinnerCourtType = view.findViewById(R.id.spinnerCourtType);
        inputPlayDate = view.findViewById(R.id.inputPlayDate);
        txtTimeRangeOut = view.findViewById(R.id.txtTimeRangeOut);
        gridTimeSlots = view.findViewById(R.id.gridTimeSlots);
        txtHoursOut = view.findViewById(R.id.txtHoursOut);
        seekBarHours = view.findViewById(R.id.seekBarHours);
        chkRacket = view.findViewById(R.id.chkRacket);
        chkBalls = view.findViewById(R.id.chkBalls);
        chkTowel = view.findViewById(R.id.chkTowel);
        radioGroupPayment = view.findViewById(R.id.radioGroupPayment);
        radioGooglePay = view.findViewById(R.id.radioGooglePay);
        radioApplePay = view.findViewById(R.id.radioApplePay);
        radioPayPal = view.findViewById(R.id.radioPayPal);
        radioVisa = view.findViewById(R.id.radioVisa);
        radioQris = view.findViewById(R.id.radioQris);
        txtAvailability = view.findViewById(R.id.txtAvailability);
        layoutSummaryItems = view.findViewById(R.id.layoutSummaryItems);
        txtSummaryTotal = view.findViewById(R.id.txtSummaryTotal);
        btnBookNow = view.findViewById(R.id.btnBookNow);

        View rowExtraRacket = view.findViewById(R.id.rowExtraRacket);
        View rowExtraBalls = view.findViewById(R.id.rowExtraBalls);
        View rowExtraTowel = view.findViewById(R.id.rowExtraTowel);

        setupCourtSpinner();
        setupDatePicker();
        setupTimeSlotGrid();
        setupDurationSeekBar();
        setupEquipmentCheckBoxes(rowExtraRacket, rowExtraBalls, rowExtraTowel);
        setupPaymentRadioGroup();
        setupBookButton();

        refreshBooking(true);
        skipNextResumeFetch = true;
        fetchBookingsForSelectedDate();
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        String todayYmd = BookingLogic.ymdOffset(0);
        if (!BookingLogic.isValidBookingDate(selectedDate, todayYmd)) {
            selectedDate = todayYmd;
            updatePlayDateDisplay();
        }
        if (skipNextResumeFetch) {
            skipNextResumeFetch = false;
            return;
        }
        fetchBookingsForSelectedDate();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        Log.d(TAG, "onSaveInstanceState");
        outState.putString(STATE_COURT_TYPE, selectedType);
        outState.putString(STATE_DATE, selectedDate);
        outState.putInt(STATE_HOUR, selectedHour != null ? selectedHour : -1);
        outState.putInt(STATE_HOURS, hours);
        outState.putBoolean(STATE_CHK_RACKET, chkRacket != null ? chkRacket.isChecked() : savedRacket);
        outState.putBoolean(STATE_CHK_BALLS, chkBalls != null ? chkBalls.isChecked() : savedBalls);
        outState.putBoolean(STATE_CHK_TOWEL, chkTowel != null ? chkTowel.isChecked() : savedTowel);
        outState.putInt(STATE_PAY_ID, selectedPayId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        Log.d(TAG, "onDestroyView");
        slotChips.clear();
    }

    @Override
    public void onDetach() {
        super.onDetach();
        Log.d(TAG, "onDetach");
        listener = null;
    }

    private void setupCourtSpinner() {
        Context ctx = requireContext();
        courtTypes.clear();
        List<String> labels = new ArrayList<>();
        int initialIndex = 0;

        List<CourtInfo> orderedCourts = CourtInfo.getOrderedCourts();
        for (int i = 0; i < orderedCourts.size(); i++) {
            CourtInfo info = orderedCourts.get(i);
            courtTypes.add(info.getType());
            labels.add(getString(
                    R.string.court_option_format,
                    info.getLabel(),
                    BookingLogic.formatRupiah(info.getPricePerHour())
            ));
            if (info.getType().equals(selectedType)) {
                initialIndex = i;
            }
        }

        final int inkColor = ContextCompat.getColor(ctx, R.color.color_ink);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                ctx,
                android.R.layout.simple_spinner_item,
                labels
        ) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                if (v instanceof TextView) {
                    TextView tv = (TextView) v;
                    tv.setTextColor(inkColor);
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                }
                return v;
            }

            @Override
            public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View v = super.getDropDownView(position, convertView, parent);
                if (v instanceof TextView) {
                    TextView tv = (TextView) v;
                    tv.setTextColor(inkColor);
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                }
                return v;
            }
        };
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spinnerCourtType.setAdapter(adapter);

        suppressSpinnerEvent = true;
        spinnerCourtType.setSelection(initialIndex, false);

        spinnerCourtType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position < 0 || position >= courtTypes.size()) {
                    return;
                }
                String pickedType = courtTypes.get(position);
                if (suppressSpinnerEvent) {
                    suppressSpinnerEvent = false;
                    if (pickedType.equals(selectedType)) {
                        return;
                    }
                }
                if (pickedType.equals(selectedType)) {
                    return;
                }
                selectedType = pickedType;
                refreshBooking(true);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Keep existing selection
            }
        });
    }

    private void setupDatePicker() {
        updatePlayDateDisplay();
        inputPlayDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePickerDialog();
            }
        });
    }

    private void updatePlayDateDisplay() {
        if (inputPlayDate == null) {
            return;
        }
        String pretty = BookingLogic.prettyDate(selectedDate);
        inputPlayDate.setText(pretty);
        inputPlayDate.setContentDescription(pretty);
    }

    private void showDatePickerDialog() {
        if (!isAdded() || getContext() == null) {
            return;
        }

        Calendar currentCal = parseYmdOrToday(selectedDate);
        final Context ctx = requireContext();
        DatePickerDialog dialog = new DatePickerDialog(
                ctx,
                R.style.Theme_BookingPadel_DatePicker,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        if (!isAdded() || getContext() == null) {
                            return;
                        }
                        Calendar picked = Calendar.getInstance();
                        picked.set(Calendar.YEAR, year);
                        picked.set(Calendar.MONTH, month);
                        picked.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                        String newDate = sdf.format(picked.getTime());
                        String todayYmd = BookingLogic.ymdOffset(0);

                        if (!BookingLogic.isValidBookingDate(newDate, todayYmd)) {
                            Toast.makeText(requireContext(), R.string.err_date_range, Toast.LENGTH_SHORT).show();
                            return;
                        }

                        if (!newDate.equals(selectedDate)) {
                            selectedDate = newDate;
                            updatePlayDateDisplay();
                            refreshBooking(true);
                            fetchBookingsForSelectedDate();
                        }
                    }
                },
                currentCal.get(Calendar.YEAR),
                currentCal.get(Calendar.MONTH),
                currentCal.get(Calendar.DAY_OF_MONTH)
        );

        Calendar minCal = Calendar.getInstance();
        minCal.set(Calendar.HOUR_OF_DAY, 0);
        minCal.set(Calendar.MINUTE, 0);
        minCal.set(Calendar.SECOND, 0);
        minCal.set(Calendar.MILLISECOND, 0);

        Calendar maxCal = (Calendar) minCal.clone();
        maxCal.add(Calendar.DAY_OF_YEAR, CourtInfo.MAX_DAYS_AHEAD);
        maxCal.set(Calendar.HOUR_OF_DAY, 23);
        maxCal.set(Calendar.MINUTE, 59);
        maxCal.set(Calendar.SECOND, 59);
        maxCal.set(Calendar.MILLISECOND, 999);

        dialog.getDatePicker().setMinDate(minCal.getTimeInMillis());
        dialog.getDatePicker().setMaxDate(maxCal.getTimeInMillis());
        dialog.setOnShowListener(d -> {
            if (!isAdded() || getContext() == null) {
                return;
            }
            Button pos = dialog.getButton(DatePickerDialog.BUTTON_POSITIVE);
            Button neg = dialog.getButton(DatePickerDialog.BUTTON_NEGATIVE);
            if (pos != null) {
                pos.setTextColor(ContextCompat.getColor(ctx, R.color.color_court));
            }
            if (neg != null) {
                neg.setTextColor(ContextCompat.getColor(ctx, R.color.color_muted));
            }
        });
        dialog.show();
    }

    private Calendar parseYmdOrToday(String ymd) {
        Calendar cal = Calendar.getInstance();
        if (ymd == null) {
            return cal;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        sdf.setLenient(false);
        try {
            Date parsed = sdf.parse(ymd);
            if (parsed != null) {
                cal.setTime(parsed);
            }
        } catch (ParseException ignored) {
            // Fall back to today
        }
        return cal;
    }

    private void setupTimeSlotGrid() {
        Context ctx = requireContext();
        gridTimeSlots.removeAllViews();
        slotChips.clear();

        int chipHeight = dpToPx(46);
        int gapHalf = dpToPx(4);
        int totalHours = CourtInfo.CLOSE_HOUR - CourtInfo.OPEN_HOUR;

        for (int i = 0; i < totalHours; i++) {
            final int hour = CourtInfo.OPEN_HOUR + i;
            int row = i / 4;
            int col = i % 4;

            TextView chip = new TextView(ctx);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(row, 1),
                    GridLayout.spec(col, 1, 1f)
            );
            params.width = 0;
            params.height = chipHeight;
            params.leftMargin = col == 0 ? 0 : gapHalf;
            params.rightMargin = col == 3 ? 0 : gapHalf;
            params.topMargin = row == 0 ? 0 : gapHalf;
            params.bottomMargin = row == 3 ? 0 : gapHalf;
            chip.setLayoutParams(params);

            chip.setGravity(Gravity.CENTER);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            chip.setTypeface(chip.getTypeface(), Typeface.BOLD);
            chip.setText(BookingLogic.formatHour(hour));
            chip.setSingleLine(true);

            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!v.isEnabled()) {
                        return;
                    }
                    selectedHour = hour;
                    refreshBooking(false);
                }
            });

            gridTimeSlots.addView(chip);
            slotChips.add(chip);
        }
    }

    private void setupDurationSeekBar() {
        seekBarHours.setMax(MAX_HOURS - MIN_HOURS);
        seekBarHours.setProgress(hours - MIN_HOURS);
        updateDurationReadout();

        seekBarHours.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                hours = progress + MIN_HOURS;
                updateDurationReadout();
                if (fromUser) {
                    refreshBooking(true);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                // No-op
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                // No-op
            }
        });
    }

    private void updateDurationReadout() {
        if (txtHoursOut == null) {
            return;
        }
        String label = hours == 1
                ? getString(R.string.duration_hour_singular, hours)
                : getString(R.string.duration_hour_plural, hours);
        txtHoursOut.setText(label);
    }

    private void setupEquipmentCheckBoxes(View rowRacket, View rowBalls, View rowTowel) {
        chkRacket.setChecked(savedRacket);
        chkBalls.setChecked(savedBalls);
        chkTowel.setChecked(savedTowel);

        CompoundButton.OnCheckedChangeListener listener = new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                savedRacket = chkRacket.isChecked();
                savedBalls = chkBalls.isChecked();
                savedTowel = chkTowel.isChecked();
                refreshBooking(false);
            }
        };

        chkRacket.setOnCheckedChangeListener(listener);
        chkBalls.setOnCheckedChangeListener(listener);
        chkTowel.setOnCheckedChangeListener(listener);

        rowRacket.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chkRacket.toggle();
            }
        });
        rowBalls.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chkBalls.toggle();
            }
        });
        rowTowel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chkTowel.toggle();
            }
        });
    }

    private void setupPaymentRadioGroup() {
        if (radioGroupPayment.findViewById(selectedPayId) != null) {
            radioGroupPayment.check(selectedPayId);
        } else {
            selectedPayId = R.id.radioGooglePay;
            radioGroupPayment.check(selectedPayId);
        }
        updatePaymentRowStyles();

        radioGroupPayment.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                selectedPayId = checkedId;
                updatePaymentRowStyles();
            }
        });
    }

    private void updatePaymentRowStyles() {
        if (!isAdded() || getContext() == null) {
            return;
        }
        Context ctx = requireContext();
        int inkColor = ContextCompat.getColor(ctx, R.color.color_ink);
        int mutedColor = ContextCompat.getColor(ctx, R.color.color_muted);

        RadioButton[] buttons = new RadioButton[]{
                radioGooglePay, radioApplePay, radioPayPal, radioVisa, radioQris
        };
        for (RadioButton rb : buttons) {
            if (rb == null) continue;
            boolean checked = rb.getId() == selectedPayId;
            rb.setTextColor(checked ? inkColor : mutedColor);
            rb.setTypeface(null, checked ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    private void setupBookButton() {
        btnBookNow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitBooking();
            }
        });
    }

    private void fetchBookingsForSelectedDate() {
        if (!isAdded() || getContext() == null) {
            return;
        }
        final String requestedDate = selectedDate;
        FirestoreHelper.fetchBookingsByDate(requestedDate, new FirestoreHelper.BookingsCallback() {
            @Override
            public void onSuccess(List<Booking> bookings) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                if (!requestedDate.equals(selectedDate)) {
                    return;
                }
                dayBookings = bookings != null ? bookings : new ArrayList<Booking>();
                refreshBooking(true);
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                Log.e(TAG, "fetchBookingsByDate failed: " + message);
                refreshBooking(true);
            }
        });
    }

    private void refreshBooking(boolean rebuildSlots) {
        if (!isAdded() || getContext() == null) {
            return;
        }

        Context ctx = requireContext();
        String todayYmd = BookingLogic.ymdOffset(0);
        int nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);

        List<String> notes = computeSlotNotes(todayYmd, nowHour);
        if (rebuildSlots) {
            selectedHour = BookingLogic.pickChosenHour(selectedHour, notes);
        }

        renderSlotChips(notes);
        renderAvailabilityAndButton(ctx);
        renderSummaryItems(ctx);
    }

    private List<String> computeSlotNotes(String todayYmd, int nowHour) {
        List<String> notes = new ArrayList<>();
        for (int h = CourtInfo.OPEN_HOUR; h < CourtInfo.CLOSE_HOUR; h++) {
            notes.add(BookingLogic.slotNote(
                    dayBookings, selectedType, selectedDate, h, hours, todayYmd, nowHour
            ));
        }
        return notes;
    }

    private void renderSlotChips(List<String> notes) {
        if (!isAdded() || getContext() == null) {
            return;
        }
        Context ctx = requireContext();
        int inkColor = ContextCompat.getColor(ctx, R.color.color_ink);
        int courtColor = ContextCompat.getColor(ctx, R.color.color_court);
        int onCourtColor = ContextCompat.getColor(ctx, R.color.color_on_court);
        int mutedColor = ContextCompat.getColor(ctx, R.color.color_muted);

        if (txtTimeRangeOut != null) {
            if (selectedHour != null) {
                txtTimeRangeOut.setText(BookingLogic.formatHour(selectedHour)
                        + " - " + BookingLogic.formatHour(selectedHour + hours));
                txtTimeRangeOut.setTextColor(courtColor);
            } else {
                txtTimeRangeOut.setText("--");
                txtTimeRangeOut.setTextColor(mutedColor);
            }
        }

        for (int i = 0; i < slotChips.size() && i < notes.size(); i++) {
            int hour = CourtInfo.OPEN_HOUR + i;
            String note = notes.get(i);
            TextView chip = slotChips.get(i);

            boolean isStartAvailable = note == null || note.isEmpty();
            boolean isStartSelected = selectedHour != null && hour == selectedHour;
            boolean isEndSelected = selectedHour != null && hour == selectedHour + hours;
            boolean isRangeMiddle = selectedHour != null
                    && hour > selectedHour
                    && hour < selectedHour + hours;

            chip.setEnabled(isStartAvailable);
            chip.setClickable(isStartAvailable);

            String noteDesc = isStartAvailable ? getString(R.string.slot_note_available) : note;
            chip.setContentDescription(BookingLogic.formatHour(hour) + ", " + noteDesc);

            if (isStartSelected || isEndSelected) {
                chip.setBackgroundResource(R.drawable.bg_slot_selected);
                chip.setTextColor(onCourtColor);
                chip.setPaintFlags(chip.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                chip.setAlpha(1.0f);
            } else if (isRangeMiddle) {
                chip.setBackgroundResource(R.drawable.bg_slot_range);
                chip.setTextColor(courtColor);
                chip.setPaintFlags(chip.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                chip.setAlpha(1.0f);
            } else if (isStartAvailable) {
                chip.setBackgroundResource(R.drawable.bg_slot_available);
                chip.setTextColor(inkColor);
                chip.setPaintFlags(chip.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                chip.setAlpha(1.0f);
            } else if ("after closing".equals(note)) {
                chip.setBackgroundResource(R.drawable.bg_slot_disabled);
                chip.setTextColor(mutedColor);
                chip.setPaintFlags(chip.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                chip.setAlpha(0.68f);
            } else {
                // "past" or "full"
                chip.setBackgroundResource(R.drawable.bg_slot_disabled);
                chip.setTextColor(mutedColor);
                chip.setPaintFlags(chip.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                chip.setAlpha(0.8f);
            }
        }
    }

    private void renderAvailabilityAndButton(Context ctx) {
        if (selectedHour == null) {
            txtAvailability.setBackgroundResource(R.drawable.bg_avail_bad);
            txtAvailability.setTextColor(ContextCompat.getColor(ctx, R.color.color_danger));
            txtAvailability.setText(R.string.avail_none);
            btnBookNow.setEnabled(false);
            return;
        }

        int freeCourt = BookingLogic.findFreeCourt(
                dayBookings, selectedType, selectedDate, selectedHour, hours
        );
        if (freeCourt <= 0) {
            txtAvailability.setBackgroundResource(R.drawable.bg_avail_bad);
            txtAvailability.setTextColor(ContextCompat.getColor(ctx, R.color.color_danger));
            txtAvailability.setText(R.string.avail_none);
            btnBookNow.setEnabled(false);
            return;
        }

        txtAvailability.setBackgroundResource(R.drawable.bg_avail_ok);
        txtAvailability.setTextColor(ContextCompat.getColor(ctx, R.color.color_ok));
        txtAvailability.setText(getString(
                R.string.avail_ok_format,
                freeCourt,
                BookingLogic.formatHour(selectedHour),
                BookingLogic.formatHour(selectedHour + hours)
        ));
        btnBookNow.setEnabled(!isSubmitting);
    }

    private void renderSummaryItems(Context ctx) {
        layoutSummaryItems.removeAllViews();

        CourtInfo courtInfo = CourtInfo.getCourt(selectedType);
        long basePrice = courtInfo != null ? courtInfo.getPricePerHour() * hours : 0L;
        String durationStr = hours == 1
                ? getString(R.string.duration_hour_singular, hours)
                : getString(R.string.duration_hour_plural, hours);
        addSummaryRow(
                ctx,
                getString(R.string.summary_court_rental_format, durationStr),
                BookingLogic.formatRupiah(basePrice)
        );

        List<String> extras = getSelectedExtras();
        for (String extraKey : extras) {
            addSummaryRow(
                    ctx,
                    CourtInfo.getExtraLabel(extraKey),
                    BookingLogic.formatRupiah(CourtInfo.getExtraPrice(extraKey))
            );
        }

        long total = BookingLogic.calculateTotal(selectedType, hours, extras);
        txtSummaryTotal.setText(BookingLogic.formatRupiah(total));
    }

    private void addSummaryRow(Context ctx, String label, String value) {
        LinearLayout row = new LinearLayout(ctx);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        row.setOrientation(LinearLayout.HORIZONTAL);
        int vPad = dpToPx(6);
        row.setPadding(0, vPad, 0, vPad);

        int mutedColor = ContextCompat.getColor(ctx, R.color.color_muted);

        TextView txtLeft = new TextView(ctx);
        LinearLayout.LayoutParams lpLeft = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        );
        txtLeft.setLayoutParams(lpLeft);
        txtLeft.setText(label);
        txtLeft.setTextColor(mutedColor);
        txtLeft.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);

        TextView txtRight = new TextView(ctx);
        txtRight.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        txtRight.setText(value);
        txtRight.setTextColor(mutedColor);
        txtRight.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);

        row.addView(txtLeft);
        row.addView(txtRight);
        layoutSummaryItems.addView(row);
    }

    private List<String> getSelectedExtras() {
        List<String> extras = new ArrayList<>();
        if (chkRacket != null && chkRacket.isChecked()) {
            extras.add("racket");
        }
        if (chkBalls != null && chkBalls.isChecked()) {
            extras.add("ball");
        }
        if (chkTowel != null && chkTowel.isChecked()) {
            extras.add("towel");
        }
        return extras;
    }

    private String getSelectedPaymentKey() {
        int checkedId = radioGroupPayment != null ? radioGroupPayment.getCheckedRadioButtonId() : selectedPayId;
        if (checkedId == R.id.radioApplePay) {
            return "apple";
        } else if (checkedId == R.id.radioPayPal) {
            return "paypal";
        } else if (checkedId == R.id.radioVisa) {
            return "visa";
        } else if (checkedId == R.id.radioQris) {
            return "qris";
        }
        return "google";
    }

    private void submitBooking() {
        if (!isAdded() || getContext() == null || isSubmitting) {
            return;
        }

        String todayYmd = BookingLogic.ymdOffset(0);
        int nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);

        if (!BookingLogic.isValidBookingDate(selectedDate, todayYmd)) {
            Toast.makeText(requireContext(), R.string.err_date_range, Toast.LENGTH_SHORT).show();
            refreshBooking(true);
            return;
        }

        if (selectedHour == null) {
            refreshBooking(true);
            return;
        }

        if (selectedDate.equals(todayYmd) && selectedHour <= nowHour) {
            Toast.makeText(requireContext(), R.string.err_slot_conflict, Toast.LENGTH_SHORT).show();
            refreshBooking(true);
            return;
        }

        int freeCourt = BookingLogic.findFreeCourt(
                dayBookings, selectedType, selectedDate, selectedHour, hours
        );
        if (freeCourt <= 0) {
            Toast.makeText(requireContext(), R.string.err_slot_conflict, Toast.LENGTH_SHORT).show();
            refreshBooking(true);
            return;
        }

        List<String> extras = getSelectedExtras();
        String payKey = getSelectedPaymentKey();
        long total = BookingLogic.calculateTotal(selectedType, hours, extras);

        FirebaseUser user = FirestoreHelper.getCurrentUser();
        String uid = user != null ? user.getUid() : "";
        String userEmail = (user != null && user.getEmail() != null) ? user.getEmail() : "";
        String userName = Preferences.getUserName(requireContext());

        Booking draft = new Booking(
                null,
                uid,
                userEmail,
                userName,
                selectedType,
                freeCourt,
                selectedDate,
                selectedHour,
                hours,
                extras,
                payKey,
                total,
                null,
                0L
        );

        isSubmitting = true;
        btnBookNow.setEnabled(false);

        FirestoreHelper.createBooking(draft, new FirestoreHelper.CreateBookingCallback() {
            @Override
            public void onSuccess(Booking savedBooking) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                isSubmitting = false;
                if (chkRacket != null) chkRacket.setChecked(false);
                if (chkBalls != null) chkBalls.setChecked(false);
                if (chkTowel != null) chkTowel.setChecked(false);
                btnBookNow.setEnabled(true);
                refreshBooking(false);
                if (listener != null) {
                    listener.onBookingConfirmed(savedBooking);
                }
            }

            @Override
            public void onSlotConflict() {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                isSubmitting = false;
                Toast.makeText(requireContext(), R.string.err_slot_conflict, Toast.LENGTH_SHORT).show();
                fetchBookingsForSelectedDate();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                isSubmitting = false;
                String errMsg = (message != null && !message.trim().isEmpty())
                        ? message
                        : getString(R.string.err_booking_failed);
                Toast.makeText(requireContext(), errMsg, Toast.LENGTH_SHORT).show();
                refreshBooking(false);
            }
        });
    }

    private int dpToPx(int dp) {
        if (getContext() == null) {
            return dp;
        }
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }
}
