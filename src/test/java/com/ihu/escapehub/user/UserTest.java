package com.ihu.escapehub.user;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class UserTest {

    @Test
    @DisplayName("Ίδιο username → ο ίδιος χρήστης")
    void sameUsernameMeansSameUser() {
        User first = new User("alice", "hash-1");
        User second = new User("alice", "hash-2");

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    @DisplayName("Διαφορετικό username → διαφορετικός χρήστης")
    void differentUsernameMeansDifferentUser() {
        assertNotEquals(new User("alice", "hash"), new User("bob", "hash"));
    }

    @Test
    @DisplayName("Ένας χρήστης δεν είναι ίσος με κάτι που δεν είναι χρήστης")
    void userIsNotEqualToOtherTypes() {
        assertNotEquals(new User("alice", "hash"), new Object());
        assertNotEquals(new User("alice", "hash"), null);
    }
}
