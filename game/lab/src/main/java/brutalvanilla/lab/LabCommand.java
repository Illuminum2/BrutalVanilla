package brutalvanilla.lab;

import brutalvanilla.anim.ActionState;
import brutalvanilla.kit.MobAnimation;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;

/**
 * {@code /lab}: drives every lab mob within {@value #RANGE} blocks, the smallest driver of the kit's server interface.
 * {@code walk|trot|run [blocks]} moves it straight ahead at the gait's natural speed; {@code start|play <action>},
 * {@code release}, {@code hurry [budget]} and {@code cut} work its action. {@code exit authored|direct_hurry|direct_all}
 * sets how actions are left ({@link ActionState.Exit}), for these mobs and every mob made later in this session.
 * The review needs none of these; they are for trying things by hand.
 */
final class LabCommand {
	private static final double RANGE = 32.0;
	private static final List<String> EXITS = Arrays.stream(ActionState.Exit.values())
			.map(e -> e.name().toLowerCase(Locale.ROOT)).toList();
	/** How the actions of mobs made from now on are left; kept until the game closes. */
	private static ActionState.Exit exit = ActionState.Exit.AUTHORED;

	private LabCommand() {
	}

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		var lab = Commands.literal("lab");
		lab.then(Commands.literal("auto").executes(c -> each(c, b -> b.automatic("live"))));
		lab.then(Commands.literal("manual").executes(c -> each(c, LabMob::manual, false)));
		for (String gait : Step.GAITS) {
			lab.then(Commands.literal(gait)
					.executes(c -> move(c, gait, Step.DEFAULT_BLOCKS))
					.then(Commands.argument("blocks", FloatArgumentType.floatArg(0.5F))
							.executes(c -> move(c, gait, FloatArgumentType.getFloat(c, "blocks")))));
		}
		lab.then(Commands.literal("start").then(action().executes(c -> each(c, b -> b.start(action(c))))));
		lab.then(Commands.literal("play").then(action().executes(c -> each(c, b -> b.play(action(c))))));
		lab.then(Commands.literal("release").executes(c -> each(c, MobAnimation::release)));
		lab.then(Commands.literal("hurry")
				.executes(c -> each(c, b -> b.hurry(MobAnimation.DEFAULT_HURRY)))
				.then(Commands.argument("budget", FloatArgumentType.floatArg(0.0F))
						.executes(c -> each(c, b -> b.hurry(FloatArgumentType.getFloat(c, "budget"))))));
		lab.then(Commands.literal("cut").executes(c -> each(c, MobAnimation::cut)));
		lab.then(Commands.literal("exit").then(Commands.argument("mode", StringArgumentType.word())
				.suggests((c, builder) -> SharedSuggestionProvider.suggest(EXITS, builder))
				.executes(LabCommand::exit)));
		dispatcher.register(lab);
	}

	private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> action() {
		return Commands.argument("action", StringArgumentType.word())
				.suggests((c, builder) -> {
					List<String> names = Arrays.stream(LabSpecies.values()).flatMap(s -> s.actions().stream())
							.distinct().toList();
					return SharedSuggestionProvider.suggest(names, builder);
				});
	}

	private static String action(CommandContext<CommandSourceStack> context) {
		return StringArgumentType.getString(context, "action");
	}

	/** How the actions of a mob made now are left. */
	static ActionState.Exit exit() {
		return exit;
	}

	private static int exit(CommandContext<CommandSourceStack> context) {
		String mode = StringArgumentType.getString(context, "mode");
		if (!EXITS.contains(mode)) {
			context.getSource().sendFailure(Component.literal("exit must be one of " + EXITS + ", was " + mode));
			return 0;
		}
		exit = ActionState.Exit.valueOf(mode.toUpperCase(Locale.ROOT));
		context.getSource().sendSuccess(() -> Component.literal("exit " + mode), false);
		return each(context, b -> b.setExit(exit), false);
	}

	private static int move(CommandContext<CommandSourceStack> context, String gait, double blocks) {
		return each(context, b -> b.moveAhead(gait, blocks));
	}

	private static int each(CommandContext<CommandSourceStack> context, Consumer<LabMob> command) {
		return each(context, command, true);
	}

	private static int each(CommandContext<CommandSourceStack> context, Consumer<LabMob> command, boolean manual) {
		CommandSourceStack source = context.getSource();
		List<LabMob> mobs = source.getLevel().getEntitiesOfClass(LabMob.class,
				AABB.ofSize(source.getPosition(), 2 * RANGE, 2 * RANGE, 2 * RANGE));
		try {
			for (LabMob animal : mobs) {
				if (manual) {
					animal.manual();
				}
				command.accept(animal);
			}
		} catch (IllegalArgumentException e) {
			source.sendFailure(Component.literal(e.getMessage()));
			return 0;
		}
		source.sendSuccess(() -> Component.literal(mobs.size() + " mobs, phases "
				+ mobs.stream().map(LabMob::phase).toList()), false);
		return mobs.size();
	}
}
