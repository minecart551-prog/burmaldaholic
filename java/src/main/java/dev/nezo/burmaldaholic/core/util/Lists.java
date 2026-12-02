package dev.nezo.burmaldaholic.core.util;

import java.util.List;

/** {@code List#getLast} / {@code List#removeLast} / {@code List#removeFirst} (Java 21) for Java 17. */
public final class Lists {
	private Lists() {}

	public static <T> T last(List<T> list) {
		return list.get(list.size() - 1);
	}

	public static <T> T removeFirst(List<T> list) {
		return list.remove(0);
	}

	public static <T> T removeLast(List<T> list) {
		return list.remove(list.size() - 1);
	}
}
