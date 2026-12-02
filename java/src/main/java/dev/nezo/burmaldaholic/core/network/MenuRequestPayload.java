package dev.nezo.burmaldaholic.core.network;

import net.minecraft.network.FriendlyByteBuf;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/**
 * Client -&gt; server: show Casino Menu page {@code page} ({@code action} empty) or press one of its
 * buttons ({@code amount} = the amount field, 0 if none). Validated server-side.
 */
public record MenuRequestPayload(String page, String action, long amount) implements Payload {
	public static Payload.Type<MenuRequestPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, MenuRequestPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.stringUtf8(64), MenuRequestPayload::page,
		ByteBufCodecs.stringUtf8(64), MenuRequestPayload::action,
		ByteBufCodecs.VAR_LONG, MenuRequestPayload::amount,
		MenuRequestPayload::new);

	@Override
	public Type<MenuRequestPayload> type() {
		return TYPE;
	}
}
