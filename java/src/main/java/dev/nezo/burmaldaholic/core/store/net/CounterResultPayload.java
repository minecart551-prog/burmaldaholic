package dev.nezo.burmaldaholic.core.store.net;

import dev.nezo.burmaldaholic.core.nbt.Components;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/**
 * Server → client: the outcome of a counter action (store buy, comps redeem, …) for the open counter screen's result
 * line. {@code message} is a translatable component (key + args, EC-SPEC §5 "ok, key, args").
 */
public record CounterResultPayload(boolean ok, Component message) implements Payload {
	public static Payload.Type<CounterResultPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, CounterResultPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.BOOL, CounterResultPayload::ok,
		Components.TRUSTED_STREAM_CODEC, CounterResultPayload::message,
		CounterResultPayload::new);

	@Override
	public Type<CounterResultPayload> type() {
		return TYPE;
	}
}
