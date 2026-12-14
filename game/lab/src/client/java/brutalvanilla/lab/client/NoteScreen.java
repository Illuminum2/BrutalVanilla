package brutalvanilla.lab.client;

import brutalvanilla.lab.Review;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;

/** A line for a note to the question shown: Enter saves it, Escape drops it. The game goes on behind it. */
final class NoteScreen extends Screen {
	private static final int WIDTH = 300;
	private static final int HEIGHT = 20;
	private static final int MAX_LENGTH = 500;
	private static final int WHITE = 0xFFFFFFFF;
	private final IntegratedServer server;
	private EditBox box;

	NoteScreen(IntegratedServer server) {
		super(Component.literal("Note"));
		this.server = server;
	}

	@Override
	protected void init() {
		box = new EditBox(font, (width - WIDTH) / 2, height / 2, WIDTH, HEIGHT, Component.literal("Note"));
		box.setMaxLength(MAX_LENGTH);
		box.setHint(Component.literal("What did you see?"));
		addRenderableWidget(box);
		setInitialFocus(box);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
			String text = box.getValue();
			if (!text.isBlank()) {
				Review.submit(server, review -> review.note(text));
			}
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(font, Component.literal("Note to the question shown. Enter saves it, Escape drops it."),
				width / 2, height / 2 - font.lineHeight - 4, WHITE);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
