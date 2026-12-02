package dev.nezo.burmaldaholic.games.extras.net;

import dev.nezo.burmaldaholic.core.nbt.Components;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/** Server -&gt; client: red error line on the open extras screen (UI.md §12). */
public record ExtrasErrorPayload(Component message) implements Payload {
	public static Payload.Type<ExtrasErrorPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, ExtrasErrorPayload> CODEC = StreamCodec.composite(
		Components.TRUSTED_STREAM_CODEC, ExtrasErrorPayload::message,
		ExtrasErrorPayload::new);

	@Override
	public Type<ExtrasErrorPayload> type() {
		return TYPE;
	}
}
