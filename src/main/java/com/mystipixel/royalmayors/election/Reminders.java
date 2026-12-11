package com.mystipixel.royalmayors.election;

import java.time.Duration;
import java.util.List;
import java.util.Set;

/** Which "closes in" reminders an open election is due. */
public final class Reminders {

    private Reminders() {
    }

    /**
     * Marks every reminder whose time has come as sent, and says whether a line should go out now. One line
     * covers several reminders due at once; a reminder as long as the election itself never sends one, since
     * the opening announcement already gives the time.
     */
    public static boolean due(List<Duration> reminders, long electionId, long left, long length, Set<String> sent) {
        boolean due = false;
        for (Duration reminder : reminders) {
            long at = reminder.toMillis();
            if (left > at) {
                continue;
            }
            if (sent.add(electionId + ":" + reminder.toSeconds()) && at < length) {
                due = true;
            }
        }
        return due;
    }
}
