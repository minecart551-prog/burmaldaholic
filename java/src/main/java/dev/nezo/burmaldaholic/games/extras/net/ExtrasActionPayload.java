package dev.nezo.burmaldaholic.games.extras.net;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/**
 * Client -&gt; server: an action on one of the item-driven extras screens (coin flip, dice duel, scratch
 * card). {@code game} is {@code coin}, {@code dice} or {@code scratch}; {@code args} is untrusted input.
 */
public record ExtrasActionPayload(String game, String action, CompoundTag args) implements Payload {
	public static Payload.Type<ExtrasActionPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, ExtrasActionPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.stringUtf8(32), ExtrasActionPayload::game,
		ByteBufCodecs.stringUtf8(32), ExtrasActionPayload::action,
		ByteBufCodecs.COMPOUND_TAG, ExtrasActionPayload::args,
		ExtrasActionPayload::new);

	@Override
	public Type<ExtrasActionPayload> type() {
		return TYPE;
	}
}
