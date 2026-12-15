package brutalvanilla.lab.client;

import brutalvanilla.kit.client.AnimatedMobRenderer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Review;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The review in the game: a panel at the top left with the scene, its question, the bison's state and the keys, and
 * the keys that work the review. Left and right change the scene, up answers yes and down no, R replays the scene,
 * N opens a note, H shows or hides the hit boxes, and Enter, pressed twice, ships. The keys can be changed in the
 * controls; they do nothing outside the lab's world or with a screen open.
 */
final class ReviewPanel {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(LabMod.id("review"));
	private static final KeyMapping PREVIOUS = key("previous", InputConstants.KEY_LEFT);
	private static final KeyMapping NEXT = key("next", InputConstants.KEY_RIGHT);
	private static final KeyMapping YES = key("yes", InputConstants.KEY_UP);
	private static final KeyMapping NO = key("no", InputConstants.KEY_DOWN);
	private static final KeyMapping REPLAY = key("replay", InputConstants.KEY_R);
	private static final KeyMapping NOTE = key("note", InputConstants.KEY_N);
	private static final KeyMapping HIT_BOXES = key("hit_boxes", InputConstants.KEY_H);
	private static final KeyMapping SHIP = key("ship", InputConstants.KEY_RETURN);
	/** Ticks to press ship a second time. */
	private static final int SHIP_CONFIRM_TICKS = 100;
	private static final int MARGIN = 4;
	private static final int PADDING = 4;
	private static final int WIDTH = 150; // a narrow column, so the mob in the middle of the view stays free
	private static final int GAP = 3;
	private static final int ROW = 13;
	private static final int CAP = 11;
	private static final int CAP_EDGE = 0xFF202020;
	private static final int CAP_FACE = 0xFF606060;
	private static final int CAP_YES = 0xFF2E7D32;
	private static final int CAP_NO = 0xFFB03030;
	private static final int BACKGROUND = 0xA0000000;
	private static final int TITLE = 0xFFFFE070;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int SOFT = 0xFFB0B0B0;
	private static final int GOOD = 0xFF80FF80;
	private static final int BAD = 0xFFFF7070;

	private static int ticks;
	private static int shipArmedUntil = -1;

	private ReviewPanel() {
	}

