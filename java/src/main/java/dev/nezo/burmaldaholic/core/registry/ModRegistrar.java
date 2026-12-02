package dev.nezo.burmaldaholic.core.registry;

import dev.nezo.burmaldaholic.core.module.ModuleContext;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Thin, namespace-checked wrapper around vanilla registries. Every item/block-item registered
 * here is automatically added to the Burmaldaholic creative tab.
 */
public final class ModRegistrar {
	private final ModuleContext ctx;

	public ModRegistrar(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public <B extends Block> B block(String name, Function<BlockBehaviour.Properties, B> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ctx.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props));
	}

	/** Registers a block AND its block item (added to the creative tab). */
	public <B extends Block> B blockWithItem(String name, Function<BlockBehaviour.Properties, B> factory, BlockBehaviour.Properties props) {
		B block = block(name, factory, props);
		item(name, p -> new BlockItem(block, p), new Item.Properties());
		return block;
	}

	public <I extends Item> I item(String name, Function<Item.Properties, I> factory, Item.Properties props) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ctx.id(name));
		I item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props));
		CasinoCreativeTab.add(item);
		return item;
	}

	public Item item(String name) {
		return item(name, Item::new, new Item.Properties());
	}

	public <T extends BlockEntity> BlockEntityType<T> blockEntity(String name, java.util.function.BiFunction<BlockPos, BlockState, T> factory,
			Block... blocks) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ctx.id(name),
				BlockEntityType.Builder.of((pos, state) -> factory.apply(pos, state), blocks).build(null));
	}

	/**
	 * Menu whose client side reads its opening data (e.g. a {@code BlockPos}) off the buffer.
	 * 1.20.1 has no opening-data codec parameter: the menu factory reads the buffer itself and the
	 * server side writes it in {@code ExtendedScreenHandlerFactory#writeScreenOpeningData}.
	 */
	public <M extends AbstractContainerMenu> ExtendedScreenHandlerType<M> menu(String name, ExtendedScreenHandlerType.ExtendedFactory<M> factory) {
		return Registry.register(BuiltInRegistries.MENU, ctx.id(name), new ExtendedScreenHandlerType<>(factory));
	}

	/** Sound event {@code burmaldaholic:<name>}; declare it in src/main/sounds/&lt;module&gt;/sounds.json. */
	public SoundEvent sound(String name) {
		ResourceLocation id = ctx.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}
}
