package com.example.booking_padel;

import com.example.booking_padel.model.Booking;
import com.example.booking_padel.model.CourtInfo;
import com.example.booking_padel.ui.HomeFragment;
import com.example.booking_padel.util.BookingLogic;

import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * JVM unit tests for HomeFragment contract and its domain logic bindings.
 */
public class HomeFragmentTest {

    @Test
    public void testNewInstance_returnsNonNull() {
        HomeFragment fragment = HomeFragment.newInstance();
        assertNotNull(fragment);
    }

    @Test
    public void testOnCourtSelectedListener_interfaceContract() throws Exception {
        Class<?> listenerClass = Class.forName("com.example.booking_padel.ui.HomeFragment$OnCourtSelectedListener");
        assertTrue(listenerClass.isInterface());

        Method callback = listenerClass.getMethod("onCourtSelected", String.class);
        assertNotNull(callback);
        assertEquals(void.class, callback.getReturnType());
    }

    @Test
    public void testNoMainActivityDependency() {
        // Statically ensure HomeFragment does not reference MainActivity
        Class<?> homeClass = HomeFragment.class;
        for (Field f : homeClass.getDeclaredFields()) {
            assertTrue("HomeFragment field " + f.getName() + " must not reference MainActivity",
                    !f.getType().getName().contains("MainActivity"));
        }
        for (Method m : homeClass.getDeclaredMethods()) {
            for (Class<?> param : m.getParameterTypes()) {
                assertTrue("HomeFragment method parameter must not reference MainActivity",
                        !param.getName().contains("MainActivity"));
            }
            assertTrue("HomeFragment method return type must not reference MainActivity",
                    !m.getReturnType().getName().contains("MainActivity"));
        }
    }

    @Test
    public void testSlotMeterCalculation_outdoorIndoorGlass() {
        String today = "2026-12-07";
        List<Booking> bookings = new ArrayList<>();

        // Outdoor: 3 courts
        int[] outdoor = BookingLogic.countFreeSlotsToday(bookings, CourtInfo.TYPE_OUTDOOR, today, 10);
        assertTrue(outdoor[1] > 0);
        assertEquals(outdoor[1], outdoor[0]); // all free
        assertEquals(100, BookingLogic.freePercent(outdoor[0], outdoor[1]));

        // Indoor: 2 courts
        int[] indoor = BookingLogic.countFreeSlotsToday(bookings, CourtInfo.TYPE_INDOOR, today, 10);
        assertTrue(indoor[1] > 0);
        assertEquals(indoor[1], indoor[0]);
        assertEquals(100, BookingLogic.freePercent(indoor[0], indoor[1]));

        // Glass: 1 court
        int[] glass = BookingLogic.countFreeSlotsToday(bookings, CourtInfo.TYPE_GLASS, today, 10);
        assertTrue(glass[1] > 0);
        assertEquals(glass[1], glass[0]);
        assertEquals(100, BookingLogic.freePercent(glass[0], glass[1]));

        // Division by zero safety
        assertEquals(0, BookingLogic.freePercent(0, 0));
        assertEquals(0, BookingLogic.freePercent(5, 0));
        assertEquals(0, BookingLogic.freePercent(0, -1));
    }

    @Test
    public void testFindNextBooking_homeContract() {
        String today = "2026-12-07";

        // Case 1: Empty bookings -> null (triggers dashed empty state in HomeFragment)
        Booking nextEmpty = BookingLogic.findNextBooking(Collections.<Booking>emptyList(), today, 14);
        assertNull(nextEmpty);

        // Case 2: Past booking today only -> null
        Booking past = new Booking("b1", "u1", "u@p.id", "User", CourtInfo.TYPE_OUTDOOR, 1,
                today, 10, 2, null, "google", 240000L, "SP-1234", 1000L);
        Booking nextPast = BookingLogic.findNextBooking(Collections.singletonList(past), today, 14);
        assertNull(nextPast);

        // Case 3: Future booking today -> returned
        Booking future = new Booking("b2", "u1", "u@p.id", "User", CourtInfo.TYPE_INDOOR, 1,
                today, 16, 2, Arrays.asList("racket"), "google", 390000L, "SP-5678", 2000L);
        Booking nextFuture = BookingLogic.findNextBooking(Arrays.asList(past, future), today, 14);
        assertNotNull(nextFuture);
        assertEquals("b2", nextFuture.getId());
    }
}
