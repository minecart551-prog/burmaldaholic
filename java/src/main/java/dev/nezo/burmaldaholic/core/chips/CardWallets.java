package dev.nezo.burmaldaholic.core.chips;

import dev.nezo.burmaldaholic.core.data.CasinoWorldData;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Wallets of the Casino Cards (GAME_DESIGN §3.3): a card carries one opaque id in its NBT
 * ({@value #TAG}) and the chip ledger keeps the chips under that id, so dropping, storing or losing
 * the card carries the chips along. A player's balance is the sum of the wallets of the cards in the
 * inventory (see {@code LedgerEconomy}); a crafted card is bound a wallet on its first use or when the
 * player sits at a table / uses a cashier ({@link #ensureAll(ServerPlayer)}).
 */
public final class CardWallets {
	public static final String TAG = "wallet";

	private CardWallets() {}

	public static boolean isCard(ItemStack stack) {
		return !stack.isEmpty() && stack.getItem() instanceof WalletCard;
	}

	/** Wallet id of a card stack, or null while the card has none. */
	public static @Nullable UUID wallet(ItemStack stack) {
		if (!isCard(stack) || !stack.hasTag()) {
			return null;
		}
		CompoundTag tag = stack.getTag();
		if (tag == null) {
			return null;
		}
		String raw = tag.getString(TAG);
		if (raw.isEmpty()) {
			return null;
		}
		try {
			return UUID.fromString(raw);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	/**
	 * Binds a fresh wallet to a card that has none and moves the holder's legacy (pre-card) balance into
	 * it, so chips from an older world are not lost. Returns the card's wallet.
	 */
	public static UUID ensure(ServerPlayer holder, ItemStack stack) {
		UUID existing = wallet(stack);
		if (existing != null) {
			return existing;
		}
		UUID wallet = UUID.randomUUID();
		CompoundTag tag = stack.getOrCreateTag();
		tag.putString(TAG, wallet.toString());
		MinecraftServer server = holder.level().getServer();
		if (server != null) {
			CasinoWorldData data = CasinoWorldData.get(server);
			data.noteWallet(holder.getUUID(), wallet);
			data.moveLegacyBalance(holder.getUUID(), wallet);
		}
		return wallet;
	}

	/** Binds a wallet to every card the player carries (a freshly crafted card gets one here). */
	public static void ensureAll(ServerPlayer player) {
		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (isCard(stack) && wallet(stack) == null) {
				ensure(player, stack);
			}
		}
	}

	/** Wallets of the cards the player carries, the selected hotbar card first. */
	public static List<UUID> held(ServerPlayer player) {
		Inventory inv = player.getInventory();
		List<UUID> out = new ArrayList<>(2);
		int selected = inv.selected;
		collect(inv, selected, out);
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (i != selected) {
				collect(inv, i, out);
			}
		}
		return out;
	}

	private static void collect(Inventory inv, int slot, List<UUID> out) {
		if (slot < 0 || slot >= inv.getContainerSize()) {
			return;
		}
		UUID wallet = wallet(inv.getItem(slot));
		if (wallet != null && !out.contains(wallet)) {
			out.add(wallet);
		}
	}

	/** The card a player spends from and is paid into: the selected one, else the first carried. */
	public static @Nullable UUID primary(ServerPlayer player) {
		List<UUID> held = held(player);
		return held.isEmpty() ? null : held.get(0);
	}
}
