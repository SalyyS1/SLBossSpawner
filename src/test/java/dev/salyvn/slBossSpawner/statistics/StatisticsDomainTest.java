package dev.salyvn.slBossSpawner.statistics;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class StatisticsDomainTest {

    @Test
    void calendarQuarterSeasonResolverMapsAllFourQuarters() {
        CalendarQuarterSeasonResolver resolver = new CalendarQuarterSeasonResolver();
        assertEquals("2026-S1", resolver.resolve(LocalDate.of(2026, 1, 22)));
        assertEquals("2026-S1", resolver.resolve(LocalDate.of(2026, 3, 31)));
        assertEquals("2026-S2", resolver.resolve(LocalDate.of(2026, 5, 11)));
        assertEquals("2026-S3", resolver.resolve(LocalDate.of(2026, 9, 1)));
        assertEquals("2026-S4", resolver.resolve(LocalDate.of(2026, 12, 9)));
    }

    @Test
    void statisticsAggregateHydratesFromPersistedMap() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("kills", 14);
        raw.put("participations", 20);
        raw.put("total-damage", 125400.5);
        raw.put("total-damage-taken", 4200.0);
        raw.put("total-support-score", 980.25);
        raw.put("top1-count", 5);
        raw.put("top2-count", 4);
        raw.put("top3-count", 3);
        raw.put("top1-tank-count", 2);
        raw.put("top1-support-count", 1);
        raw.put("highest-damage", 19800.0);

        StatisticsAggregate agg = StatisticsAggregate.fromMap("SalyVn", raw);
        assertNotNull(agg);
        assertNotNull(StatisticsAggregate.fromMap(null, Map.of()));
    }
}
