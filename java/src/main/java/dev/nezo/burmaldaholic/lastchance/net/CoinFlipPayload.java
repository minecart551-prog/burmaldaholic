package dev.nezo.burmaldaholic.lastchance.net;

import net.minecraft.network.FriendlyByteBuf;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/**
 * Server → client: a Last Chance coin was flipped for the receiving player; the client plays the
 * coin-flip overlay. Purely cosmetic; the server already applied the outcome.
 */
public record CoinFlipPayload(boolean heads, boolean highStakes) implements Payload {
	public static Payload.Type<CoinFlipPayload> TYPE;

	public static final StreamCodec<FriendlyByteBuf, CoinFlipPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.BOOL, CoinFlipPayload::heads,
		ByteBufCodecs.BOOL, CoinFlipPayload::highStakes,
		CoinFlipPayload::new);

	@Override
	public Type<CoinFlipPayload> type() {
		return TYPE;
	}
}
