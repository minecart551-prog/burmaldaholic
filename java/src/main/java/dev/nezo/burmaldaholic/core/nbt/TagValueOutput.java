package dev.nezo.burmaldaholic.core.nbt;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.jspecify.annotations.Nullable;

/** Writes through the {@link ValueOutput} API into a 1.20.1 {@link CompoundTag}. */
public final class TagValueOutput implements ValueOutput {
	private final CompoundTag tag;

	public TagValueOutput(CompoundTag tag) {
		this.tag = tag;
	}

	@Override
	public <T> void store(String key, Codec<T> codec, T value) {
		codec.encodeStart(NbtOps.INSTANCE, value).result().ifPresent(t -> tag.put(key, t));
	}

	@Override
	public <T> void storeNullable(String key, Codec<T> codec, @Nullable T value) {
		if (value != null) {
			store(key, codec, value);
		}
	}

	@Override
	public void putInt(String key, int value) {
		tag.putInt(key, value);
	}

	@Override
	public void putLong(String key, long value) {
		tag.putLong(key, value);
	}

	@Override
	public void putByte(String key, byte value) {
		tag.putByte(key, value);
	}

	@Override
	public void putFloat(String key, float value) {
		tag.putFloat(key, value);
	}

	@Override
	public void putString(String key, String value) {
		tag.putString(key, value);
	}

	@Override
	public void putIntArray(String key, int[] value) {
		tag.putIntArray(key, value);
	}

	/** Exposes the tag being written (used by callers that embed an already-built tag). */
	public CompoundTag tag() {
		return tag;
	}

	/** True when the tag carries {@code key} as a compound (helper for tag-shaped fields). */
	public boolean hasCompound(String key) {
		Tag t = tag.get(key);
		return t instanceof CompoundTag;
	}
}
