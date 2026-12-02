package dev.nezo.burmaldaholic.core.network;

import dev.nezo.burmaldaholic.core.nbt.Components;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/** Server -> client: an error line for the table screen at {@code pos} (e.g. "Minimum bet here is 5"). */
public record TableErrorPayload(BlockPos pos, Component message) implements Payload {
	public static Payload.Type<TableErrorPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, TableErrorPayload> CODEC = StreamCodec.composite(
		dev.nezo.burmaldaholic.core.net.compat.NetCodecs.BLOCK_POS, TableErrorPayload::pos,
		Components.TRUSTED_STREAM_CODEC, TableErrorPayload::message,
		TableErrorPayload::new);

	@Override
	public Type<TableErrorPayload> type() {
		return TYPE;
	}
}
