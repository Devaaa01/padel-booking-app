package com.example.booking_padel.util;

import com.example.booking_padel.model.Booking;
import com.example.booking_padel.model.CourtInfo;

import java.security.SecureRandom;
import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Pure domain logic for booking schedule, slots, pricing, and validation.
 * Compatible with Android API 24 (strictly uses java.util.Calendar and SimpleDateFormat).
 */
public final class BookingLogic {

    private static final String CODE_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^\\S+@\\S+\\.\\S+$");

    private BookingLogic() {
        // Utility class
    }

    public static String ymdOffset(int daysOffset) {
        Calendar cal = Calendar.getInstance();
        return ymdOffsetFrom(cal, daysOffset);
    }

    public static String ymdOffsetFrom(Calendar base, int daysOffset) {
        Calendar cal = (Calendar) base.clone();
        cal.add(Calendar.DAY_OF_YEAR, daysOffset);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return sdf.format(cal.getTime());
    }

    public static String prettyDate(String ymd) {
        if (ymd == null || ymd.trim().isEmpty()) {
            return "";
        }
        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat formatter = new SimpleDateFormat("EEE, MMM d", Locale.US);
        try {
            Date date = parser.parse(ymd);
            return date != null ? formatter.format(date) : ymd;
        } catch (ParseException e) {
            return ymd;
        }
    }

    public static int findFreeCourt(List<Booking> sameDayBookings, String type, String date, int start, int hours) {
        CourtInfo courtInfo = CourtInfo.getCourt(type);
        if (courtInfo == null || date == null) {
            return 0;
        }

        Set<Integer> takenCourts = new HashSet<>();
        if (sameDayBookings != null) {
            for (Booking b : sameDayBookings) {
                if (b == null) continue;
                if (!type.equals(b.getType())) continue;
                if (!date.equals(b.getDate())) continue;

                // Exact interval overlap: start < b.start + b.hours && b.start < start + hours
                if (start < b.getStart() + b.getHours() && b.getStart() < start + hours) {
                    takenCourts.add(b.getCourt());
                }
            }
        }

        for (int n = 1; n <= courtInfo.getCourtCount(); n++) {
            if (!takenCourts.contains(n)) {
                return n;
            }
        }
        return 0;
    }

    public static String slotNote(List<Booking> sameDayBookings, String type, String date,
                                  int hour, int hours, String todayYmd, int nowHour) {
        if (hour + hours > CourtInfo.CLOSE_HOUR) {
            return "after closing";
        }
        if (date != null && date.equals(todayYmd) && hour <= nowHour) {
            return "past";
        }
        if (findFreeCourt(sameDayBookings, type, date, hour, hours) == 0) {
            return "full";
        }
        return "";
    }

    public static Integer pickChosenHour(Integer prevHour, List<String> notes) {
        if (notes == null || notes.isEmpty()) {
            return null;
        }

        List<Integer> openHours = new ArrayList<>();
        Integer firstOk = null;
        for (int i = 0; i < notes.size(); i++) {
            String note = notes.get(i);
            int h = CourtInfo.OPEN_HOUR + i;
            if (note == null || note.isEmpty()) {
                openHours.add(h);
                if (firstOk == null) {
                    firstOk = h;
                }
            }
        }

        if (prevHour == null) {
            return firstOk;
        }

        int prevIndex = prevHour - CourtInfo.OPEN_HOUR;
        if (prevIndex >= 0 && prevIndex < notes.size()) {
            String noteAtPrev = notes.get(prevIndex);
            if (noteAtPrev == null || noteAtPrev.isEmpty()) {
                return prevHour;
            }
        }

        if (openHours.isEmpty()) {
            return null;
        }

        int best = openHours.get(0);
        int bestDiff = Math.abs(best - prevHour);
        for (int i = 1; i < openHours.size(); i++) {
            int h = openHours.get(i);
            int diff = Math.abs(h - prevHour);
            if (diff < bestDiff) {
                bestDiff = diff;
                best = h;
            }
        }
        return best;
    }

    public static int[] countFreeSlotsToday(List<Booking> todayBookings, String type, String todayYmd, int nowHour) {
        int startHour = Math.max(CourtInfo.OPEN_HOUR, nowHour + 1);
        int free = 0;
        int total = 0;
        for (int h = startHour; h < CourtInfo.CLOSE_HOUR; h++) {
            total++;
            if (findFreeCourt(todayBookings, type, todayYmd, h, 1) > 0) {
                free++;
            }
        }
        return new int[]{free, total};
    }

    public static int freePercent(int free, int total) {
        if (total <= 0) {
            return 0;
        }
        return (int) Math.round(((double) free / total) * 100);
    }

