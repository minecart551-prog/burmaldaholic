package dev.nezo.burmaldaholic.core.nbt;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/**
 * The {@code getXOr(key, default)} / {@code getXOrEmpty(key)} family of {@link CompoundTag} (added in 1.21.5), as
 * static helpers for 1.20.1. Same semantics: a missing key, or one holding a different tag type, yields the
 * default instead of throwing, which is what every call site in this mod relies on.
 */
public final class Tags {
	private Tags() {}

	/** 1.21.5's Optional-returning {@code CompoundTag#getLongArray}. */
	public static java.util.Optional<long[]> optLongArray(CompoundTag tag, String key) {
		return tag.contains(key, net.minecraft.nbt.Tag.TAG_LONG_ARRAY) ? java.util.Optional.of(tag.getLongArray(key))
				: java.util.Optional.empty();
	}

	/** 1.21.5's Optional-returning {@code CompoundTag#getIntArray}. */
	public static java.util.Optional<int[]> optIntArray(CompoundTag tag, String key) {
		return tag.contains(key, net.minecraft.nbt.Tag.TAG_INT_ARRAY) ? java.util.Optional.of(tag.getIntArray(key))
				: java.util.Optional.empty();
	}

	public static long longOr(CompoundTag tag, String key, long fallback) {
		return tag.get(key) instanceof NumericTag n ? n.getAsLong() : fallback;
	}

	public static int intOr(CompoundTag tag, String key, int fallback) {
		return tag.get(key) instanceof NumericTag n ? n.getAsInt() : fallback;
	}

	public static byte byteOr(CompoundTag tag, String key, byte fallback) {
		return tag.get(key) instanceof NumericTag n ? n.getAsByte() : fallback;
	}

	public static float floatOr(CompoundTag tag, String key, float fallback) {
		return tag.get(key) instanceof NumericTag n ? n.getAsFloat() : fallback;
	}

	public static double doubleOr(CompoundTag tag, String key, double fallback) {
		return tag.get(key) instanceof NumericTag n ? n.getAsDouble() : fallback;
	}

	public static boolean booleanOr(CompoundTag tag, String key, boolean fallback) {
		return tag.get(key) instanceof NumericTag n ? n.getAsByte() != 0 : fallback;
	}

	public static String stringOr(CompoundTag tag, String key, String fallback) {
		return tag.get(key) instanceof StringTag s ? s.getAsString() : fallback;
	}

	public static CompoundTag compoundOrEmpty(CompoundTag tag, String key) {
		return tag.get(key) instanceof CompoundTag c ? c : new CompoundTag();
	}

	/** 1.21.5's Optional-returning {@code CompoundTag#getString(String)}. */
	public static java.util.Optional<String> optString(CompoundTag tag, String key) {
		return tag.get(key) instanceof StringTag s ? java.util.Optional.of(s.getAsString()) : java.util.Optional.empty();
	}

	/** A string element of a list (26.x's {@code ListTag#getString(int)} with a default). */
	public static String stringOr(ListTag list, int index, String fallback) {
		return index >= 0 && index < list.size() ? list.getString(index) : fallback;
	}

	/** An int element of a list (26.x's {@code ListTag#getInt(int)} with a default). */
	public static int intOr(ListTag list, int index, int fallback) {
		return index >= 0 && index < list.size() ? list.getInt(index) : fallback;
	}

	/** A long element of a list. */
	public static long longOr(ListTag list, int index, long fallback) {
		if (index < 0 || index >= list.size()) {
			return fallback;
		}
		Tag element = list.get(index);
		return element instanceof net.minecraft.nbt.NumericTag number ? number.getAsLong() : fallback;
	}

	/** 1.21.5's Optional-returning {@code Tag#asCompound()}. */
	public static java.util.Optional<CompoundTag> asCompound(Tag tag) {
		return tag instanceof CompoundTag c ? java.util.Optional.of(c) : java.util.Optional.empty();
	}

	/** 1.21.5's Optional-returning {@code CompoundTag#getCompound(String)}. */
	public static java.util.Optional<CompoundTag> optCompound(CompoundTag tag, String key) {
		return tag.get(key) instanceof CompoundTag c ? java.util.Optional.of(c) : java.util.Optional.empty();
	}

	/** 1.21.5's {@code ListTag#getCompoundOrEmpty(int)}. */
	public static CompoundTag compoundOrEmpty(ListTag list, int index) {
		return index >= 0 && index < list.size() && list.get(index) instanceof CompoundTag c ? c : new CompoundTag();
	}

	public static ListTag listOrEmpty(CompoundTag tag, String key) {
		return tag.get(key) instanceof ListTag l ? l : new ListTag();
	}

	/** 1.21.5's {@code putUUID}: unchanged in 1.20.1, kept here so call sites stay uniform. */
	public static void putUUID(CompoundTag tag, String key, java.util.UUID value) {
		tag.putUUID(key, value);
	}

	/** 1.21's {@code store} for a nullable string: absent key rather than a null write. */
	public static void putString(CompoundTag tag, String key, @org.jspecify.annotations.Nullable String value) {
		if (value == null) {
			tag.remove(key);
		} else {
			tag.putString(key, value);
		}
	}

	// --- ValueInput overloads: the shim already implements the 1.21.5 accessors ---

	public static long longOr(ValueInput in, String key, long fallback) {
		return in.getLong(key);
	}

	public static int intOr(ValueInput in, String key, int fallback) {
		return in.getIntOr(key, fallback);
	}

	public static byte byteOr(ValueInput in, String key, byte fallback) {
		return in.getByteOr(key, fallback);
	}

	public static float floatOr(ValueInput in, String key, float fallback) {
		return in.getFloatOr(key, fallback);
	}

	public static String stringOr(ValueInput in, String key, String fallback) {
		return in.getStringOr(key, fallback);
	}

	public static boolean booleanOr(ValueInput in, String key, boolean fallback) {
		return in.read(key, com.mojang.serialization.Codec.BOOL).orElse(fallback);
	}

	/** Helper for the common "read a list of strings" pattern. */
	public static List<String> stringList(CompoundTag tag, String key) {
		ListTag list = listOrEmpty(tag, key);
		java.util.ArrayList<String> out = new java.util.ArrayList<>(list.size());
		for (Tag t : list) {
			out.add(t.getAsString());
		}
		return out;
	}
}
