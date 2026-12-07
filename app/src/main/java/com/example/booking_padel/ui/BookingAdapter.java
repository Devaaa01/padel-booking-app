package com.example.booking_padel.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.booking_padel.R;
import com.example.booking_padel.model.Booking;
import com.example.booking_padel.model.CourtInfo;
import com.example.booking_padel.util.BookingLogic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * ArrayAdapter rendering booking cards matching padel-ui's bookingCard layout.
 */
public class BookingAdapter extends ArrayAdapter<Booking> {

    public interface OnCancelClickListener {
        void onCancelClick(@NonNull Booking booking);
    }

    private final boolean canCancel;
    @Nullable
    private final OnCancelClickListener onCancelClickListener;

    public BookingAdapter(@NonNull Context context,
                          @NonNull List<Booking> bookings,
                          boolean canCancel,
                          @Nullable OnCancelClickListener onCancelClickListener) {
        super(context, 0, bookings != null ? bookings : new ArrayList<Booking>());
        this.canCancel = canCancel;
        this.onCancelClickListener = onCancelClickListener;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View view = convertView;
        ViewHolder holder;
        if (view == null) {
            view = LayoutInflater.from(getContext()).inflate(R.layout.item_booking, parent, false);
            holder = new ViewHolder(view);
            view.setTag(holder);
        } else {
            Object tag = view.getTag();
            if (tag instanceof ViewHolder) {
                holder = (ViewHolder) tag;
            } else {
                holder = new ViewHolder(view);
                view.setTag(holder);
            }
        }

        Booking booking = getItem(position);
        if (booking != null) {
            bindHolder(getContext(), holder, booking, canCancel, onCancelClickListener);
        }
        return view;
    }

    public static void bindView(@NonNull View view,
                                @NonNull Context context,
                                @NonNull Booking booking,
                                boolean canCancel,
                                @Nullable OnCancelClickListener listener) {
        bindHolder(context, new ViewHolder(view), booking, canCancel, listener);
    }

    private static void bindHolder(@NonNull Context context,
                                   @NonNull ViewHolder holder,
                                   @NonNull final Booking booking,
                                   boolean canCancel,
                                   @Nullable final OnCancelClickListener listener) {
        CourtInfo courtInfo = CourtInfo.getCourt(booking.getType());
        String courtLabel;
        if (courtInfo != null && courtInfo.getLabel() != null) {
            courtLabel = courtInfo.getLabel();
        } else if (booking.getType() != null && !booking.getType().trim().isEmpty()) {
            courtLabel = booking.getType();
        } else {
            courtLabel = context.getString(R.string.court_outdoor);
        }

        holder.txtTitle.setText(context.getString(
                R.string.booking_card_title_format,
                courtLabel,
                booking.getCourt()
        ));

        holder.txtTotal.setText(BookingLogic.formatRupiah(booking.getTotal()));

        String prettyDate = BookingLogic.prettyDate(booking.getDate());
        String startFormatted = BookingLogic.formatHour(booking.getStart());
        String endFormatted = BookingLogic.formatHour(booking.getStart() + booking.getHours());
        String extrasSuffix = formatExtrasSuffix(booking.getExtras());

        holder.txtMeta.setText(context.getString(
                R.string.booking_card_meta_format,
                prettyDate,
                startFormatted,
                endFormatted,
                extrasSuffix
        ));

        String code = booking.getCode() != null ? booking.getCode() : "";
        String payLabel = CourtInfo.getPaymentLabel(booking.getPay());
        holder.txtCodePay.setText(context.getString(
                R.string.booking_card_code_pay_format,
                code,
                payLabel
        ));

        if (canCancel) {
            holder.btnCancel.setVisibility(View.VISIBLE);
            holder.btnCancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onCancelClick(booking);
                    }
                }
            });
        } else {
            holder.btnCancel.setVisibility(View.GONE);
            holder.btnCancel.setOnClickListener(null);
        }
    }

    @NonNull
    private static String formatExtrasSuffix(@Nullable List<String> extras) {
        if (extras == null || extras.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String key : extras) {
            if (key == null || key.trim().isEmpty()) {
                continue;
            }
            String label = CourtInfo.getExtraLabel(key);
            if (label == null || label.trim().isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(label.toLowerCase(Locale.US));
        }
        if (sb.length() == 0) {
            return "";
        }
        return " + " + sb;
    }

    private static final class ViewHolder {
        final TextView txtTitle;
        final TextView txtTotal;
        final TextView txtMeta;
        final TextView txtCodePay;
        final View btnCancel;

        ViewHolder(@NonNull View root) {
            txtTitle = root.findViewById(R.id.txtBookingTitle);
            txtTotal = root.findViewById(R.id.txtBookingTotal);
            txtMeta = root.findViewById(R.id.txtBookingMeta);
            txtCodePay = root.findViewById(R.id.txtBookingCodePay);
            btnCancel = root.findViewById(R.id.btnCancelBooking);
        }
    }
}
