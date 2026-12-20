package com.careerflow.matching.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LocationMatcherTest {

    private final LocationMatcher matcher = new LocationMatcher();

    @Test
    void remoteJobsAlwaysScoreHighest() {
        assertThat(matcher.score("Austin, TX", "CITY", "Seattle, WA", true)).isEqualTo(100);
    }

    @Test
    void nationwidePreferenceDependsOnUsLocation() {
        assertThat(matcher.score("Austin", "NATIONWIDE", "Seattle, WA", false)).isEqualTo(95);
        assertThat(matcher.score("relocation", "CITY", "Berlin", false)).isEqualTo(70);
        assertThat(matcher.score("anywhere in usa", "CITY", "United States", false)).isEqualTo(95);
    }

    @Test
    void blankJobLocationIsNeutral() {
        assertThat(matcher.score("Austin, TX", "CITY", " ", false)).isEqualTo(50);
        assertThat(matcher.score(null, null, null, false)).isEqualTo(50);
    }

    @Test
    void cityPreferenceMatchesContainsStateAndMetro() {
        assertThat(matcher.score("Austin, TX", "CITY", "Austin, TX", false)).isEqualTo(100);
        assertThat(matcher.score("Austin, TX", "CITY", "Dallas, TX", false)).isEqualTo(75);
        assertThat(matcher.score("Berkeley", "CITY", "Palo Alto", false)).isEqualTo(85);
        assertThat(matcher.score("Austin, TX", "CITY", "Seattle, WA", false)).isEqualTo(30);
        assertThat(matcher.score("xyzzy", "CITY", "plugh", false)).isEqualTo(30);
        assertThat(matcher.score("", "CITY", "Austin", false)).isEqualTo(50);
    }

    @Test
    void metroPreferenceScoresCitiesStateAndUnknownMetro() {
        assertThat(matcher.score("austin metro", "METRO", "Round Rock, TX", false)).isEqualTo(100);
        assertThat(matcher.score("somewhere, TX", "METRO", "Dallas, TX", false)).isEqualTo(75);
        assertThat(matcher.score("austin metro", "METRO", "Seattle, WA", false)).isEqualTo(35);
        assertThat(matcher.score("austin, tx", "METRO", "Dallas, TX", false)).isEqualTo(65);
        assertThat(matcher.score("austin metro", "METRO", "Dallas, TX", false)).isEqualTo(35);
        assertThat(matcher.score("san francisco bay area", "METRO", "Oakland, CA", false)).isEqualTo(100);
    }

    @Test
    void stateExtractionAcceptsCodesAndWords() {
        assertThat(matcher.score("Remote", "NATIONWIDE", "jobs in tx", false)).isEqualTo(95);
        assertThat(matcher.score("Austin, ZZ", "CITY", "Dallas, ZZ", false)).isEqualTo(30);
        assertThat(matcher.score("Austin, Texas", "CITY", "Dallas, Texas", false)).isEqualTo(30);
        assertThat(matcher.score("office austin tx", "CITY", "office dallas tx", false)).isEqualTo(75);
    }

    @Test
    void cityPreferenceMatchesPartialNamesAndBlankJobViaPrivateGuard() throws Exception {
        assertThat(matcher.score("Greater Austin Area", "CITY", "Austin", false)).isEqualTo(100);
        assertThat(matcher.score("Austin", "CITY", "Austin, TX", false)).isEqualTo(100);
        assertThat(matcher.score("Remote", "NATIONWIDE", "usa remote", false)).isEqualTo(95);
        assertThat(matcher.score("Remote", "NATIONWIDE", "u.s. remote", false)).isEqualTo(95);

        var method = LocationMatcher.class.getDeclaredMethod("scoreCity", String.class, String.class);
        method.setAccessible(true);
        assertThat(method.invoke(matcher, "austin", " ")).isEqualTo(50);
    }
}
