package dev.nezo.burmaldaholic.client.ui.compat;

/** 26.x's mouse event record; 1.20.1 hands the same values to the widget hooks as separate arguments. */
public record MouseButtonEvent(double x, double y, int button, int modifiers) {
	public MouseButtonEvent(double x, double y, int button) {
		this(x, y, button, 0);
	}

	/** The pressed button (the third value 1.20.1 passes to its widget hooks). */
	public int buttonInfo() {
		return button;
	}
}
