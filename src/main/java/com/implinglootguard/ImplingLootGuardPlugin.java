/*
 * BSD 2-Clause License
 *
 * Copyright (c) 2026, willzero123 <willzerodev@gmail.com>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 *
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.implinglootguard;

import com.google.inject.Provides;
import java.awt.event.MouseEvent;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.ParamID;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.PostMenuSort;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetUtil;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemVariationMapping;
import net.runelite.client.input.MouseAdapter;
import net.runelite.client.input.MouseManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "Impling Loot Guard",
	description = "Prevents accidentally eating, drinking, or equipping loot from impling jars",
	tags = {"impling", "jar", "loot", "open", "misclick", "guard", "clue"}
)
public class ImplingLootGuardPlugin extends Plugin
{
	private static final String GUARDED_OPTION = "Guarded";

	private static final int[] EXTERNAL_CONTAINER_WIDGETS = {
		InterfaceID.Bankmain.UNIVERSE,
		InterfaceID.BankDepositbox.UNIVERSE,
		InterfaceID.Trademain.UNIVERSE,
		InterfaceID.GeOffers.UNIVERSE,
		InterfaceID.Shopmain.UNIVERSE,
		InterfaceID.SharedBank.UNIVERSE,
		InterfaceID.SeedVault.UNIVERSE
	};

	private static final Set<Integer> EXTERNAL_CONTAINER_GROUPS = Set.of(
		InterfaceID.BANKMAIN,
		InterfaceID.BANK_DEPOSITBOX,
		InterfaceID.TRADEMAIN,
		InterfaceID.GE_OFFERS,
		InterfaceID.SHOPMAIN,
		InterfaceID.SHARED_BANK,
		InterfaceID.SEED_VAULT
	);

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ItemManager itemManager;

	@Inject
	private ImplingLootGuardConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private MouseManager mouseManager;

	@Inject
	private ImplingLootGuardOverlay overlay;

	private final ImplingLootTracker tracker = new ImplingLootTracker();
	private final AtomicBoolean leftPressStartedInMenu = new AtomicBoolean();
	private boolean guardEntryInserted;

	private final MouseAdapter mouseListener = new MouseAdapter()
	{
		@Override
		public MouseEvent mousePressed(MouseEvent event)
		{
			if (SwingUtilities.isLeftMouseButton(event))
			{
				leftPressStartedInMenu.set(client.isMenuOpen());
			}
			return event;
		}
	};

	@Provides
	ImplingLootGuardConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ImplingLootGuardConfig.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
		mouseManager.registerMouseListener(mouseListener);
		clientThread.invokeLater(this::captureCurrentInventory);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		mouseManager.unregisterMouseListener(mouseListener);
		tracker.reset();
		leftPressStartedInMenu.set(false);
		guardEntryInserted = false;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.CONNECTION_LOST)
		{
			tracker.reset();
			guardEntryInserted = false;
		}
		else if (state == GameState.HOPPING)
		{
			tracker.clearPendingLoot();
		}
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (EXTERNAL_CONTAINER_GROUPS.contains(event.getGroupId()))
		{
			tracker.clearPendingLoot();
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() != InventoryID.INV)
		{
			return;
		}

		ItemContainer container = event.getItemContainer();
		if (container == null)
		{
			return;
		}

		tracker.onInventoryChanged(container.getItems(), client.getTickCount(), isExternalContainerOpen());
	}

	@Subscribe(priority = 1)
	public void onMenuOpened(MenuOpened event)
	{
		Menu menu = client.getMenu();
		MenuEntry[] entries = menu.getMenuEntries();
		if (entries.length == 0)
		{
			guardEntryInserted = false;
			return;
		}

		if (guardEntryInserted)
		{
			entries = removeSyntheticGuardEntries(menu, entries);
			guardEntryInserted = false;
		}

		restoreCancelForOpenMenu(menu, entries);
	}

	@Subscribe(priority = -1)
	public void onPostMenuSort(PostMenuSort event)
	{
		if (client.isMenuOpen())
		{
			return;
		}

		guardEntryInserted = false;

		Menu menu = client.getMenu();
		MenuEntry[] entries = menu.getMenuEntries();
		if (entries.length == 0)
		{
			return;
		}

		MenuEntry topEntry = entries[entries.length - 1];
		if (!isGuardedInventoryEntry(topEntry))
		{
			return;
		}

		if (config.hoverTextMode() == HoverTextMode.BLANK)
		{
			makeCancelDefault(menu, entries);
		}
		else
		{
			menu.createMenuEntry(-1)
				.setOption(GUARDED_OPTION)
				.setTarget("")
				.setType(MenuAction.RUNELITE)
				.onClick(entry -> {});
			guardEntryInserted = true;
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		boolean selectedFromOpenMenu = leftPressStartedInMenu.getAndSet(false);

		Widget widget = event.getWidget();
		if (widget == null || WidgetUtil.componentToInterface(widget.getId()) != InterfaceID.INVENTORY)
		{
			return;
		}

		String option = Text.removeTags(event.getMenuOption());
		if ("Loot".equals(option) && ImplingLootTracker.isFilledImplingJar(event.getItemId()))
		{
			tracker.recordJarLootClick(client.getTickCount());
			return;
		}

		MenuEntry entry = event.getMenuEntry();
		if (!isGuardedInventoryEntry(entry))
		{
			return;
		}

		if (!selectedFromOpenMenu)
		{
			event.consume();
		}
		else
		{
			tracker.clearSlot(entry.getParam0());
		}
	}

	boolean isVisiblyGuarded(int slot, int itemId)
	{
		if (!tracker.isSlotGuarded(slot) || itemId <= 0)
		{
			return false;
		}

		ItemComposition comp = itemManager.getItemComposition(itemId);
		String[] actions = comp.getInventoryActions();
		if (actions == null)
		{
			return false;
		}

		String primaryAction = getPrimaryInventoryAction(itemId, actions);
		return isGuardedAction(primaryAction, itemId);
	}

	private void captureCurrentInventory()
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}

		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		if (inventory != null)
		{
			tracker.captureSnapshot(inventory.getItems());
		}
	}

	private boolean isGuardedInventoryEntry(MenuEntry entry)
	{
		if (entry == null)
		{
			return false;
		}

		MenuAction type = entry.getType();
		if (type != MenuAction.CC_OP
			&& type != MenuAction.CC_OP_LOW_PRIORITY
			&& type != MenuAction.WIDGET_TARGET)
		{
			return false;
		}

		Widget widget = entry.getWidget();
		if (widget == null || WidgetUtil.componentToInterface(widget.getId()) != InterfaceID.INVENTORY)
		{
			return false;
		}

		if (!tracker.isSlotGuarded(entry.getParam0()))
		{
			return false;
		}

		return isGuardedAction(Text.removeTags(entry.getOption()), entry.getItemId());
	}

	private boolean isGuardedAction(String option, int itemId)
	{
		if (option == null)
		{
			return false;
		}

		switch (option)
		{
			case "Wear":
			case "Wield":
			case "Equip":
				return config.guardWearWield();
			case "Eat":
				return config.guardEat();
			case "Drink":
				return config.guardDrink();
			case "Use":
				return config.guardUse();
			case "Clean":
				return config.guardClean();
			case "Read":
				return config.guardClues() && isClueScroll(itemId);
			case "Open":
				return config.guardClues() && ImplingLootTracker.isScrollBox(itemId);
			default:
				return false;
		}
	}

	private boolean isClueScroll(int itemId)
	{
		if (itemId == ItemID.TRAIL_CLUE_BEGINNER || itemId == ItemID.TRAIL_CLUE_MASTER)
		{
			return true;
		}

		if (itemId <= 0)
		{
			return false;
		}

		ItemComposition comp = itemManager.getItemComposition(itemId);
		if (comp.getIntValue(ParamID.CLUE_SCROLL) != -1)
		{
			return true;
		}

		String name = comp.getName();
		return name != null && name.startsWith("Clue scroll");
	}

	private boolean isExternalContainerOpen()
	{
		for (int componentId : EXTERNAL_CONTAINER_WIDGETS)
		{
			Widget widget = client.getWidget(componentId);
			if (widget != null && !widget.isHidden())
			{
				return true;
			}
		}
		return false;
	}

	private String getPrimaryInventoryAction(int itemId, String[] actions)
	{
		if (Boolean.TRUE.equals(configManager.getConfiguration("runelite", "menuentryswapperplugin", Boolean.class)))
		{
			Integer swap = configManager.getConfiguration("menuentryswapper", "item_" + ItemVariationMapping.map(itemId), Integer.class);
			if (swap != null)
			{
				return swap == -1 ? "Use" : (swap >= 0 && swap < actions.length ? actions[swap] : null);
			}
		}

		int limit = Math.min(actions.length, 3);
		for (int i = 0; i < limit; i++)
		{
			if (actions[i] != null && !actions[i].isEmpty())
			{
				return actions[i];
			}
		}
		return "Use";
	}

	private static void makeCancelDefault(Menu menu, MenuEntry[] entries)
	{
		for (int i = 0; i < entries.length; i++)
		{
			if (entries[i].getType() == MenuAction.CANCEL)
			{
				MenuEntry cancelEntry = entries[i];
				cancelEntry.setOption("");
				System.arraycopy(entries, i + 1, entries, i, entries.length - i - 1);
				entries[entries.length - 1] = cancelEntry;
				menu.setMenuEntries(entries);
				return;
			}
		}

		menu.createMenuEntry(-1)
			.setOption("")
			.setTarget("")
			.setType(MenuAction.CANCEL);
	}

	private static MenuEntry[] removeSyntheticGuardEntries(Menu menu, MenuEntry[] entries)
	{
		int removed = 0;
		for (MenuEntry entry : entries)
		{
			if (isSyntheticGuardEntry(entry))
			{
				removed++;
			}
		}

		if (removed == 0)
		{
			return entries;
		}

		MenuEntry[] filtered = new MenuEntry[entries.length - removed];
		int index = 0;
		for (MenuEntry entry : entries)
		{
			if (!isSyntheticGuardEntry(entry))
			{
				filtered[index++] = entry;
			}
		}
		menu.setMenuEntries(filtered);
		return filtered;
	}

	private static boolean isSyntheticGuardEntry(MenuEntry entry)
	{
		return entry.getType() == MenuAction.RUNELITE
			&& GUARDED_OPTION.equals(entry.getOption())
			&& "".equals(entry.getTarget());
	}

	private static void restoreCancelForOpenMenu(Menu menu, MenuEntry[] entries)
	{
		for (int i = 0; i < entries.length; i++)
		{
			MenuEntry entry = entries[i];
			if (entry.getType() != MenuAction.CANCEL || !"".equals(entry.getOption()))
			{
				continue;
			}

			entry.setOption("Cancel");
			if (i > 0)
			{
				System.arraycopy(entries, 0, entries, 1, i);
				entries[0] = entry;
				menu.setMenuEntries(entries);
			}
			return;
		}
	}
}
