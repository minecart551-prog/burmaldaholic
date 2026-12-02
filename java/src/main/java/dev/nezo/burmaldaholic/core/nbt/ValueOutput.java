package dev.nezo.burmaldaholic.core.nbt;

import com.mojang.serialization.Codec;
import org.jspecify.annotations.Nullable;

/**
 * 1.20.1 stand-in for vanilla's {@code net.minecraft.world.level.storage.ValueOutput} (1.21.5+):
 * codec-driven writes into an NBT compound. Only the operations this mod uses are declared.
 */
public interface ValueOutput {

	<T> void store(String key, Codec<T> codec, T value);

	/** Omitted from the tag entirely when {@code value} is null, as in vanilla. */
	<T> void storeNullable(String key, Codec<T> codec, @Nullable T value);

	void putInt(String key, int value);

	void putLong(String key, long value);

	void putByte(String key, byte value);

	void putFloat(String key, float value);

	void putString(String key, String value);

	void putIntArray(String key, int[] value);
}
