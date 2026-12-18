package me.purpleeast.mods.ppe_essentials;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.serialization.MapCodec;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionSet;

import java.util.function.Predicate;
import java.util.function.UnaryOperator;

public final class PpeCommandCompat {
    private PpeCommandCompat() {
    }

    static ArgumentType<Integer> integer(int min, int max) {
        return IntegerArgument.integer(min, max);
    }

    static ArgumentType<String> greedyString() {
        return StringArgument.greedyString();
    }

    static Predicate<CommandSourceStack> requirement(String key, boolean allowDisabled) {
        return Commands.hasPermission(new CommandPermission(key, allowDisabled));
    }

    static boolean commandAvailable(CommandSourceStack source, String command) {
        return !source.getServer().getCommands().parseBox().parse(command, ParseContext.of(source)).isEmpty();
    }

    private record CommandPermission(String key, boolean allowDisabled) implements PermissionCheck {
        @Override
        public boolean check(PermissionSet permissions) {
            return PpeConfig.commandEnabled(key)
                    ? PpeCompat.hasPermission(permissions, PpeConfig.commandPermission(key)) : allowDisabled;
        }

        @Override
        public MapCodec<CommandPermission> codec() {
            return MapCodec.unit(this);
        }
    }

    static SuggestionProvider<CommandSourceStack> warpSuggestions(UnaryOperator<SuggestionsBuilder> adjust) {
        return SuggestionProviders.serverOnly((server, context, builder) -> PpeCommands.suggestWarps(server, adjust.apply(builder)));
    }

    private static Command<CommandSourceStack> executable(ParseBox.Result parsed) throws CommandSyntaxException {
        return parsed.unpack().getTopContext().getLastChild().getCommand();
    }

    public static void rememberCommand(CommandSourceStack source, ParseBox.Result parsed) {
        if (source.isSilent() || source.getPlayer() == null) {
            return;
        }
        try {
            PpeCommands.rememberCommand(source, parsed.commandString(), executable(parsed));
        } catch (CommandSyntaxException ignored) {
            // Vanilla reports invalid input, which must not replace the last valid command.
        }
    }

    static Runnable prepareReplay(CommandSourceStack source, String input) throws CommandSyntaxException {
        var parsed = source.getServer().getCommands().parseBox().parse(input, ParseContext.of(source));
        if (executable(parsed) instanceof PpeCommands.RepeatCommand) {
            return null;
        }
        return () -> Commands.performCommand(source, parsed, input);
    }
}
