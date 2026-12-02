package dev.nezo.burmaldaholic.core.nbt;

import com.mojang.serialization.Codec;
import java.util.Optional;

/**
 * 1.20.1 stand-in for vanilla's {@code net.minecraft.world.level.storage.ValueInput} (1.21.5+):
 * codec-driven reads from an NBT compound. Only the operations this mod uses are declared.
 */
public interface ValueInput {

	<T> Optional<T> read(String key, Codec<T> codec);

	int[] getIntArray(String key);

	/** 1.21.5's Optional-returning {@code getIntArray}. */
	java.util.Optional<int[]> optIntArray(String key);

	String getStringOr(String key, String fallback);

	long getLong(String key);

	byte getByteOr(String key, byte fallback);

	int getIntOr(String key, int fallback);

	float getFloatOr(String key, float fallback);
}
