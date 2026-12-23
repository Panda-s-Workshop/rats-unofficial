package com.github.alexthe666.rats.client.gui;

import com.github.alexthe666.rats.server.inventory.RatUpgradeMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class RatUpgradeScreen extends AbstractContainerScreen<RatUpgradeMenu> {

	private static final Identifier CHEST_GUI_TEXTURE = Identifier.parse("textures/gui/container/generic_54.png");
	private final int inventoryRows;

	public RatUpgradeScreen(RatUpgradeMenu container, Inventory playerInventory, Component name) {
		// 26.1: imageWidth/imageHeight are final, so the size has to go through the super constructor.
		super(container, playerInventory, name, DEFAULT_IMAGE_WIDTH, 114 + (container.inventory.getContainerSize() / 9) * 18);
		this.inventoryRows = container.inventory.getContainerSize() / 9;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int i = (this.width - this.imageWidth) / 2;
		int j = (this.height - this.imageHeight) / 2;
		graphics.blit(GuiPipeline.TEXTURED, CHEST_GUI_TEXTURE, i, j, 0, 0, this.imageWidth, this.inventoryRows * 18 + 17, 256, 256);
		graphics.blit(GuiPipeline.TEXTURED, CHEST_GUI_TEXTURE, i, j + this.inventoryRows * 18 + 17, 0, 126, this.imageWidth, 96, 256, 256);
	}
}
