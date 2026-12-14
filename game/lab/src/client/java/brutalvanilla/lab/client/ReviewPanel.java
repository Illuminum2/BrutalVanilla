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
		add(lines, font, "Bison: " + view.mob().line() + (view.setUp() ? "" : " (setting up)"), SOFT);
		add(lines, font, "Answered " + view.answered() + ", open " + view.open()
				+ (view.shipped() ? ", shipped" : ""), view.shipped() ? GOOD : SOFT);
		if (view.scenes().error() != null) {
			add(lines, font, "Scene file broken, scenes kept: " + view.scenes().error(), BAD);
		}
		String notice = ticks < shipArmedUntil ? "Press " + name(SHIP) + " again to ship." : view.notice();
		if (notice != null) {
			add(lines, font, notice, GOOD);
		}
		add(lines, font, name(PREVIOUS) + " / " + name(NEXT) + " scene, " + name(YES) + " yes, " + name(NO) + " no, "
				+ name(REPLAY) + " replay, " + name(NOTE) + " note, " + name(HIT_BOXES) + " hit boxes, " + name(SHIP)
				+ " ship", SOFT);
		int height = lines.size() * font.lineHeight;
		graphics.fill(MARGIN, MARGIN, MARGIN + WIDTH + 2 * PADDING, MARGIN + height + 2 * PADDING, BACKGROUND);
		int y = MARGIN + PADDING;
		for (Line line : lines) {
			graphics.text(font, line.text, MARGIN + PADDING, y, line.colour);
			y += font.lineHeight;
		}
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
