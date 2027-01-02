package com.ihu.escapehub.team;

import com.ihu.escapehub.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeamTest {

    private final User alice = new User("alice", "hash");
    private final User bob = new User("bob", "hash");

    @Test
    @DisplayName("Μόνο όποιος έφτιαξε την ομάδα είναι δημιουργός, όχι τα άλλα μέλη")
    void onlyTheCreatorIsCreator() {
        Team team = new Team("Explorers", alice);
        team.getMembers().add(bob);

        assertTrue(team.isCreator(alice));
        assertFalse(team.isCreator(bob));
    }

    @Test
    @DisplayName("Ομάδα χωρίς δημιουργό → κανείς δεν είναι δημιουργός")
    void teamWithoutCreatorHasNoCreator() {
        Team team = new Team("Explorers", alice);
        team.setCreator(null);

        assertFalse(team.isCreator(alice));
    }
}
