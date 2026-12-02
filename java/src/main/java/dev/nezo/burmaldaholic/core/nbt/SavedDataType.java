package dev.nezo.burmaldaholic.core.nbt;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * 1.20.1 stand-in for vanilla's {@code SavedDataType} (1.21.5+), the id + factory + codec triple
 * that replaced a hand-written {@code SavedData#save}. The fourth constructor argument (the vanilla
 * data-fixer group) has no 1.20.1 equivalent and is accepted only so the ported declarations read the
 * same as their 26.x originals.
 */
public record SavedDataType<T extends SavedData>(ResourceLocation id, Supplier<T> factory, Codec<T> codec) {

	public SavedDataType(ResourceLocation id, Supplier<T> factory, Codec<T> codec, Object dataFixType) {
		this(id, factory, codec);
	}

	T load(CompoundTag tag) {
		return codec.parse(NbtOps.INSTANCE, tag).result().orElseGet(factory);
	}

	T create() {
		return factory.get();
	}

	/**
	 * 1.20.1's {@code SavedData#save(CompoundTag)}, driven by the codec. The codec runs with
	 * {@code encodeStart} and the result is merged into {@code tag}: the prefix overload leaves the passed tag
	 * untouched with these codecs, which wrote empty {@code data} compounds (the mode switch then read back as
	 * "never set").
	 */
	public void save(T value, CompoundTag tag) {
		Tag encoded = codec.encodeStart(NbtOps.INSTANCE, value).getOrThrow(false, s -> {
		});
		if (encoded instanceof CompoundTag compound) {
			tag.merge(compound);
		}
	}
}
