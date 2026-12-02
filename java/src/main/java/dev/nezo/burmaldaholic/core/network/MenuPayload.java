package dev.nezo.burmaldaholic.core.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/**
 * Server -&gt; client: the Casino Menu's server pages ({@code core.menu.CasinoMenu}). {@code data} holds
 * {@code tabs} (id, label), {@code page} (current id), {@code lines} (text, color), {@code buttons}
 * (action, label, active, amount) and an optional {@code error}; components are encoded with the
 * registry ops. {@code open} asks the client to open the menu on that page.
 */
public record MenuPayload(boolean open, CompoundTag data) implements Payload {
	public static Payload.Type<MenuPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, MenuPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.BOOL, MenuPayload::open,
		ByteBufCodecs.TRUSTED_COMPOUND_TAG, MenuPayload::data,
		MenuPayload::new);

	@Override
	public Type<MenuPayload> type() {
		return TYPE;
	}
}
