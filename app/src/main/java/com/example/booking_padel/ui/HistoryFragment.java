package com.example.booking_padel.ui;

import android.content.DialogInterface;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.booking_padel.R;
import com.example.booking_padel.data.FirestoreHelper;
import com.example.booking_padel.model.Booking;
import com.example.booking_padel.util.BookingLogic;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

/**
 * Booking history fragment matching Screen 4 of padel-ui.
 * Loads user bookings newest-first and supports cancellation via confirmation dialog.
 */
public class HistoryFragment extends Fragment {

    private static final String TAG = "HistoryFragment";

    private ListView listBookings;
    private TextView txtHistoryEmpty;
    private BookingAdapter adapter;
    private final List<Booking> bookingsList = new ArrayList<>();

    public static HistoryFragment newInstance() {
        return new HistoryFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        listBookings = view.findViewById(R.id.listBookings);
        txtHistoryEmpty = view.findViewById(R.id.txtHistoryEmpty);

        adapter = new BookingAdapter(
                requireContext(),
                bookingsList,
                true,
                new BookingAdapter.OnCancelClickListener() {
                    @Override
                    public void onCancelClick(@NonNull Booking booking) {
                        confirmCancelBooking(booking);
                    }
                }
        );
        listBookings.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadBookings();
    }

    private void loadBookings() {
        if (!isAdded() || getContext() == null) {
            return;
        }

        FirebaseUser user = FirestoreHelper.getCurrentUser();
        if (user == null) {
            renderBookings(new ArrayList<Booking>());
            return;
        }

        FirestoreHelper.fetchUserBookings(user.getUid(), new FirestoreHelper.BookingsCallback() {
            @Override
            public void onSuccess(List<Booking> bookings) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                List<Booking> sorted = bookings != null
                        ? new ArrayList<>(bookings)
                        : new ArrayList<Booking>();
                BookingLogic.sortBookingsNewestFirst(sorted);
                renderBookings(sorted);
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                Log.e(TAG, "Failed to load user bookings: " + message);
                if (bookingsList.isEmpty()) {
                    renderBookings(new ArrayList<Booking>());
                }
            }
        });
    }

    private void renderBookings(@NonNull List<Booking> items) {
        if (!isAdded() || getContext() == null || adapter == null) {
            return;
        }
        bookingsList.clear();
        bookingsList.addAll(items);
        adapter.notifyDataSetChanged();

        boolean empty = bookingsList.isEmpty();
        if (txtHistoryEmpty != null) {
            txtHistoryEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        }
        if (listBookings != null) {
            listBookings.setVisibility(empty ? View.GONE : View.VISIBLE);
        }
    }

    private void confirmCancelBooking(@NonNull final Booking booking) {
        if (!isAdded() || getContext() == null) {
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dialog_cancel_title)
                .setMessage(R.string.dialog_cancel_message)
                .setPositiveButton(R.string.dialog_cancel_confirm, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        deleteBooking(booking);
                    }
                })
                .setNegativeButton(R.string.dialog_cancel_keep, null)
                .show();
    }

    private void deleteBooking(@NonNull Booking booking) {
        String bookingId = booking.getId();
        if (bookingId == null || bookingId.trim().isEmpty()) {
            Log.w(TAG, "Cannot delete booking without id");
            return;
        }

        FirestoreHelper.deleteBooking(bookingId, new FirestoreHelper.SimpleCallback() {
            @Override
            public void onSuccess() {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                loadBookings();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                Log.e(TAG, "Failed to delete booking id=" + bookingId + ": " + message);
                if (message != null && !message.trim().isEmpty()) {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
