package com.example.booking_padel;

import com.example.booking_padel.util.TopBarHelper;

import org.junit.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * JVM unit test checking TopBarHelper contract and methods existence.
 */
public class TopBarHelperTest {

    @Test
    public void testTopBarHelperMethodsDeclared() throws Exception {
        // Verify TopBarHelper has static helper methods
        Method bindSimple = TopBarHelper.class.getMethod("bind",
                androidx.appcompat.app.AppCompatActivity.class,
                android.view.View.class,
                boolean.class);
        assertNotNull(bindSimple);
        assertTrue(Modifier.isStatic(bindSimple.getModifiers()));

        Method bindWithCallback = TopBarHelper.class.getMethod("bind",
                androidx.appcompat.app.AppCompatActivity.class,
                android.view.View.class,
                boolean.class,
                Runnable.class);
        assertNotNull(bindWithCallback);
        assertTrue(Modifier.isStatic(bindWithCallback.getModifiers()));

        Method logoutTo = TopBarHelper.class.getMethod("logoutTo",
                android.app.Activity.class,
                Class.class);
        assertNotNull(logoutTo);
        assertTrue(Modifier.isStatic(logoutTo.getModifiers()));
    }
}
