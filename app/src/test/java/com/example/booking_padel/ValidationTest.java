package com.example.booking_padel;

import com.example.booking_padel.model.CourtInfo;
import com.example.booking_padel.util.BookingLogic;

import org.junit.Test;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for input validation, date range validation, name formatting, and CourtInfo catalog.
 */
public class ValidationTest {

    @Test
    public void testValidateName() {
        // Less than 2 trimmed characters -> error
        assertNotNull(BookingLogic.validateName(null));
        assertNotNull(BookingLogic.validateName(""));
        assertNotNull(BookingLogic.validateName("   "));
        assertNotNull(BookingLogic.validateName("A"));
        assertNotNull(BookingLogic.validateName(" B "));

        assertEquals("Enter your full name, at least 2 letters.", BookingLogic.validateName("A"));

        // 2 or more characters -> valid
        assertNull(BookingLogic.validateName("Bo"));
        assertNull(BookingLogic.validateName("Rafi"));
        assertNull(BookingLogic.validateName("  Ayu Permata  "));
    }

    @Test
    public void testValidateEmail() {
        // Invalid emails
        assertNotNull(BookingLogic.validateEmail(null));
        assertNotNull(BookingLogic.validateEmail(""));
        assertNotNull(BookingLogic.validateEmail("bad"));
        assertNotNull(BookingLogic.validateEmail("bad@"));
        assertNotNull(BookingLogic.validateEmail("@example.com"));
        assertNotNull(BookingLogic.validateEmail("bad@domain")); // missing .
        assertNotNull(BookingLogic.validateEmail("bad with spaces@domain.com"));

        assertEquals("That email looks off. Try name@email.com", BookingLogic.validateEmail("bad"));

        // Valid emails
        assertNull(BookingLogic.validateEmail("demo@padel.id"));
        assertNull(BookingLogic.validateEmail("player@example.com"));
        assertNull(BookingLogic.validateEmail("  test.user@company.co.id  "));
    }

    @Test
    public void testValidatePassword() {
        // Less than 6 characters -> error
        assertNotNull(BookingLogic.validatePassword(null));
        assertNotNull(BookingLogic.validatePassword(""));
        assertNotNull(BookingLogic.validatePassword("12345"));

        assertEquals("Password must be at least 6 characters.", BookingLogic.validatePassword("12345"));

        // 6 or more characters -> valid
        assertNull(BookingLogic.validatePassword("123456"));
        assertNull(BookingLogic.validatePassword("padel123"));
        assertNull(BookingLogic.validatePassword("strong_password_#1"));
    }

    @Test
    public void testBookingDateRange() {
        String today = "2026-12-03";

        // Today is valid
        assertTrue(BookingLogic.isValidBookingDate(today, today));
        assertNull(BookingLogic.validateBookingDate(today, today));

        // Calendar-based offset tests:
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.DECEMBER, 3, 0, 0, 0);

        String yesterday = BookingLogic.ymdOffsetFrom(cal, -1);
        String day15 = BookingLogic.ymdOffsetFrom(cal, 15);
        String day30 = BookingLogic.ymdOffsetFrom(cal, 30);
        String day31 = BookingLogic.ymdOffsetFrom(cal, 31);

        // Yesterday -> invalid
        assertFalse(BookingLogic.isValidBookingDate(yesterday, today));
        assertNotNull(BookingLogic.validateBookingDate(yesterday, today));

        // +15 days -> valid
        assertTrue(BookingLogic.isValidBookingDate(day15, today));
        assertNull(BookingLogic.validateBookingDate(day15, today));

        // +30 days -> valid (inclusive)
        assertTrue(BookingLogic.isValidBookingDate(day30, today));
        assertNull(BookingLogic.validateBookingDate(day30, today));

        // +31 days -> invalid (exceeds max 30 days)
        assertFalse(BookingLogic.isValidBookingDate(day31, today));
        assertNotNull(BookingLogic.validateBookingDate(day31, today));

