package dev.nezo.burmaldaholic.core.nbt;

import com.mojang.serialization.Codec;
import dev.nezo.burmaldaholic.core.net.compat.NetCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import java.util.Optional;
import dev.nezo.burmaldaholic.core.nbt.Components;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

/**
 * 1.20.1 stand-in for vanilla's {@code ComponentSerialization} (1.21.5+). 1.20.1 only has component JSON, so a
 * component is stored as one NBT compound wrapping that JSON ({@code {"text": "<json>"}}), which keeps every
 * call site on the 26.x shape (encode to a CompoundTag, parse from one).
 */
public final class Components {
	private static final String TEXT = "text";

	public static final Codec<Component> CODEC = CompoundTag.CODEC.xmap(Components::from, Components::tag);

	public static final StreamCodec<FriendlyByteBuf, Component> TRUSTED_STREAM_CODEC = NetCodecs.COMPONENT.cast();

	public static final StreamCodec<FriendlyByteBuf, Component> STREAM_CODEC = TRUSTED_STREAM_CODEC;

	public static final StreamCodec<FriendlyByteBuf, Optional<Component>> OPTIONAL_STREAM_CODEC = StreamCodec.of(
			(buf, value) -> {
				if (value == null || value.isEmpty()) {
					buf.writeBoolean(false);
					return;
				}
				buf.writeBoolean(true);
				buf.writeUtf(Component.Serializer.toJson(value.get()));
			},
			buf -> buf.readBoolean() ? Optional.ofNullable(Component.Serializer.fromJson(buf.readUtf())) : Optional.empty());

	private Components() {}

	public static CompoundTag tag(Component component) {
		CompoundTag tag = new CompoundTag();
		tag.putString(TEXT, Component.Serializer.toJson(component));
		return tag;
	}

	public static Component from(CompoundTag tag) {
		Component component = Component.Serializer.fromJson(tag.getString(TEXT));
		return component == null ? Component.empty() : component;
	}
}
