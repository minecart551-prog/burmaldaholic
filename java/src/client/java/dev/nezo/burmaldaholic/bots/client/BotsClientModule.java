package dev.nezo.burmaldaholic.bots.client;

import dev.nezo.burmaldaholic.bots.net.BotsActionPayload;
import dev.nezo.burmaldaholic.bots.net.BotsScreenPayload;
import dev.nezo.burmaldaholic.client.module.CasinoClientModule;
import dev.nezo.burmaldaholic.client.module.ClientModuleContext;
import dev.nezo.burmaldaholic.client.table.CasinoTableScreen;
import dev.nezo.burmaldaholic.client.table.cards.CardTableScreen;
import dev.nezo.burmaldaholic.core.bots.BotTable;
import dev.nezo.burmaldaholic.core.text.Texts;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import dev.nezo.burmaldaholic.core.nbt.Tags;

/**
 * Client half of "bots": the Table settings screen (BOTS.md §8.2), the [⚙] button added to every bot
 * table's screen (top-right corner; opens the settings of that table), and the Casino Card invite
 * confirmation (§8.4).
 */
public final class BotsClientModule implements CasinoClientModule {
	/** The gear glyph of the [⚙] button (language-neutral symbol). */
	private static final String GEAR = "⚙";

	@Override
	public String id() {
		return "bots";
	}

	@Override
	public void registerClient(ClientModuleContext ctx) {
		// seated bots at a table with an in-world board: the board's seat plate replaces the [BOT] tag (ui-v2.md §7.4) —
		// TextDisplayRendererMixin asks BotTagVisibility; its per-entity cache goes with the world
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> BotTagVisibility.clear());
		dev.nezo.burmaldaholic.client.net.ClientNet.receive(BotsScreenPayload.TYPE, (payload, context) -> accept(context.client(), payload));
		// table UI v2: the TopBar gear of a bot table opens that table's settings (no extra button over the TopBar)
		dev.nezo.burmaldaholic.client.ui.v2.V2TableScreen.registerSettings(be -> be instanceof BotTable,
			pos -> dev.nezo.burmaldaholic.client.net.ClientNet.send(new BotsActionPayload(pos, "open", new CompoundTag())));
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof dev.nezo.burmaldaholic.client.ui.v2.V2TableScreen<?>) return;
			if (screen instanceof CasinoTableScreen table && client.level != null
				&& client.level.getBlockEntity(table.getMenu().pos()) instanceof BotTable) {
				BlockPos pos = table.getMenu().pos();
				Component hint = Component.translatable("gui.burmaldaholic.bots.settings.open");
				if (screen instanceof CardTableScreen card) {
					// the card tables draw and hit-test a scaled canvas: the gear joins its corner row (drawn, clickable)
					card.addCornerUtility(Texts.raw(GEAR), hint, () -> dev.nezo.burmaldaholic.client.net.ClientNet.send(new BotsActionPayload(pos, "open", new CompoundTag())));
					return;
				}
				Button gear = Button.builder(Texts.raw(GEAR), b -> dev.nezo.burmaldaholic.client.net.ClientNet.send(new BotsActionPayload(pos, "open", new CompoundTag())))
					.bounds(width - 24, 4, 20, 20).build();
				gear.setTooltip(Tooltip.create(hint));
				Screens.getButtons(screen).add(gear);
			}
		});
	}

	private static void accept(Minecraft client, BotsScreenPayload payload) {
		Screen current = client.screen;
		switch (payload.screen()) {
			case "settings" -> {
				if (current instanceof TableSettingsScreen s && s.pos().asLong() == Tags.longOr(payload.state(), "pos", 0)) {
					s.accept(payload.state());
				} else if (payload.open()) {
					client.setScreen(new TableSettingsScreen(payload.state()));
				} else if (client.player != null) {
					Component error = TableSettingsScreen.decodeError(payload.state());
					if (error != null) {
						client.player.displayClientMessage(error, true);
					}
				}
			}
			case "invite_confirm" -> {
				CompoundTag s = payload.state();
				BlockPos pos = BlockPos.of(Tags.longOr(s, "pos", 0));
				String id = Tags.stringOr(s, "id", "");
				Component question = Component.translatable("gui.burmaldaholic.bots.private.confirm", Texts.raw(Tags.stringOr(s, "name", "")),
					Component.translatable(Tags.stringOr(s, "title", "gui.burmaldaholic.bots.admin.title")));
				client.setScreen(new ConfirmScreen(yes -> {
					if (yes) {
						CompoundTag a = new CompoundTag();
						a.putString("id", id);
						dev.nezo.burmaldaholic.client.net.ClientNet.send(new BotsActionPayload(pos, "invite", a));
					}
					client.setScreen(current);
				}, question, Component.empty(), Component.translatable("gui.burmaldaholic.bots.private.invite_submit"), Component.translatable("gui.cancel")));
			}
			default -> {
			}
		}
	}
}
