package com.ihu.escapehub.mission;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MissionLoaderTest {

    @Test
    void loadsWhitbyMissionFromJson() throws IOException {
        MissionLoader loader = new MissionLoader(new ObjectMapper());
        List<MissionDefinition> missions = loader.findAll();

        assertFalse(missions.isEmpty(), "Πρέπει να φορτωθεί τουλάχιστον μία αποστολή");

        MissionDefinition mission = loader.findById("whitby-manuscript").orElseThrow();
        assertEquals("Το Χαμένο Χειρόγραφο του Whitby", mission.title());
        assertFalse(mission.paths().isEmpty());
        assertEquals(4, mission.paths().size());
        assertEquals(5, mission.paths().stream().mapToInt(p -> p.puzzles().size()).sum());
        assertEquals("Το βιβλίο", mission.paths().getFirst().title());
        assertFalse(mission.paths().getFirst().puzzles().isEmpty());
        assertEquals("A1", mission.paths().getFirst().puzzles().getFirst().id());
    }

    @Test
    void loadsTheSecondMissionFromItsOwnJson() throws IOException {
        MissionLoader loader = new MissionLoader(new ObjectMapper());

        assertEquals(2, loader.findAll().size());
        MissionDefinition mission = loader.findById("villa-diodati").orElseThrow();
        assertEquals("Η Νύχτα στη Βίλα Diodati", mission.title());
        assertEquals(3, mission.paths().size());
        assertEquals(3, mission.paths().stream().mapToInt(p -> p.puzzles().size()).sum());
    }

    @Test
    void returnsEmptyForUnknownId() throws IOException {
        MissionLoader loader = new MissionLoader(new ObjectMapper());
        assertTrue(loader.findById("unknown").isEmpty());
    }
}