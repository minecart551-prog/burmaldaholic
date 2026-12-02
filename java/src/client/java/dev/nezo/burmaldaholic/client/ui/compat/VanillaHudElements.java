package dev.nezo.burmaldaholic.client.ui.compat;

/**
 * 26.x names the vanilla HUD layers so an element can be placed before or after one of them. 1.20.1's
 * {@code HudRenderCallback} has a single insertion point after the whole HUD, so these are only ordering hints (see
 * {@link HudElementRegistry}).
 */
public final class VanillaHudElements {
	private VanillaHudElements() {}

	public static final Object MISC_OVERLAYS = new Object();
	public static final Object TITLE_AND_SUBTITLE = new Object();
	public static final Object BOSS_BAR = new Object();
	public static final Object CHAT = new Object();
}
