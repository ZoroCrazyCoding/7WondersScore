package com.example.sevenwondersscore;

import org.junit.Test;

import static org.junit.Assert.*;

public class FirebaseConfigTest {
    private FirebaseConfig config(String url) {
        return new FirebaseConfig(url, "score-demo", "1:1234:android:abc123",
                "AIza" + "12345678901234567890123456789012345");
    }

    @Test
    public void acceptsBothFirebaseDomainsAndTrimsPastedUrls() {
        FirebaseConfig db = config("  https://score-demo-default-rtdb.europe-west1.firebasedatabase.app/ ");
        assertTrue(db.validUrl());
        assertTrue(db.validProject());
        assertFalse(db.url.endsWith("/"));
        assertTrue(config("https://score-demo.firebaseio.com").validUrl());
    }

    @Test
    public void rejectsPathsInsecureOrUnrelatedHostsAndMissingProjectData() {
        assertFalse(config("http://score-demo.firebaseio.com").validUrl());
        assertFalse(config("https://score-demo.firebaseio.com/data").validUrl());
        assertFalse(config("https://score-demo.firebaseio.com.other.org").validUrl());
        assertFalse(config("https://other.org@score-demo.firebaseio.com").validUrl());
        assertFalse(new FirebaseConfig("", "", "", "").validProject());
    }
}