        // Invalid string formats
        assertFalse(BookingLogic.isValidBookingDate("not-a-date", today));
        assertFalse(BookingLogic.isValidBookingDate(null, today));
        assertFalse(BookingLogic.isValidBookingDate(today, null));
    }

    @Test
    public void testFirstName() {
        assertEquals("Rafi", BookingLogic.firstName("Rafi Ahmad", "demo@padel.id"));
        assertEquals("Ayu", BookingLogic.firstName("  Ayu  ", "ayu@padel.id"));
        assertEquals("bima", BookingLogic.firstName("", "bima@padel.id"));
        assertEquals("tim", BookingLogic.firstName(null, "tim@padel.id"));
        assertEquals("Player", BookingLogic.firstName(null, null));
        assertEquals("Player", BookingLogic.firstName("", ""));
        assertEquals("simple", BookingLogic.firstName(null, "simple"));
    }

    @Test
    public void testCourtInfoCatalog() {
        // Constants
        assertEquals(7, CourtInfo.OPEN_HOUR);
        assertEquals(23, CourtInfo.CLOSE_HOUR);
        assertEquals(30, CourtInfo.MAX_DAYS_AHEAD);

        // Courts
        CourtInfo outdoor = CourtInfo.getCourt("outdoor");
        assertNotNull(outdoor);
        assertEquals("Outdoor Classic", outdoor.getLabel());
        assertEquals(120000L, outdoor.getPricePerHour());
        assertEquals(3, outdoor.getCourtCount());

        CourtInfo indoor = CourtInfo.getCourt("indoor");
        assertNotNull(indoor);
        assertEquals("Indoor Panoramic", indoor.getLabel());
        assertEquals(180000L, indoor.getPricePerHour());
        assertEquals(2, indoor.getCourtCount());

        CourtInfo glass = CourtInfo.getCourt("glass");
        assertNotNull(glass);
        assertEquals("Premium Glass", glass.getLabel());
        assertEquals(240000L, glass.getPricePerHour());
        assertEquals(1, glass.getCourtCount());

        assertNull(CourtInfo.getCourt("unknown"));

        // Extras
        assertEquals(30000L, CourtInfo.getExtraPrice("racket"));
        assertEquals(20000L, CourtInfo.getExtraPrice("ball"));
        assertEquals(10000L, CourtInfo.getExtraPrice("towel"));
        assertEquals(0L, CourtInfo.getExtraPrice("unknown"));

        assertEquals("Racket rental", CourtInfo.getExtraLabel("racket"));
        assertEquals("New balls", CourtInfo.getExtraLabel("ball"));
        assertEquals("Towel", CourtInfo.getExtraLabel("towel"));
        assertEquals("custom", CourtInfo.getExtraLabel("custom"));

        // Payments
        assertEquals("Google Pay", CourtInfo.getPaymentLabel("google"));
        assertEquals("Apple Pay", CourtInfo.getPaymentLabel("apple"));
        assertEquals("PayPal", CourtInfo.getPaymentLabel("paypal"));
        assertEquals("Credit Card", CourtInfo.getPaymentLabel("visa"));
        assertEquals("QRIS", CourtInfo.getPaymentLabel("qris"));
        assertEquals("crypto", CourtInfo.getPaymentLabel("crypto"));

        // Ordered lists
        List<CourtInfo> orderedCourts = CourtInfo.getOrderedCourts();
        assertEquals(3, orderedCourts.size());
        assertEquals("outdoor", orderedCourts.get(0).getType());
        assertEquals("indoor", orderedCourts.get(1).getType());
        assertEquals("glass", orderedCourts.get(2).getType());

        List<CourtInfo.ExtraOption> orderedExtras = CourtInfo.getOrderedExtras();
        assertEquals(3, orderedExtras.size());
        assertEquals("racket", orderedExtras.get(0).getKey());
        assertEquals("ball", orderedExtras.get(1).getKey());
        assertEquals("towel", orderedExtras.get(2).getKey());

        List<CourtInfo.PaymentOption> orderedPayments = CourtInfo.getOrderedPayments();
        assertEquals(5, orderedPayments.size());
        assertEquals("google", orderedPayments.get(0).getKey());
        assertEquals("apple", orderedPayments.get(1).getKey());
        assertEquals("paypal", orderedPayments.get(2).getKey());
        assertEquals("visa", orderedPayments.get(3).getKey());
        assertEquals("qris", orderedPayments.get(4).getKey());
    }
}
