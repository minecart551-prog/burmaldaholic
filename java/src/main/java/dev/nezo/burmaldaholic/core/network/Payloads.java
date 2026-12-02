package dev.nezo.burmaldaholic.core.network;

import dev.nezo.burmaldaholic.core.mode.CasinoMode;
import dev.nezo.burmaldaholic.core.module.ModuleContext;
import dev.nezo.burmaldaholic.core.net.compat.Payload;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import java.util.function.BiConsumer;

/**
 * Module-scoped payload registration.
 *
 * <pre>
 * public record SpinC2S(BlockPos pos, long bet) implements Payload {
 *     public static Payload.Type&lt;SpinC2S&gt; TYPE;          // assigned in register()
 *     public static final StreamCodec&lt;FriendlyByteBuf, SpinC2S&gt; CODEC = StreamCodec.composite(...);
 *     public Type&lt;SpinC2S&gt; type() { return TYPE; }
 * }
 * // in SlotsModule.register(ctx):
 * SpinC2S.TYPE = ctx.payloads().serverbound("slots_spin", SpinC2S.CODEC, (p, c) -&gt; ...);
 * </pre>
 *
 * Most games do NOT need custom payloads: use the generic table payloads
 * ({@link TableActionPayload} / {@link TableSyncPayload}) via {@code CasinoTableBlockEntity}.
 */
public final class Payloads {
	private final ModuleContext ctx;

	public Payloads(ModuleContext ctx) {
		this.ctx = ctx;
	}

	/**
	 * Client -> server. The handler runs on the server thread and is only invoked when casino
	 * mode is enabled. ALWAYS validate everything in the payload (never trust the client).
	 */
	public <T extends Payload> Payload.Type<T> serverbound(String name, StreamCodec<?, T> codec,
			BiConsumer<T, Net.Context> handler) {
		return Net.serverbound(ctx.id(name), codec, (payload, context) -> {
			if (CasinoMode.isEnabled(context.server())) {
				handler.accept(payload, context);
			}
		});
	}

	/** Server -> client. Register the receiver in your client module with ClientNet.receive. */
	public <T extends Payload> Payload.Type<T> clientbound(String name, StreamCodec<?, T> codec) {
		return Net.clientbound(ctx.id(name), codec);
	}
}
