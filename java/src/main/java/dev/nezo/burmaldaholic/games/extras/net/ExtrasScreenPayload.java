package dev.nezo.burmaldaholic.games.extras.net;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/**
 * Server -&gt; client: state of an item-driven extras screen ({@code coin}, {@code dice}, {@code scratch},
 * {@code duel_invite}). {@code open} = open the screen if it is not showing (otherwise only update it);
 * {@code error} (optional, may be empty tag) carries nothing — errors travel as translated components in
 * {@code state.error} via {@link ExtrasErrorPayload}.
 */
public record ExtrasScreenPayload(String screen, boolean open, CompoundTag state) implements Payload {
	public static Payload.Type<ExtrasScreenPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, ExtrasScreenPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.stringUtf8(32), ExtrasScreenPayload::screen,
		ByteBufCodecs.BOOL, ExtrasScreenPayload::open,
		ByteBufCodecs.COMPOUND_TAG, ExtrasScreenPayload::state,
		ExtrasScreenPayload::new);

	@Override
	public Type<ExtrasScreenPayload> type() {
		return TYPE;
	}
}
