package dev.nezo.burmaldaholic.vip.net;

import net.minecraft.network.FriendlyByteBuf;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/**
 * Client -> server: Casino Menu actions. {@code "sync"} (menu opened: send fresh data) or
 * {@code "reroll"} with the contract slot {@code index}. Validated server-side.
 */
public record VipActionPayload(String action, int index) implements Payload {
	public static final String SYNC = "sync";
	public static final String REROLL = "reroll";
	public static Payload.Type<VipActionPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, VipActionPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.stringUtf8(16), VipActionPayload::action,
		ByteBufCodecs.VAR_INT, VipActionPayload::index,
		VipActionPayload::new);

	@Override
	public Type<VipActionPayload> type() {
		return TYPE;
	}
}
