package com.verticalslotcycle;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

/**
 * Vertical Slot Cycle.
 *
 * <p>Every hotbar slot has a "column": the three main-inventory slots directly above it
 * (top row = inventory index 9 + slot, middle = 18 + slot, bottom = 27 + slot).
 * The column for the selected hotbar slot is drawn just to the right of the hotbar,
 * laid out the same way it appears in the inventory screen, and two keybinds rotate
 * the four items (column + hand) up or down by one position.
 */
public class VerticalSlotCycle implements ClientModInitializer {
	public static final String MOD_ID = "verticalslotcycle";

	private static final int SLOT = 20;          // spacing between slots, same as the vanilla hotbar
	private static final int COLUMN_W = 22;      // 20 + 1px border each side
	private static final int COLUMN_H = SLOT * 3 + 2;
	private static final int GAP_FROM_HOTBAR = 8;

	private static KeyMapping cycleUp;
	private static KeyMapping cycleDown;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(id("main"));

		cycleUp = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key." + MOD_ID + ".cycle_up", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, category));
		cycleDown = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key." + MOD_ID + ".cycle_down", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (cycleUp.consumeClick()) {
				cycle(client, true);
			}

			while (cycleDown.consumeClick()) {
				cycle(client, false);
			}
		});

		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, id("column_preview"), VerticalSlotCycle::extractColumn);
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Inventory indices of the column above a hotbar slot, ordered top to bottom. */
	private static int[] column(int hotbarSlot) {
		return new int[] {9 + hotbarSlot, 18 + hotbarSlot, 27 + hotbarSlot};
	}

	// ------------------------------------------------------------------ cycling

	/**
	 * Rotates the column + selected hotbar slot by one position.
	 *
	 * <p>Up: every item moves up one slot; the hand item goes into the bottom inventory row
	 * and the top-row item wraps around into your hand.
	 * <br>Down: every item moves down one slot; the item directly above your hand comes into
	 * your hand and the hand item wraps around to the top row.
	 *
	 * <p>Implemented as three vanilla "swap with hotbar" clicks (the same thing as hovering a
	 * slot in the inventory and pressing a number key), so it works on any server without the
	 * mod installed there.
	 */
	private static void cycle(Minecraft client, boolean up) {
		LocalPlayer player = client.player;

		if (player == null || client.gameMode == null || player.isSpectator()) return;
		if (client.gui.screen() != null) return;                    // only in-game, no menu open
		if (player.containerMenu != player.inventoryMenu) return;   // no other container open

		Inventory inventory = player.getInventory();
		int selected = inventory.getSelectedSlot();
		if (!Inventory.isHotbarSlot(selected)) return;

		int[] col = column(selected);

		// Nothing to move: skip sending packets.
		if (inventory.getItem(selected).isEmpty()
				&& inventory.getItem(col[0]).isEmpty()
				&& inventory.getItem(col[1]).isEmpty()
				&& inventory.getItem(col[2]).isEmpty()) {
			return;
		}

		// Swap order: down = top, middle, bottom; up = bottom, middle, top.
		int[] order = up ? new int[] {col[2], col[1], col[0]} : new int[] {col[0], col[1], col[2]};

		int containerId = player.inventoryMenu.containerId;

		for (int inventoryIndex : order) {
			int menuSlot = menuSlotFor(player, inventoryIndex);
			if (menuSlot < 0) return;

			client.gameMode.handleContainerInput(containerId, menuSlot, selected, ContainerInput.SWAP, player);
		}
	}

	/** Finds the inventory-menu slot number that shows the given player-inventory index. */
	private static int menuSlotFor(LocalPlayer player, int inventoryIndex) {
		Inventory inventory = player.getInventory();

		for (Slot slot : player.inventoryMenu.slots) {
			if (slot.container == inventory && slot.getContainerSlot() == inventoryIndex) {
				return slot.index;
			}
		}

		return -1;
	}

	// ------------------------------------------------------------------ HUD

	private static void extractColumn(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;

		if (player == null || player.isSpectator()) return;

		Inventory inventory = player.getInventory();
		int selected = inventory.getSelectedSlot();
		if (!Inventory.isHotbarSlot(selected)) return;

		int centerX = graphics.guiWidth() / 2;
		int x = centerX + 91 + GAP_FROM_HOTBAR;

		// Left-handed players get the offhand slot on the right side of the hotbar; move past it.
		if (player.getMainArm() == HumanoidArm.LEFT && !player.getOffhandItem().isEmpty()) {
			x += 29;
		}

		int top = graphics.guiHeight() - COLUMN_H - 1;

		// Frame, styled to sit comfortably next to the vanilla hotbar.
		graphics.fill(x, top, x + COLUMN_W, top + COLUMN_H, 0xA0000000);
		outline(graphics, x, top, COLUMN_W, COLUMN_H, 0xFF5A5A5A);

		int[] col = column(selected);

		for (int row = 0; row < 3; row++) {
			int slotX = x + 2;
			int slotY = top + 2 + row * SLOT;

			graphics.fill(slotX, slotY, slotX + 18, slotY + 18, 0x40FFFFFF);

			ItemStack stack = inventory.getItem(col[row]);
			if (!stack.isEmpty()) {
				graphics.item(stack, slotX + 1, slotY + 1);
				graphics.itemDecorations(client.font, stack, slotX + 1, slotY + 1);
			}
		}
	}

	private static void outline(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
		graphics.fill(x, y, x + w, y + 1, color);
		graphics.fill(x, y + h - 1, x + w, y + h, color);
		graphics.fill(x, y, x + 1, y + h, color);
		graphics.fill(x + w - 1, y, x + w, y + h, color);
	}
}
