package dev.nezo.burmaldaholic.multiplayer.net;

import java.util.Optional;
import dev.nezo.burmaldaholic.core.nbt.Components;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/**
 * Server → client: Casino Charter screen state (bankroll, tables, stats). {@code open} = open the screen;
 * otherwise only update it if it is showing. {@code message} = feedback line (error in red, info in green).
 */
public record CharterStatePayload(CompoundTag state, boolean open, Optional<Component> message, boolean error) implements Payload {
	public static Payload.Type<CharterStatePayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, CharterStatePayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.COMPOUND_TAG, CharterStatePayload::state,
		ByteBufCodecs.BOOL, CharterStatePayload::open,
		Components.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs::optional), CharterStatePayload::message,
		ByteBufCodecs.BOOL, CharterStatePayload::error,
		CharterStatePayload::new);

	@Override
	public Type<CharterStatePayload> type() {
		return TYPE;
	}
}
