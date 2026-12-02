package dev.nezo.burmaldaholic.core.network;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/** Client -> server: "player pressed {@code action} on the table at {@code pos}". Generic for all tables. */
public record TableActionPayload(BlockPos pos, String action, CompoundTag args) implements Payload {
	public static final int MAX_ACTION_LENGTH = 64;
	public static Payload.Type<TableActionPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, TableActionPayload> CODEC = StreamCodec.composite(
		dev.nezo.burmaldaholic.core.net.compat.NetCodecs.BLOCK_POS, TableActionPayload::pos,
		ByteBufCodecs.stringUtf8(MAX_ACTION_LENGTH), TableActionPayload::action,
		ByteBufCodecs.COMPOUND_TAG, TableActionPayload::args,
		TableActionPayload::new);

	@Override
	public Type<TableActionPayload> type() {
		return TYPE;
	}
}
