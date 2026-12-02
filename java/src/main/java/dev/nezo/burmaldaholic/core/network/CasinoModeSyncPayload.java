package dev.nezo.burmaldaholic.core.network;

import net.minecraft.network.FriendlyByteBuf;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/** Server -> client: current casino mode of the world (on join and on change). */
public record CasinoModeSyncPayload(boolean enabled) implements Payload {
	public static Payload.Type<CasinoModeSyncPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, CasinoModeSyncPayload> CODEC =
		ByteBufCodecs.BOOL.<FriendlyByteBuf>cast().map(CasinoModeSyncPayload::new, CasinoModeSyncPayload::enabled);

	@Override
	public Type<CasinoModeSyncPayload> type() {
		return TYPE;
	}
}
