package com.example.booking_padel;

import com.example.booking_padel.model.Booking;
import com.example.booking_padel.model.CourtInfo;
import com.example.booking_padel.util.BookingLogic;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for BookingLogic pure domain functions and slot allocation.
 */
public class BookingLogicTest {

    private Booking createBooking(String id, String type, int court, String date, int start, int hours) {
        return new Booking(id, "user1", "user@padel.id", "User One", type, court,
                date, start, hours, new ArrayList<String>(), "google", 100000L, "SP-1001", 1000L);
    }

    @Test
    public void testFindFreeCourt_adjacentSlotsDoNotOverlap() {
        // [16, 18) and [18, 20) on Court 1
        String date = "2026-12-03";
        List<Booking> bookings = Collections.singletonList(
                createBooking("b1", CourtInfo.TYPE_GLASS, 1, date, 16, 2)
        );

        // Requesting [18, 20) on same court: should be free on Court 1
        int freeCourt = BookingLogic.findFreeCourt(bookings, CourtInfo.TYPE_GLASS, date, 18, 2);
        assertEquals(1, freeCourt);

        // Requesting [14, 16) on same court: adjacent before, should be free on Court 1
        int freeCourtBefore = BookingLogic.findFreeCourt(bookings, CourtInfo.TYPE_GLASS, date, 14, 2);
        assertEquals(1, freeCourtBefore);
    }

    @Test
    public void testFindFreeCourt_overlappingAllocatesNextCourtOrZero() {
        String date = "2026-12-03";
        // Indoor has 2 courts
        List<Booking> bookings = new ArrayList<>();
        bookings.add(createBooking("b1", CourtInfo.TYPE_INDOOR, 1, date, 16, 2)); // [16, 18) Court 1

        // Requesting [17, 19): overlaps Court 1, so should return Court 2
        int nextCourt = BookingLogic.findFreeCourt(bookings, CourtInfo.TYPE_INDOOR, date, 17, 2);
        assertEquals(2, nextCourt);

        // Now also book Court 2 for [17, 19)
        bookings.add(createBooking("b2", CourtInfo.TYPE_INDOOR, 2, date, 17, 2));

        // Requesting [17, 18): both Court 1 and Court 2 overlap, returns 0 (full)
        int fullCourt = BookingLogic.findFreeCourt(bookings, CourtInfo.TYPE_INDOOR, date, 17, 1);
        assertEquals(0, fullCourt);
    }

    @Test
    public void testFindFreeCourt_glassSingleCourtFull() {
        String date = "2026-12-03";
        // Glass has 1 court
        List<Booking> bookings = Collections.singletonList(
                createBooking("b1", CourtInfo.TYPE_GLASS, 1, date, 16, 2)
        );

        // Fully contained request [16, 17) -> 0
        assertEquals(0, BookingLogic.findFreeCourt(bookings, CourtInfo.TYPE_GLASS, date, 16, 1));
        // Overlapping request [15, 17) -> 0
        assertEquals(0, BookingLogic.findFreeCourt(bookings, CourtInfo.TYPE_GLASS, date, 15, 2));
        // Enclosing request [15, 19) -> 0
        assertEquals(0, BookingLogic.findFreeCourt(bookings, CourtInfo.TYPE_GLASS, date, 15, 4));
    }

    @Test
    public void testFindFreeCourt_outdoorMultipleCourtsAllocation() {
        String date = "2026-12-03";
        // Outdoor has 3 courts
        List<Booking> bookings = new ArrayList<>();
        bookings.add(createBooking("b1", CourtInfo.TYPE_OUTDOOR, 1, date, 10, 2));
        bookings.add(createBooking("b2", CourtInfo.TYPE_OUTDOOR, 3, date, 10, 2));

        // Court 1 and 3 are taken at 10:00 -> should pick Court 2
        int court = BookingLogic.findFreeCourt(bookings, CourtInfo.TYPE_OUTDOOR, date, 10, 2);
        assertEquals(2, court);

        // When Court 2 is also taken -> 0
        bookings.add(createBooking("b3", CourtInfo.TYPE_OUTDOOR, 2, date, 10, 2));
        int full = BookingLogic.findFreeCourt(bookings, CourtInfo.TYPE_OUTDOOR, date, 10, 2);
        assertEquals(0, full);
    }

    @Test
    public void testFindFreeCourt_dateAndTypeIsolation() {
        // Bookings on other date or different court type do not block
        List<Booking> bookings = new ArrayList<>();
        bookings.add(createBooking("b1", CourtInfo.TYPE_GLASS, 1, "2026-12-03", 16, 2));
        bookings.add(createBooking("b2", CourtInfo.TYPE_INDOOR, 1, "2026-12-04", 16, 2));

        // Asking for glass on 2026-12-04 -> free
        assertEquals(1, BookingLogic.findFreeCourt(bookings, CourtInfo.TYPE_GLASS, "2026-12-04", 16, 2));
        // Asking for outdoor on 2026-12-03 -> free
        assertEquals(1, BookingLogic.findFreeCourt(bookings, CourtInfo.TYPE_OUTDOOR, "2026-12-03", 16, 2));
    }

