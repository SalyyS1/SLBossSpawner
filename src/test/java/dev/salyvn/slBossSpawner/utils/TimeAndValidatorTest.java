package dev.salyvn.slBossSpawner.utils;

import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeAndValidatorTest {

    @Test
    void formatDurationHandlesMinutesAndHours() {
        assertEquals("0:05", TimeUtils.formatDuration(5));
        assertEquals("12:30", TimeUtils.formatDuration(750));
        assertEquals("1:05:09", TimeUtils.formatDuration(3909));
    }

    @Test
    void formatTimeZeroPadsHoursAndMinutes() {
        ZonedDateTime dt = ZonedDateTime.of(2026, 6, 18, 9, 5, 0, 0, ZoneId.of("UTC"));
        assertEquals("09:05", TimeUtils.formatTime(dt));
    }

    @Test
    void getNextScheduledTimeAlwaysReturnsFutureInstant() {
        ZoneId utc = ZoneId.of("UTC");
        ZonedDateTime next = TimeUtils.getNextScheduledTime("00:00", utc);
        assertTrue(next.isAfter(ZonedDateTime.now(utc).minusSeconds(1)));
    }

    @Test
    void commandValidatorBlocksShellMetacharactersAndAllowsSafeCommands() {
        assertTrue(CommandValidator.isValid("mmoitems give SWORD EXCALIBUR %player% 1"));
        assertTrue(CommandValidator.isValid("eco give %player% 5000"));
        assertFalse(CommandValidator.isValid(null));
        assertFalse(CommandValidator.isValid("eco give %player% 100; op attacker"));
        assertFalse(CommandValidator.isValid("give %player% diamond && stop"));
        assertFalse(CommandValidator.isValid("say `whoami`"));
        assertFalse(CommandValidator.isValid("say $(id)"));
        assertFalse(CommandValidator.isValid("say a | b"));
    }
}
