package dev.propulsionteam.computed;

import org.slf4j.Logger;

import dev.propulsionteam.computed.content.ComputedRegistries;
import dev.propulsionteam.computed.graph.NodeTypes;
import dev.propulsionteam.computed.graph.ProgramStorage;
import dev.propulsionteam.computed.network.ComputedNetworking;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Computed.MODID)
public class Computed {
    public static final String MODID = "computed";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Computed(IEventBus modEventBus, ModContainer modContainer) {
        NodeTypes.init();
        ComputedRegistries.register(modEventBus);
        ComputedNetworking.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(ComputedCommands::register);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> ProgramStorage.shutdown());
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

}
