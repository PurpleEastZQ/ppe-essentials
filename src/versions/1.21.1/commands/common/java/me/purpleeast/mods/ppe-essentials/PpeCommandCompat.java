package me.purpleeast.mods.ppe_essentials;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import java.util.function.Predicate;
import java.util.function.UnaryOperator;

public final class PpeCommandCompat {
    private PpeCommandCompat() {
    }

    static ArgumentType<Integer> integer(int min, int max) {
        return IntegerArgumentType.integer(min, max);
    }

    static ArgumentType<String> greedyString() {
        return StringArgumentType.greedyString();
    }

    static Predicate<CommandSourceStack> requirement(String key, boolean allowDisabled) {
        return source -> (allowDisabled && !PpeConfig.commandEnabled(key)) || PpeCommands.canUse(source, key);
    }

    static boolean commandAvailable(CommandSourceStack source, String command) {
        var node = source.getServer().getCommands().getDispatcher().getRoot().getChild(command);
        return node != null && node.canUse(source);
    }

    static SuggestionProvider<CommandSourceStack> warpSuggestions(UnaryOperator<SuggestionsBuilder> adjust) {
        return (context, builder) -> PpeCommands.suggestWarps(context.getSource().getServer(), adjust.apply(builder));
    }

    public static void rememberCommand(ParseResults<CommandSourceStack> parsed) {
        if (!parsed.getReader().canRead()) {
            PpeCommands.rememberCommand(parsed.getContext().getSource(), parsed.getReader().getString(),
                    parsed.getContext().getLastChild().getCommand());
        }
    }

    static Runnable prepareReplay(CommandSourceStack source, String input) throws CommandSyntaxException {
        var commands = source.getServer().getCommands();
        var parsed = commands.getDispatcher().parse(input, source);
        Commands.validateParseResults(parsed);
        if (parsed.getContext().getLastChild().getCommand() instanceof PpeCommands.RepeatCommand) {
            return null;
        }
        return () -> commands.performCommand(parsed, input);
    }
}
