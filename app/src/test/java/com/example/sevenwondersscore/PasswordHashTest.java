package com.example.sevenwondersscore;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class PasswordHashTest {
    @Test
    public void verifiesExactPasswordWithIndependentSalts() throws Exception {
        PasswordHash first = PasswordHash.create("Spazi e accènti ", false);
        PasswordHash second = PasswordHash.create("Spazi e accènti ", false);
        assertFalse(Arrays.equals(first.salt, second.salt));
        assertFalse(Arrays.equals(first.hash, second.hash));
        assertTrue(first.matches("Spazi e accènti "));
        assertFalse(first.matches("Spazi e accènti"));
    }

    @Test
    public void olderAndroidVerifierStillWorksAfterUpgrade() throws Exception {
        PasswordHash old = PasswordHash.create("older device", true);
        PasswordHash restored = new PasswordHash(old.salt, old.hash, old.legacy);
        assertTrue(restored.matches("older device"));
        assertFalse(restored.matches("incorrect"));
    }
}
