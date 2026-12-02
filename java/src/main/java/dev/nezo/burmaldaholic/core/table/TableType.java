package dev.nezo.burmaldaholic.core.table;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Everything registered for one kind of casino table. Created by {@link TableRegistrar#register};
 * keep it in a static field of your module, e.g. {@code BlackjackModule.TABLE}.
 */
public final class TableType<BE extends CasinoTableBlockEntity> {
	private final String name;
	private final String moduleId;
	private CasinoTableBlock block;
	private Item item;
	private BlockEntityType<BE> blockEntityType;
	private ExtendedScreenHandlerType<CasinoTableMenu> menuType;

	TableType(String name, String moduleId) {
		this.name = name;
		this.moduleId = moduleId;
	}

	void bind(CasinoTableBlock block, Item item, BlockEntityType<BE> beType, ExtendedScreenHandlerType<CasinoTableMenu> menuType) {
		this.block = block;
		this.item = item;
		this.blockEntityType = beType;
		this.menuType = menuType;
	}

	/** Registry path, e.g. {@code blackjack_table}. */
	public String name() {
		return name;
	}

	/** Owning module id (default game id for transactions/events). */
	public String moduleId() {
		return moduleId;
	}

	public CasinoTableBlock block() {
		return block;
	}

	public Item item() {
		return item;
	}

	public BlockEntityType<BE> blockEntityType() {
		return blockEntityType;
	}

	public ExtendedScreenHandlerType<CasinoTableMenu> menuType() {
		return menuType;
	}
}
