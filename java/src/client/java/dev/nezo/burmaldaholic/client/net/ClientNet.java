package dev.nezo.burmaldaholic.client.net;

import dev.nezo.burmaldaholic.core.net.compat.Payload;
import dev.nezo.burmaldaholic.core.net.compat.PayloadRegistry;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Client-side channel layer on top of 1.20.1 Fabric networking (see {@code core.network.Net}).
 */
public final class ClientNet {
	private ClientNet() {}

	/** Handler context, mirroring the shape of 26.x's {@code ClientPlayNetworking.Context}. */
	public record Context(Minecraft client) {
		public net.minecraft.client.player.LocalPlayer player() {
			return client.player;
		}

		public net.minecraft.server.MinecraftServer server() {
			return null;
		}
	}

	public static void send(Payload payload) {
		FriendlyByteBuf buf = PacketByteBufs.create();
		PayloadRegistry.write(payload, buf);
		ClientPlayNetworking.send(payload.type().id(), buf);
	}

	public static boolean canSend(Payload.Type<?> type) {
		return ClientPlayNetworking.canSend(type.id());
	}

	public static <T extends Payload> void receive(Payload.Type<T> type, BiConsumer<T, Context> handler) {
		ClientPlayNetworking.registerGlobalReceiver(type.id(), (client, netHandler, buf, sender) -> {
			T payload = PayloadRegistry.read(type, buf);
			client.execute(() -> handler.accept(payload, new Context(client)));
		});
	}
}
