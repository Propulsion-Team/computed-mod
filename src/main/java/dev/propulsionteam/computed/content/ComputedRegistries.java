package dev.propulsionteam.computed.content;

import com.mojang.serialization.Codec;
import dev.propulsionteam.computed.Computed;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import dev.propulsionteam.computed.content.blocks.ComputerBlock;
import dev.propulsionteam.computed.content.blocks.ComputerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import dev.propulsionteam.computed.content.monitors.MonitorBlock;
import dev.propulsionteam.computed.content.projector.ProjectorBlock;
import dev.propulsionteam.computed.content.projector.ProjectorBlockEntity;
import dev.propulsionteam.computed.content.monitors.MonitorBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ComputedRegistries {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Computed.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Computed.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Computed.MODID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Computed.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Computed.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> PROGRAM_ID =
            DATA_COMPONENTS.registerComponentType(
                    "program_id",
                    builder -> builder.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));

    public static final DeferredBlock<ComputerBlock> COMPUTER_BLOCK = BLOCKS.register(
            "computer",
            () -> new ComputerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));
    public static final DeferredItem<BlockItem> COMPUTER_BLOCK_ITEM = ITEMS.register(
            "computer", () -> new BlockItem(COMPUTER_BLOCK.get(), new Item.Properties()));

    public static final DeferredBlock<ComputerBlock> CREATIVE_COMPUTER_BLOCK = BLOCKS.register(
            "creative_computer",
            () -> new ComputerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));
    public static final DeferredItem<BlockItem> CREATIVE_COMPUTER_BLOCK_ITEM = ITEMS.register(
            "creative_computer", () -> new BlockItem(CREATIVE_COMPUTER_BLOCK.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ComputerBlockEntity>> COMPUTER_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register(
                    "computer",
                    () -> BlockEntityType.Builder.of(
                            ComputerBlockEntity::new, COMPUTER_BLOCK.get(), CREATIVE_COMPUTER_BLOCK.get()).build(null));

    public static final DeferredBlock<MonitorBlock> MONITOR_BLOCK = BLOCKS.register(
            "monitor",
            () -> new MonitorBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));
    public static final DeferredItem<BlockItem> MONITOR_BLOCK_ITEM = ITEMS.register(
            "monitor", () -> new BlockItem(MONITOR_BLOCK.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MonitorBlockEntity>> MONITOR_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register(
                    "monitor",
                    () -> BlockEntityType.Builder.of(MonitorBlockEntity::new, MONITOR_BLOCK.get()).build(null));

    public static final DeferredBlock<ProjectorBlock> PROJECTOR_BLOCK = BLOCKS.register(
            "projector",
            () -> new ProjectorBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));
    public static final DeferredItem<BlockItem> PROJECTOR_BLOCK_ITEM = ITEMS.register(
            "projector", () -> new BlockItem(PROJECTOR_BLOCK.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProjectorBlockEntity>> PROJECTOR_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register(
                    "projector",
                    () -> BlockEntityType.Builder.of(ProjectorBlockEntity::new, PROJECTOR_BLOCK.get()).build(null));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = CREATIVE_MODE_TABS.register(
            "main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.computed"))
                    .icon(() -> COMPUTER_BLOCK_ITEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(COMPUTER_BLOCK_ITEM.get());
                        output.accept(CREATIVE_COMPUTER_BLOCK_ITEM.get());
                        output.accept(MONITOR_BLOCK_ITEM.get());
                        output.accept(PROJECTOR_BLOCK_ITEM.get());
                    })
                    .build());

    private ComputedRegistries() {}

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
    }
}
