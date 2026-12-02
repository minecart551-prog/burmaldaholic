package dev.nezo.burmaldaholic.games.extras.item;

import dev.nezo.burmaldaholic.games.extras.logic.Scratch;
import dev.nezo.burmaldaholic.games.extras.server.ScratchGame;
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

/** A fully scratched card: junk (stack 64). Using it opens the scratch screen (buy another basic card). */
public class UsedScratchCardItem extends Item {
	public UsedScratchCardItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player instanceof ServerPlayer sp) {
			ScratchGame.use(sp, ItemStack.EMPTY, Scratch.Kind.BASIC);
		}
		return InteractionResultHolder.success(stack);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level, java.util.List<Component> tooltip, TooltipFlag flag) {
		java.util.function.Consumer<Component> builder = tooltip::add;
		builder.accept(Component.translatable("tooltip.burmaldaholic.scratch_card_used").withStyle(ChatFormatting.GRAY));
	}
}
