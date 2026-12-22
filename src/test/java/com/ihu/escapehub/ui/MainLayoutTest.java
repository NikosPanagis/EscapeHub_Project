package com.ihu.escapehub.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MainLayoutTest {

    @Test
    void versionText_shortensLongCommit() {
        assertEquals("v1.0.0 · 3f2a9c1", MainLayout.versionText("1.0.0", "3f2a9c1987654"));
    }

    @Test
    void versionText_keepsShortCommit() {
        assertEquals("v1.0.0 · unknown", MainLayout.versionText("1.0.0", "unknown"));
        assertEquals("v0.4.0 · abc12", MainLayout.versionText("0.4.0", "abc12"));
    }

    @Test
    void versionText_handlesNullCommit() {
        assertEquals("v1.0.0 · unknown", MainLayout.versionText("1.0.0", null));
    }
}