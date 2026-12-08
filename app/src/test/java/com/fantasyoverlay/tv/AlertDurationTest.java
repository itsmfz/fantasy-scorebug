package com.fantasyoverlay.tv;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class AlertDurationTest {
    private static final int[] CHOICES = {3, 5, 8, 12};

    @Test
    public void exactDurationsKeepTheirChoice() {
        for (int i = 0; i < CHOICES.length; i++) {
            assertEquals(i, AlertDuration.nearestIndex(CHOICES, CHOICES[i]));
        }
    }

    @Test
    public void offMenuDurationsPickTheNearestChoice() {
        assertEquals(1, AlertDuration.nearestIndex(CHOICES, 6));
        assertEquals(2, AlertDuration.nearestIndex(CHOICES, 7));
        assertEquals(3, AlertDuration.nearestIndex(CHOICES, 11));
    }

    @Test
    public void tiesPickTheShorterDuration() {
        assertEquals(2, AlertDuration.nearestIndex(CHOICES, 10));
    }

    @Test
    public void outOfRangeDurationsPickTheNearestEndpoint() {
        assertEquals(0, AlertDuration.nearestIndex(CHOICES, Integer.MIN_VALUE));
        assertEquals(3, AlertDuration.nearestIndex(CHOICES, Integer.MAX_VALUE));
    }
}