    @Test
    public void testCalculateTotal() {
        // Spec test: calculateTotal ("glass", 2, ["racket","ball"] == 530000)
        // 240000 * 2 = 480000 + 30000 (racket) + 20000 (ball) = 530000
        long total = BookingLogic.calculateTotal(CourtInfo.TYPE_GLASS, 2, Arrays.asList("racket", "ball"));
        assertEquals(530000L, total);

        // Outdoor 1 hr, no extras = 120000
        assertEquals(120000L, BookingLogic.calculateTotal(CourtInfo.TYPE_OUTDOOR, 1, Collections.<String>emptyList()));

        // Indoor 3 hrs with towel = 180000 * 3 + 10000 = 550000
        assertEquals(550000L, BookingLogic.calculateTotal(CourtInfo.TYPE_INDOOR, 3, Collections.singletonList("towel")));

        // Null extras handled safely
        assertEquals(240000L, BookingLogic.calculateTotal(CourtInfo.TYPE_GLASS, 1, null));
    }

    @Test
    public void testSlotNote_statesAndPriorities() {
        String today = "2026-12-03";
        List<Booking> bookings = new ArrayList<>();
        // Glass court 1 booked [16, 18)
        bookings.add(createBooking("b1", CourtInfo.TYPE_GLASS, 1, today, 16, 2));

        // 1. "after closing": hour 22, duration 2 -> 22 + 2 = 24 > 23
        assertEquals("after closing", BookingLogic.slotNote(bookings, CourtInfo.TYPE_GLASS, today, 22, 2, today, 12));

        // 2. "past": today, hour 10, nowHour 12
        assertEquals("past", BookingLogic.slotNote(bookings, CourtInfo.TYPE_GLASS, today, 10, 1, today, 12));
        // hour == nowHour is also past
        assertEquals("past", BookingLogic.slotNote(bookings, CourtInfo.TYPE_GLASS, today, 12, 1, today, 12));

        // 3. "full": hour 16, duration 2, glass court is booked
        assertEquals("full", BookingLogic.slotNote(bookings, CourtInfo.TYPE_GLASS, today, 16, 2, today, 12));

        // 4. "": hour 14, duration 2, glass court is available
        assertEquals("", BookingLogic.slotNote(bookings, CourtInfo.TYPE_GLASS, today, 14, 2, today, 12));

        // Priority check: hour 22 on today with nowHour 22 and duration 2 -> "after closing" has priority over "past"
        assertEquals("after closing", BookingLogic.slotNote(bookings, CourtInfo.TYPE_GLASS, today, 22, 2, today, 22));
    }

    @Test
    public void testPickChosenHour_parityWithAppJs() {
        // notes length 16 (hours 7 to 22)
        // Let's create notes where hours 7, 8 are "past", 9 is "", 10 is "full", 11 is "", 12 is ""
        List<String> notes = new ArrayList<>();
        for (int h = 7; h < 23; h++) {
            if (h == 7 || h == 8) notes.add("past");
            else if (h == 10) notes.add("full");
            else if (h >= 14) notes.add("after closing");
            else notes.add(""); // 9, 11, 12, 13 open
        }

        // 1. Initial selection (prevHour == null) -> first available hour (9)
        assertEquals(Integer.valueOf(9), BookingLogic.pickChosenHour(null, notes));

        // 2. Valid and still open prevHour (e.g. 11) -> keeps 11
        assertEquals(Integer.valueOf(11), BookingLogic.pickChosenHour(11, notes));

        // 3. Unavailable prevHour (e.g. 10 is full) -> nearest open slot (open slots are 9, 11, 12, 13)
        // distance from 10 to 9 is 1, distance to 11 is 1 -> tie broken by earlier hour (9)
        assertEquals(Integer.valueOf(9), BookingLogic.pickChosenHour(10, notes));

        // 4. Unavailable prevHour 8 -> nearest open slot is 9 (distance 1)
        assertEquals(Integer.valueOf(9), BookingLogic.pickChosenHour(8, notes));

        // 5. Unavailable prevHour 15 -> nearest open slot is 13 (distance 2)
        assertEquals(Integer.valueOf(13), BookingLogic.pickChosenHour(15, notes));

        // 6. All notes full -> returns null
        List<String> allFull = Arrays.asList("full", "full", "full");
        assertNull(BookingLogic.pickChosenHour(7, allFull));
        assertNull(BookingLogic.pickChosenHour(null, allFull));
    }

