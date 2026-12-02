package dev.nezo.burmaldaholic.client.ui.compat;

/** 26.x's character event record; 1.20.1's hook takes {@code (char codePoint, int modifiers)}. */
public record CharacterEvent(int codepoint) {}
