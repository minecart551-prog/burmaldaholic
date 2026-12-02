package dev.nezo.burmaldaholic.core.nbt;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.NbtOps;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Reads through the {@link ValueInput} API from a 1.20.1 {@link CompoundTag}. */
public final class TagValueInput implements ValueInput {
	private final CompoundTag tag;

	public TagValueInput(CompoundTag tag) {
		this.tag = tag;
	}

	@Override
	public <T> Optional<T> read(String key, Codec<T> codec) {
		Tag t = tag.get(key);
		if (t == null) {
			return Optional.empty();
		}
		return codec.parse(NbtOps.INSTANCE, t).result();
	}

	@Override
	public int[] getIntArray(String key) {
		return tag.getIntArray(key);
	}

	@Override
	public java.util.Optional<int[]> optIntArray(String key) {
		return tag.contains(key, net.minecraft.nbt.Tag.TAG_INT_ARRAY) ? java.util.Optional.of(tag.getIntArray(key)) : java.util.Optional.empty();
	}

	@Override
	public String getStringOr(String key, String fallback) {
		return tag.contains(key) ? tag.getString(key) : fallback;
	}

	@Override
	public long getLong(String key) {
		return tag.getLong(key);
	}

	@Override
	public byte getByteOr(String key, byte fallback) {
		return tag.contains(key) ? tag.getByte(key) : fallback;
	}

	@Override
	public int getIntOr(String key, int fallback) {
		return tag.contains(key) ? tag.getInt(key) : fallback;
	}

	@Override
	public float getFloatOr(String key, float fallback) {
		return tag.contains(key) ? tag.getFloat(key) : fallback;
	}

	/** Exposes the tag being read. */
	public CompoundTag tag() {
		return tag;
	}
}