    @Test
    public void testCountFreeSlotsToday_andLateNightGuard() {
        String today = "2026-12-03";
        List<Booking> bookings = new ArrayList<>();

        // Normal middle of day, nowHour = 14:
        // loop h from max(7, 15)=15 to 22 (15, 16, 17, 18, 19, 20, 21, 22) -> total 8 slots
        int[] result = BookingLogic.countFreeSlotsToday(bookings, CourtInfo.TYPE_GLASS, today, 14);
        assertEquals(8, result[1]); // total
        assertEquals(8, result[0]); // free
        assertEquals(100, BookingLogic.freePercent(result[0], result[1]));

        // Late-night nowHour = 22:
        // startHour = max(7, 23) = 23 -> total = 0, free = 0
        int[] lateNight = BookingLogic.countFreeSlotsToday(bookings, CourtInfo.TYPE_GLASS, today, 22);
        assertArrayEquals(new int[]{0, 0}, lateNight);
        assertEquals(0, BookingLogic.freePercent(lateNight[0], lateNight[1])); // no division by zero

        // nowHour = 23 (after close):
        int[] midnight = BookingLogic.countFreeSlotsToday(bookings, CourtInfo.TYPE_GLASS, today, 23);
        assertArrayEquals(new int[]{0, 0}, midnight);
        assertEquals(0, BookingLogic.freePercent(midnight[0], midnight[1]));
    }

    @Test
    public void testFindNextBooking_skipsEndedTodayAndReturnsEarliest() {
        String today = "2026-12-03";
        List<Booking> list = new ArrayList<>();

        // 1. Ended booking earlier today: start=10, hours=2 -> ended at 12. nowHour=14.
        Booking endedToday = createBooking("b1", CourtInfo.TYPE_OUTDOOR, 1, today, 10, 2);
        // 2. Upcoming booking today: start=16, hours=2 -> ends at 18. nowHour=14.
        Booking todayUpcoming = createBooking("b2", CourtInfo.TYPE_INDOOR, 1, today, 16, 2);
        // 3. Tomorrow booking:
        Booking tomorrow = createBooking("b3", CourtInfo.TYPE_GLASS, 1, "2026-12-04", 9, 2);

        list.add(tomorrow);
        list.add(endedToday);
        list.add(todayUpcoming);

        // When nowHour = 14: endedToday is skipped; todayUpcoming is earlier than tomorrow.
        Booking next = BookingLogic.findNextBooking(list, today, 14);
        assertNotNull(next);
        assertEquals("b2", next.getId());

        // When nowHour = 18: todayUpcoming (16+2=18 <= 18) is now ended! Tomorrow should be chosen.
        Booking nextTomorrow = BookingLogic.findNextBooking(list, today, 18);
        assertNotNull(nextTomorrow);
        assertEquals("b3", nextTomorrow.getId());

        // When user has no future bookings
        List<Booking> pastOnly = Collections.singletonList(endedToday);
        assertNull(BookingLogic.findNextBooking(pastOnly, today, 14));
    }

    @Test
    public void testSortBookingsNewestFirst() {
        Booking b1 = createBooking("b1", CourtInfo.TYPE_OUTDOOR, 1, "2026-12-01", 10, 2);
        Booking b2 = createBooking("b2", CourtInfo.TYPE_OUTDOOR, 1, "2026-12-05", 14, 2);
        Booking b3 = createBooking("b3", CourtInfo.TYPE_OUTDOOR, 1, "2026-12-05", 18, 2);

        List<Booking> list = new ArrayList<>(Arrays.asList(b1, b2, b3));
        BookingLogic.sortBookingsNewestFirst(list);

        assertEquals("b3", list.get(0).getId()); // 2026-12-05 18:00
        assertEquals("b2", list.get(1).getId()); // 2026-12-05 14:00
        assertEquals("b1", list.get(2).getId()); // 2026-12-01 10:00
    }

    @Test
    public void testFormatRupiahAndHour() {
        assertEquals("Rp 120,000", BookingLogic.formatRupiah(120000L));
        assertEquals("Rp 1,500,000", BookingLogic.formatRupiah(1500000L));
        assertEquals("Rp 0", BookingLogic.formatRupiah(0L));

        assertEquals("07:00", BookingLogic.formatHour(7));
        assertEquals("09:00", BookingLogic.formatHour(9));
        assertEquals("23:00", BookingLogic.formatHour(23));
    }

    @Test
    public void testGenerateTicketCode() {
        String code1 = BookingLogic.generateTicketCode();
        String code2 = BookingLogic.generateTicketCode();

        assertNotNull(code1);
        assertEquals(7, code1.length());
        assertTrue(code1.startsWith("SP-"));
        assertTrue(code1.matches("^SP-[0-9A-Z]{4}$"));
        assertTrue(code2.matches("^SP-[0-9A-Z]{4}$"));
    }

    @Test
    public void testPrettyDate() {
        assertEquals("Thu, Dec 3", BookingLogic.prettyDate("2026-12-03"));
        assertEquals("Fri, Jan 1", BookingLogic.prettyDate("2027-01-01"));
        assertEquals("invalid", BookingLogic.prettyDate("invalid"));
    }
}
