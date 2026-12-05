package dev.nezo.burmaldaholic.vip;

import dev.nezo.burmaldaholic.core.chips.CardWallets;
import dev.nezo.burmaldaholic.core.chips.WalletCard;
import dev.nezo.burmaldaholic.core.menu.CasinoMenu;
import dev.nezo.burmaldaholic.core.mode.CasinoMode;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionResultHolder;

/** Diamond Casino Card (§12 Diamond cosmetic): replaces the Casino Card of Diamond+ VIPs and opens the Casino Menu. */
public class DiamondCasinoCardItem extends Item implements WalletCard {
	public DiamondCasinoCardItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player instanceof ServerPlayer sp) {
			if (CasinoMode.isEnabled(sp)) {
				CardWallets.ensure(sp, stack);
				VipService.send(sp, false, true);
				CasinoMenu.open(sp, "");
			} else {
				sp.displayClientMessage(Component.translatable("gui.burmaldaholic.error.casino_off"), true);
			}
		}
		return InteractionResultHolder.success(stack);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level, java.util.List<Component> tooltip, TooltipFlag flag) {
		java.util.function.Consumer<Component> builder = tooltip::add;
		builder.accept(Component.translatable("tooltip.burmaldaholic.casino_card").withStyle(ChatFormatting.GRAY));
	}
}
