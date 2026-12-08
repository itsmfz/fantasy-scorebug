package com.fantasyoverlay.tv;

/** Maps a stored alert duration to a choice shown on the setup screen. */
final class AlertDuration {
    private AlertDuration() {}

    // The choices are in ascending order, so ties keep the shorter duration.
    static int nearestIndex(int[] choices, int seconds) {
        int nearest = 0;
        long nearestDistance = Math.abs((long) choices[0] - seconds);
        for (int i = 1; i < choices.length; i++) {
            long distance = Math.abs((long) choices[i] - seconds);
            if (distance < nearestDistance) {
                nearest = i;
                nearestDistance = distance;
            }
        }
        return nearest;
    }
}
