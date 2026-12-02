package dev.nezo.burmaldaholic.client.cashier;

import dev.nezo.burmaldaholic.client.table.CasinoTableScreen;
import dev.nezo.burmaldaholic.client.ui.CasinoTheme;
import dev.nezo.burmaldaholic.client.ui.CasinoUi;
import dev.nezo.burmaldaholic.client.ui.FitScaled;
import dev.nezo.burmaldaholic.core.cashier.counter.CounterSessions;
import dev.nezo.burmaldaholic.core.cashier.counter.CounterSource;
import dev.nezo.burmaldaholic.core.table.CasinoTableMenu;
import dev.nezo.burmaldaholic.core.ui.UiLayout;
import dev.nezo.burmaldaholic.core.ui.v2.Viewport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import dev.nezo.burmaldaholic.client.ui.compat.GuiGraphicsExtractor;
import dev.nezo.burmaldaholic.client.ui.compat.CharacterEvent;
import dev.nezo.burmaldaholic.client.ui.compat.KeyEvent;
import dev.nezo.burmaldaholic.client.ui.compat.MouseButtonEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import dev.nezo.burmaldaholic.core.nbt.Tags;

/**
 * The cashier block's counter screen (EC-SPEC §3; replaces the v0.1 {@code CashierScreen}): a table-menu host of the
 * {@link CounterShell} with the tabs Exchange / Store / Comps. Fills the virtual GUI like the v2 table screens
 * ({@code leftPos = topPos = 0}); the shell centres its 480 × 270 panel.
 */
public class CounterScreen extends CasinoTableScreen implements CounterShell.Host, CounterShell.Holder {
	private final CounterShell shell = new CounterShell(this);
	private Viewport viewport = new Viewport(480, 270, 1, 1f);
	private boolean tabsSet;

	public CounterScreen(CasinoTableMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, Component.translatable("gui.burmaldaholic.cashier.title"), 480, 270);
		this.titleLabelY = -10_000;
	}

	@Override
	public CounterShell shell() {
		return shell;
	}

	@Override
	protected float applyFit(int[] memo) {
		viewport = FitScaled.applyViewport(this, memo);
		return viewport.factor();
	}

	@Override
	protected void init() {
		super.init();
		leftPos = 0;
		topPos = 0;
		if (!tabsSet) {
			tabsSet = true;
			shell.setTabs(CounterTabs.CASHIER_TABS);
		}
		shell.resize(viewport);
	}

	@Override
	protected UiLayout.Rect entranceRect() {
		return new UiLayout.Rect(0, 0, width, height);
	}

	@Override
	protected void onStateChanged(CompoundTag newState) {
		if (font != null) shell.stateChanged();
	}

	@Override
	public void showError(Component message) {
		shell.result(false, message);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		shell.tick();
	}

	// ---- host ------------------------------------------------------------------------------------------------------

	@Override
	public Font font() {
		return font;
	}

	@Override
	public void closeCounter() {
		onClose();
	}

	@Override
	public CounterSource source() {
		return CounterSource.cashier(menu.pos());
	}

	@Override
	public String dimension() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level == null ? "?" : CounterSessions.dimCode(mc.level.dimension());
	}

	@Override
	public CompoundTag state() {
		return super.state();
	}

	@Override
	public void sendTable(String action, CompoundTag args) {
		sendAction(action, args);
	}

	@Override
	public long balance() {
		return super.balance();
	}

	@Override
	public long withdrawable() {
		return Tags.longOr(state(), "withdrawable", 0);
	}

	// ---- drawing / input -------------------------------------------------------------------------------------------

	@Override
	protected boolean drawsPanel() {
		return false;
	}

	@Override
	protected CasinoTheme theme() {
		return CasinoTheme.LOBBY;
	}

	@Override
	public void renderBackground(net.minecraft.client.gui.GuiGraphics gg) {
		int mouseX = 0, mouseY = 0;
		float a = dev.nezo.burmaldaholic.client.anim.AnimClock.partialTick();
		GuiGraphicsExtractor g = GuiGraphicsExtractor.of(gg);
		super.renderBackground(gg);
		CasinoUi.backdrop(g, theme(), new UiLayout.Rect(0, 0, width, height));
	}

	@Override
	public void render(net.minecraft.client.gui.GuiGraphics gg, int mouseX, int mouseY, float a) {
		GuiGraphicsExtractor g = GuiGraphicsExtractor.of(gg);
		renderBackground(gg);
		super.render(gg, mouseX, mouseY, a);
		shell.render(g, mouseX, mouseY, a);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int xm, int ym) {
		// the shell draws everything
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		MouseButtonEvent event = new MouseButtonEvent(mouseX, mouseY, button, 0);
		if (shell.click(event.x(), event.y(), event.button(), event.modifiers())) return true;
		return super.mouseClicked(event.x(), event.y(), event.button());
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		KeyEvent event = new KeyEvent(keyCode, scanCode, modifiers);
		if (event.isEscape()) shell.trackKey(event.key(), true);
		else if (shell.key(event.key(), event.modifiers())) return true;
		return super.keyPressed(event.key(), event.scancode(), event.modifiers());
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dy) {
		if (shell.scroll(x, y, dy)) return true;
		return super.mouseScrolled(x, y, dy);
	}

	@Override
	public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
		KeyEvent event = new KeyEvent(keyCode, scanCode, modifiers);
		shell.trackKey(event.key(), false);
		return super.keyReleased(event.key(), event.scancode(), event.modifiers());
	}

	@Override
	public boolean charTyped(char codePoint, int modifiers) {
		CharacterEvent event = new CharacterEvent(codePoint);
		if (shell.charTyped(event.codepoint())) return true;
		return super.charTyped((char) event.codepoint(), 0);
	}
}
