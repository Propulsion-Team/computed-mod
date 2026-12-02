package dev.propulsionteam.computed;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.propulsionteam.computed.content.ComputedRegistries;
import dev.propulsionteam.computed.content.blocks.ComputerBlockEntity;
import dev.propulsionteam.computed.graph.ComputerGraph;
import dev.propulsionteam.computed.graph.ProgramStorage;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class ComputedCommands {
    private ComputedCommands() {}

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("computed")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("clear")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(context -> clear(context.getSource(),
                                        BlockPosArgument.getLoadedBlockPos(context, "pos")))))
                .then(Commands.literal("give")
                        .then(Commands.argument("program", LongArgumentType.longArg(1))
                                .executes(context -> give(context.getSource(),
                                        LongArgumentType.getLong(context, "program"))))));
    }

    private static int clear(CommandSourceStack source, BlockPos pos) {
        if (!(source.getLevel().getBlockEntity(pos) instanceof ComputerBlockEntity computer)) {
            source.sendFailure(Component.translatable("computed.command.not_computer"));
            return 0;
        }
        long id = computer.programId();
        if (id == 0) {
            source.sendFailure(Component.translatable("computed.command.no_program"));
            return 0;
        }
        ProgramStorage.of(source.getServer()).save(id, new ComputerGraph());
        source.sendSuccess(() -> Component.translatable("computed.command.cleared", id), true);
        return 1;
    }

    private static int give(CommandSourceStack source, long id) throws CommandSyntaxException {
        if (!ProgramStorage.of(source.getServer()).exists(id)) {
            source.sendFailure(Component.translatable("computed.command.unknown_program", id));
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = new ItemStack(ComputedRegistries.COMPUTER_BLOCK_ITEM.get());
        stack.set(ComputedRegistries.PROGRAM_ID.get(), id);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        source.sendSuccess(() -> Component.translatable("computed.command.given", id), true);
        return 1;
    }
}
