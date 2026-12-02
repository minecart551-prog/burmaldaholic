package dev.nezo.burmaldaholic.client.ui.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

/** 26.x gives {@code Component} a {@code withColor(int)}; 1.20.1 colours through a style. */
public final class Colors {
	private Colors() {}

	/** A copy of {@code text} in {@code rgb} (the low 24 bits of {@code rgb}). */
	public static net.minecraft.network.chat.MutableComponent rgb(Component text, int rgb) {
		return text.copy().withStyle(style -> style.withColor(TextColor.fromRgb(rgb & 0xFFFFFF)));
	}
}
