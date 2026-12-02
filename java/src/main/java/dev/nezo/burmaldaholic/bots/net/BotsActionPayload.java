package dev.nezo.burmaldaholic.bots.net;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/**
 * Client -&gt; server: an action on a table's bot settings ({@code open, save, private, invite, uninvite,
 * limits}). {@code pos} = the table block; {@code args} is untrusted input (validated server-side).
 */
public record BotsActionPayload(BlockPos pos, String action, CompoundTag args) implements Payload {
	public static Payload.Type<BotsActionPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, BotsActionPayload> CODEC = StreamCodec.composite(
		dev.nezo.burmaldaholic.core.net.compat.NetCodecs.BLOCK_POS, BotsActionPayload::pos,
		ByteBufCodecs.stringUtf8(32), BotsActionPayload::action,
		ByteBufCodecs.COMPOUND_TAG, BotsActionPayload::args,
		BotsActionPayload::new);

	@Override
	public Type<BotsActionPayload> type() {
		return TYPE;
	}
}
