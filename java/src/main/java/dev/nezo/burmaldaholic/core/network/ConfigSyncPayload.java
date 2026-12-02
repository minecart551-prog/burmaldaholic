package dev.nezo.burmaldaholic.core.network;

import net.minecraft.network.FriendlyByteBuf;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/** Server -> client: the effective config (JSON) so client UIs show the server's limits/paytables. */
public record ConfigSyncPayload(String json) implements Payload {
	public static final int MAX_LENGTH = 1 << 20;
	public static Payload.Type<ConfigSyncPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, ConfigSyncPayload> CODEC =
		ByteBufCodecs.stringUtf8(MAX_LENGTH).<FriendlyByteBuf>cast().map(ConfigSyncPayload::new, ConfigSyncPayload::json);

	@Override
	public Type<ConfigSyncPayload> type() {
		return TYPE;
	}
}
