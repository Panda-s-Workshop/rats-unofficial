package com.github.alexthe666.rats.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;

public class CommandPressButton extends Button {

	public CommandPressButton(int x, int y, Button.OnPress onPress) {
		super(x, y, 76, 16, Component.literal(""), onPress, message -> Component.empty());
	}

	// 26.1: renderWidget(GuiGraphics, ...) became extractContents(GuiGraphicsExtractor, ...); the visible check is handled by AbstractWidget.
	@Override
	protected void extractContents(GuiGraphicsExtractor graphics) {
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		boolean flag = mouseX >= this.getX() && mouseY >= this.getY() && mouseX < this.getX() + this.width && mouseY < this.getY() + this.height;
		int i = 0;
		int j = 177;
		if (flag) {
			j += 16;
		}

		graphics.blit(GuiPipeline.TEXTURED, RatScreen.TEXTURE, this.getX(), this.getY(), i, j, this.width, this.height, 256, 256);
	}
}