	private static KeyMapping key(String name, int key) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key." + LabMod.MOD_ID + "." + name, key,
				CATEGORY));
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(ReviewPanel::tick);
		HudElementRegistry.addLast(LabMod.id("review"), ReviewPanel::extract);
	}

	private static void tick(Minecraft client) {
		ticks++;
		IntegratedServer server = client.getSingleplayerServer();
		if (server == null || Review.published() == null || client.gui.screen() != null) {
			return;
		}
		press(PREVIOUS, server, Review::previous);
		press(NEXT, server, Review::next);
		press(YES, server, review -> review.answer(true));
		press(NO, server, review -> review.answer(false));
		press(REPLAY, server, Review::replay);
		while (NOTE.consumeClick()) {
			client.gui.setScreen(new NoteScreen(server));
		}
		while (HIT_BOXES.consumeClick()) {
			AnimatedMobRenderer.showHitShapes(!AnimatedMobRenderer.hitShapesShown());
		}
		while (SHIP.consumeClick()) {
			if (ticks < shipArmedUntil) {
				shipArmedUntil = -1;
				Review.submit(server, Review::ship);
			} else {
				shipArmedUntil = ticks + SHIP_CONFIRM_TICKS;
			}
		}
	}

	private static void press(KeyMapping key, IntegratedServer server, Consumer<Review> action) {
		while (key.consumeClick()) {
			Review.submit(server, action);
		}
	}

	/** The controls as the panel lists them, two to a row. */
	private static final List<Control> CONTROLS = List.of(
			new Control("Scene", CAP_FACE, PREVIOUS, NEXT), new Control("Replay", CAP_FACE, REPLAY),
			new Control("Yes", CAP_YES, YES), new Control("No", CAP_NO, NO),
			new Control("Note", CAP_FACE, NOTE), new Control("Hit boxes", CAP_FACE, HIT_BOXES),
			new Control("Ship", CAP_FACE, SHIP));

	private record Control(String does, int colour, KeyMapping... keys) {
	}

	private record Line(FormattedCharSequence text, int colour) {
	}

	private static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Review.View view = Review.published();
		if (view == null) {
			return;
		}
		Font font = Minecraft.getInstance().font;
		List<Line> lines = new ArrayList<>();
		add(lines, font, "Scene " + view.scene().number() + " / " + view.scene().count() + ": " + view.scene().title(),
				TITLE);
		add(lines, font, view.scene().what(), SOFT);
		if (view.question() != null) {
			add(lines, font, "Question " + view.question().number() + " / " + view.question().count() + ": "
					+ view.question().text(), TEXT);
		} else {
			add(lines, font, "All questions of this scene are answered.", GOOD);
		}
		add(lines, font, view.mob().mob() + ": " + view.mob().line() + (view.setUp() ? "" : " (setting up)"), SOFT);
		if (!view.mob().behaviour().equals("manual")) {
			add(lines, font, "Chose " + view.mob().behaviour() + ": " + view.mob().reason(), SOFT);
		}
		add(lines, font, "Answered " + view.answered() + ", open " + view.open()
				+ (view.shipped() ? ", shipped" : ""), view.shipped() ? GOOD : SOFT);
		if (view.scenes().error() != null) {
			add(lines, font, "Scene file broken, scenes kept: " + view.scenes().error(), BAD);
		}
		String notice = ticks < shipArmedUntil ? "Press " + name(SHIP) + " again to ship." : view.notice();
		if (notice != null) {
			add(lines, font, notice, GOOD);
		}
		int textHeight = lines.size() * font.lineHeight;
		int rows = (CONTROLS.size() + 1) / 2;
		int height = textHeight + GAP + rows * ROW;
		graphics.fill(MARGIN, MARGIN, MARGIN + WIDTH + 2 * PADDING, MARGIN + height + 2 * PADDING, BACKGROUND);
		int y = MARGIN + PADDING;
		for (Line line : lines) {
			graphics.text(font, line.text, MARGIN + PADDING, y, line.colour);
			y += font.lineHeight;
		}
		y += GAP;
		for (int i = 0; i < CONTROLS.size(); i++) {
			control(graphics, font, CONTROLS.get(i), MARGIN + PADDING + i % 2 * (WIDTH / 2), y + i / 2 * ROW);
		}
	}

	/** One control: its keys as key caps, then what they do. */
	private static void control(GuiGraphicsExtractor graphics, Font font, Control control, int x, int y) {
		for (KeyMapping key : control.keys) {
			String cap = cap(key);
			int width = Math.max(font.width(cap) + 4, CAP);
			graphics.fill(x, y, x + width, y + CAP, CAP_EDGE);
			graphics.fill(x + 1, y + 1, x + width - 1, y + CAP - 2, control.colour);
			graphics.text(font, cap, x + (width - font.width(cap) + 1) / 2, y + 1, TEXT);
			x += width + 2;
		}
		graphics.text(font, control.does, x + 1, y + 1, SOFT);
	}

	/** What stands on a key's cap: an arrow for the arrow keys, else the key's name. */
	private static String cap(KeyMapping key) {
		return switch (KeyMappingHelper.getBoundKeyOf(key).getValue()) {
			case InputConstants.KEY_LEFT -> "\u2190";
			case InputConstants.KEY_RIGHT -> "\u2192";
			case InputConstants.KEY_UP -> "\u2191";
			case InputConstants.KEY_DOWN -> "\u2193";
			default -> name(key);
		};
	}

	private static void add(List<Line> lines, Font font, String text, int colour) {
		for (FormattedCharSequence part : font.split(Component.literal(text), WIDTH)) {
			lines.add(new Line(part, colour));
		}
	}

	private static String name(KeyMapping key) {
		return key.getTranslatedKeyMessage().getString();
	}
}
