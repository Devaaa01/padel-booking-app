package com.example.booking_padel.data;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.booking_padel.model.Booking;
import com.example.booking_padel.model.User;
import com.example.booking_padel.util.BookingLogic;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Data helper wrapping FirebaseAuth and FirebaseFirestore.
 * strictly uses single-field queries to avoid Firestore composite index errors.
 */
public final class FirestoreHelper {

    private static final String TAG = "FirestoreHelper";

    private FirestoreHelper() {
        // Utility class
    }

    public interface AuthCallback {
        void onSuccess(String uid, String name, String email);
        void onError(String message);
    }

    public interface BookingsCallback {
        void onSuccess(List<Booking> bookings);
        void onError(String message);
    }

    public interface CreateBookingCallback {
        void onSuccess(Booking savedBooking);
        void onSlotConflict();
        void onError(String message);
    }

    public interface SimpleCallback {
        void onSuccess();
        void onError(String message);
    }

    public static FirebaseUser getCurrentUser() {
        return FirebaseAuth.getInstance().getCurrentUser();
    }

    public static void signOut(Context context) {
        FirebaseAuth.getInstance().signOut();
        Log.d(TAG, "User signed out via FirebaseAuth");
    }

    public static void login(final String email, final String password, final AuthCallback cb) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(new OnSuccessListener<AuthResult>() {
                    @Override
                    public void onSuccess(AuthResult authResult) {
                        final FirebaseUser user = authResult.getUser();
                        if (user == null) {
                            if (cb != null) cb.onError("User record is missing after sign in.");
                            return;
                        }
                        final String uid = user.getUid();
                        final String userEmail = user.getEmail() != null ? user.getEmail() : email;

                        FirebaseFirestore db = FirebaseFirestore.getInstance();
                        db.collection("users").document(uid).get()
                                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                                    @Override
                                    public void onSuccess(DocumentSnapshot snapshot) {
                                        String name = null;
                                        if (snapshot != null && snapshot.exists()) {
                                            name = snapshot.getString("name");
                                        }
                                        if (name == null || name.trim().isEmpty()) {
                                            name = user.getDisplayName();
                                        }
                                        if (name == null || name.trim().isEmpty()) {
                                            name = BookingLogic.firstName("", userEmail);
                                        }
                                        Log.d(TAG, "Login successful for uid=" + uid + ", name=" + name);
                                        if (cb != null) cb.onSuccess(uid, name, userEmail);
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.e(TAG, "Failed reading user profile on login", e);
                                        String name = user.getDisplayName();
                                        if (name == null || name.trim().isEmpty()) {
                                            name = BookingLogic.firstName("", userEmail);
                                        }
                                        if (cb != null) cb.onSuccess(uid, name, userEmail);
                                    }
                                });
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "Login failed for email=" + email, e);
                        if (cb != null) {
                            cb.onError(e.getMessage() != null ? e.getMessage() : "Login failed.");
                        }
                    }
                });
    }

    public static void register(final String name, final String email, final String password, final AuthCallback cb) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(new OnSuccessListener<AuthResult>() {
                    @Override
                    public void onSuccess(AuthResult authResult) {
                        final FirebaseUser user = authResult.getUser();
                        if (user == null) {
                            if (cb != null) cb.onError("User record is missing after registration.");
                            return;
                        }
                        final String uid = user.getUid();
                        final String userEmail = user.getEmail() != null ? user.getEmail() : email;

                        UserProfileChangeRequest profileUpdate = new UserProfileChangeRequest.Builder()
                                .setDisplayName(name)
                                .build();

                        user.updateProfile(profileUpdate)
                                .addOnCompleteListener(new OnCompleteListener<Void>() {
                                    @Override
                                    public void onComplete(@NonNull Task<Void> task) {
                                        if (!task.isSuccessful()) {
                                            Log.w(TAG, "Failed updating user display name", task.getException());
                                        }

                                        long now = System.currentTimeMillis();
                                        User newUser = new User(uid, name, userEmail, now);
                                        FirebaseFirestore db = FirebaseFirestore.getInstance();
                                        db.collection("users").document(uid).set(newUser)
                                                .addOnSuccessListener(new OnSuccessListener<Void>() {
                                                    @Override
                                                    public void onSuccess(Void unused) {
                                                        Log.d(TAG, "User document created for uid=" + uid);
                                                        if (cb != null) cb.onSuccess(uid, name, userEmail);
                                                    }
                                                })
                                                .addOnFailureListener(new OnFailureListener() {
                                                    @Override
                                                    public void onFailure(@NonNull Exception e) {
                                                        Log.e(TAG, "Failed writing user document for uid=" + uid, e);
                                                        if (cb != null) {
                                                            cb.onError(e.getMessage() != null ? e.getMessage() : "Failed saving user.");
                                                        }
                                                    }
                                                });
                                    }
                                });
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "Registration failed for email=" + email, e);
                        if (cb != null) {
                            cb.onError(e.getMessage() != null ? e.getMessage() : "Registration failed.");
                        }
                    }
                });
    }

    public static void fetchBookingsByDate(final String date, final BookingsCallback cb) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        // SINGLE-FIELD query: whereEqualTo("date", date)
        db.collection("bookings")
                .whereEqualTo("date", date)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot snapshots) {
                        List<Booking> bookings = new ArrayList<>();
                        if (snapshots != null) {
                            for (QueryDocumentSnapshot doc : snapshots) {
                                Booking b = doc.toObject(Booking.class);
                                if (b.getId() == null || b.getId().isEmpty()) {
                                    b.setId(doc.getId());
                                }
                                bookings.add(b);
                            }
                        }
                        Log.d(TAG, "fetchBookingsByDate (" + date + ") returned " + bookings.size() + " items");
                        if (cb != null) cb.onSuccess(bookings);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "fetchBookingsByDate failed for date=" + date, e);
                        if (cb != null) {
                            cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to load bookings.");
                        }
                    }
                });
    }

    public static void fetchUserBookings(final String uid, final BookingsCallback cb) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        // SINGLE-FIELD query: whereEqualTo("uid", uid)
        db.collection("bookings")
                .whereEqualTo("uid", uid)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot snapshots) {
                        List<Booking> bookings = new ArrayList<>();
                        if (snapshots != null) {
                            for (QueryDocumentSnapshot doc : snapshots) {
                                Booking b = doc.toObject(Booking.class);
                                if (b.getId() == null || b.getId().isEmpty()) {
                                    b.setId(doc.getId());
                                }
                                bookings.add(b);
                            }
                        }
                        Log.d(TAG, "fetchUserBookings (" + uid + ") returned " + bookings.size() + " items");
                        if (cb != null) cb.onSuccess(bookings);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "fetchUserBookings failed for uid=" + uid, e);
                        if (cb != null) {
                            cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to load bookings.");
                        }
                    }
                });
    }

    public static void createBooking(final Booking draft, final CreateBookingCallback cb) {
        if (draft == null) {
            if (cb != null) cb.onError("Draft booking cannot be null.");
            return;
        }

        final FirebaseFirestore db = FirebaseFirestore.getInstance();
        // Step 1: FIRST fetch bookings for same date with SINGLE-FIELD query
        fetchBookingsByDate(draft.getDate(), new BookingsCallback() {
            @Override
            public void onSuccess(List<Booking> dayBookings) {
                int freeCourt = BookingLogic.findFreeCourt(
                        dayBookings,
                        draft.getType(),
                        draft.getDate(),
                        draft.getStart(),
                        draft.getHours()
                );

                if (freeCourt == 0) {
                    Log.d(TAG, "Slot conflict detected for draft on date=" + draft.getDate() + ", start=" + draft.getStart());
                    if (cb != null) cb.onSlotConflict();
                    return;
                }

                DocumentReference ref = db.collection("bookings").document();
                draft.setId(ref.getId());
                draft.setCourt(freeCourt);
                draft.setCode(BookingLogic.generateTicketCode());
                draft.setCreatedAt(System.currentTimeMillis());

                ref.set(draft)
                        .addOnSuccessListener(new OnSuccessListener<Void>() {
                            @Override
                            public void onSuccess(Void unused) {
                                Log.d(TAG, "Created booking id=" + draft.getId() + ", court=" + draft.getCourt());
                                if (cb != null) cb.onSuccess(draft);
                            }
                        })
                        .addOnFailureListener(new OnFailureListener() {
                            @Override
                            public void onFailure(@NonNull Exception e) {
                                Log.e(TAG, "Failed to persist booking document", e);
                                if (cb != null) {
                                    cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to create booking.");
                                }
                            }
                        });
            }

            @Override
            public void onError(String message) {
                Log.e(TAG, "Failed fetching day bookings prior to create: " + message);
                if (cb != null) {
                    cb.onError(message);
                }
            }
        });
    }

    public static void deleteBooking(final String bookingId, final SimpleCallback cb) {
        if (bookingId == null || bookingId.trim().isEmpty()) {
            if (cb != null) cb.onError("Booking ID cannot be empty.");
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("bookings").document(bookingId).delete()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {
                        Log.d(TAG, "Deleted booking with id=" + bookingId);
                        if (cb != null) cb.onSuccess();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "Failed deleting booking with id=" + bookingId, e);
                        if (cb != null) {
                            cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to delete booking.");
                        }
                    }
                });
    }
}
