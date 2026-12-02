package dev.nezo.burmaldaholic.vip.net;

import dev.nezo.burmaldaholic.core.nbt.Components;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/** Server -> client: a refused Casino Menu action (red line on the screen, UI.md §12). */
public record VipErrorPayload(Component message) implements Payload {
	public static Payload.Type<VipErrorPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, VipErrorPayload> CODEC =
		Components.TRUSTED_STREAM_CODEC.map(VipErrorPayload::new, VipErrorPayload::message);

	@Override
	public Type<VipErrorPayload> type() {
		return TYPE;
	}
}