    public static long calculateTotal(String type, int hours, List<String> extras) {
        CourtInfo court = CourtInfo.getCourt(type);
        long basePrice = court != null ? court.getPricePerHour() : 0L;
        long base = basePrice * hours;
        long extrasTotal = 0L;
        if (extras != null) {
            for (String extraKey : extras) {
                extrasTotal += CourtInfo.getExtraPrice(extraKey);
            }
        }
        return base + extrasTotal;
    }

    public static String formatRupiah(long amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        return "Rp " + nf.format(amount);
    }

    public static String formatHour(int h) {
        return String.format(Locale.US, "%02d:00", h);
    }

    public static String generateTicketCode() {
        StringBuilder sb = new StringBuilder("SP-");
        for (int i = 0; i < 4; i++) {
            int idx = SECURE_RANDOM.nextInt(CODE_ALPHABET.length());
            sb.append(CODE_ALPHABET.charAt(idx));
        }
        return sb.toString();
    }

    public static Booking findNextBooking(List<Booking> userBookings, String todayYmd, int nowHour) {
        if (userBookings == null || userBookings.isEmpty() || todayYmd == null) {
            return null;
        }

        List<Booking> eligible = new ArrayList<>();
        for (Booking b : userBookings) {
            if (b == null || b.getDate() == null) continue;
            int cmp = b.getDate().compareTo(todayYmd);
            if (cmp > 0 || (cmp == 0 && (b.getStart() + b.getHours() > nowHour))) {
                eligible.add(b);
            }
        }

        if (eligible.isEmpty()) {
            return null;
        }

        Collections.sort(eligible, new Comparator<Booking>() {
            @Override
            public int compare(Booking a, Booking b) {
                int dateCmp = a.getDate().compareTo(b.getDate());
                if (dateCmp != 0) return dateCmp;
                int startCmp = Integer.compare(a.getStart(), b.getStart());
                if (startCmp != 0) return startCmp;
                return Long.compare(a.getCreatedAt(), b.getCreatedAt());
            }
        });

        return eligible.get(0);
    }

    public static void sortBookingsNewestFirst(List<Booking> list) {
        if (list == null || list.size() <= 1) {
            return;
        }
        Collections.sort(list, new Comparator<Booking>() {
            @Override
            public int compare(Booking a, Booking b) {
                if (a == null && b == null) return 0;
                if (a == null) return 1;
                if (b == null) return -1;
                String dateA = a.getDate() != null ? a.getDate() : "";
                String dateB = b.getDate() != null ? b.getDate() : "";
                int dateCmp = dateB.compareTo(dateA);
                if (dateCmp != 0) return dateCmp;
                int startCmp = Integer.compare(b.getStart(), a.getStart());
                if (startCmp != 0) return startCmp;
                return Long.compare(b.getCreatedAt(), a.getCreatedAt());
            }
        });
    }

    public static String validateName(String name) {
        if (name == null || name.trim().length() < 2) {
            return "Enter your full name, at least 2 letters.";
        }
        return null;
    }

    public static String validateEmail(String email) {
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return "That email looks off. Try name@email.com";
        }
        return null;
    }

    public static String validatePassword(String pass) {
        if (pass == null || pass.length() < 6) {
            return "Password must be at least 6 characters.";
        }
        return null;
    }

    public static boolean isValidBookingDate(String ymd, String todayYmd) {
        if (ymd == null || todayYmd == null) {
            return false;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        sdf.setLenient(false);
        try {
            Date target = sdf.parse(ymd);
            Date today = sdf.parse(todayYmd);
            if (target == null || today == null) {
                return false;
            }
            Calendar maxCal = Calendar.getInstance();
            maxCal.setTime(today);
            maxCal.add(Calendar.DAY_OF_YEAR, CourtInfo.MAX_DAYS_AHEAD);
            Date maxDate = maxCal.getTime();

            return !target.before(today) && !target.after(maxDate);
        } catch (ParseException e) {
            return false;
        }
    }

    public static String validateBookingDate(String ymd, String todayYmd) {
        if (!isValidBookingDate(ymd, todayYmd)) {
            return "Date must be between today and 30 days ahead.";
        }
        return null;
    }

    public static String firstName(String fullName, String emailFallback) {
        if (fullName != null && !fullName.trim().isEmpty()) {
            return fullName.trim().split("\\s+")[0];
        }
        if (emailFallback != null && !emailFallback.trim().isEmpty()) {
            int atIndex = emailFallback.indexOf('@');
            return atIndex > 0 ? emailFallback.substring(0, atIndex) : emailFallback;
        }
        return "Player";
    }
}
