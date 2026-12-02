package dev.nezo.burmaldaholic.core.network;

import dev.nezo.burmaldaholic.core.net.compat.Payload;
import dev.nezo.burmaldaholic.core.net.compat.PayloadRegistry;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server-side channel layer on top of 1.20.1 Fabric networking.
 *
 * <p>1.20.1 identifies a channel by {@link ResourceLocation} and writes the body to a
 * {@link FriendlyByteBuf}; 26.x identifies it by payload type and a {@code StreamCodec}. This class
 * bridges the two so payload records and their call sites stay unchanged.
 */
public final class Net {
	private Net() {}

	/** Handler context, mirroring the shape of 26.x's {@code ServerPlayNetworking.Context}. */
	public record Context(MinecraftServer server, ServerPlayer player) {}

	/** Client → server. The handler runs on the server thread, never on the netty thread. */
	public static <T extends Payload> Payload.Type<T> serverbound(ResourceLocation id, StreamCodec<?, T> codec,
			BiConsumer<T, Context> handler) {
		Payload.Type<T> type = new Payload.Type<>(id);
		PayloadRegistry.put(id, codec);
		receive(type, handler);
		return type;
	}

	/**
	 * Registers a receiver for an already-registered channel, for modules that keep their handlers in a
	 * separate class (`serverbound` is the normal path and also registers the codec).
	 */
	public static <T extends Payload> void receive(Payload.Type<T> type, BiConsumer<T, Context> handler) {
		ServerPlayNetworking.registerGlobalReceiver(type.id(), (server, player, netHandler, buf, sender) -> {
			T payload = PayloadRegistry.read(type, buf);
			server.execute(() -> handler.accept(payload, new Context(server, player)));
		});
	}

	/** Server → client. The client module registers the receiver with {@code ClientNet.receive}. */
	public static <T extends Payload> Payload.Type<T> clientbound(ResourceLocation id, StreamCodec<?, T> codec) {
		Payload.Type<T> type = new Payload.Type<>(id);
		PayloadRegistry.put(id, codec);
		return type;
	}

	/**
	 * Registers only the wire format for a channel whose type was created elsewhere (multiple payloads
	 * per module, receivers registered separately with {@link #receive}).
	 */
	public static <T extends Payload> void register(Payload.Type<T> type, StreamCodec<?, T> codec) {
		PayloadRegistry.put(type.id(), codec);
	}

	/** Raw channel write, for payloads registered elsewhere (see {@link PayloadRegistry}). */
	public static void send(ServerPlayer player, net.minecraft.resources.ResourceLocation channel, FriendlyByteBuf buf) {
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, channel, buf);
	}

	public static boolean canSend(ServerPlayer player, net.minecraft.resources.ResourceLocation channel) {
		return net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player, channel);
	}

	public static void send(ServerPlayer player, Payload payload) {
		FriendlyByteBuf buf = PacketByteBufs.create();
		PayloadRegistry.write(payload, buf);
		dev.nezo.burmaldaholic.core.network.Net.send(player, payload.type().id(), buf);
	}

	public static boolean canSend(ServerPlayer player, Payload.Type<?> type) {
		return dev.nezo.burmaldaholic.core.network.Net.canSend(player, type.id());
	}
}
