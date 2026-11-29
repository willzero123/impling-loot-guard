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

import java.util.Arrays;
import java.util.Set;
import net.runelite.api.Item;
import net.runelite.api.gameval.ItemID;

class ImplingLootTracker
{
	static final int INVENTORY_SIZE = 28;
	static final int PENDING_LOOT_TICKS = 3;

	static final Set<Integer> IMPLING_JAR_IDS = Set.of(
		ItemID.II_CAPTURED_IMPLING_1,
		ItemID.II_CAPTURED_IMPLING_2,
		ItemID.II_CAPTURED_IMPLING_3,
		ItemID.II_CAPTURED_IMPLING_4,
		ItemID.II_CAPTURED_IMPLING_5,
		ItemID.II_CAPTURED_IMPLING_6,
		ItemID.II_CAPTURED_IMPLING_7,
		ItemID.II_CAPTURED_IMPLING_8,
		ItemID.II_CAPTURED_IMPLING_9,
		ItemID.II_CAPTURED_IMPLING_10,
		ItemID.II_CAPTURED_IMPLING_11,
		ItemID.II_CAPTURED_IMPLING_12
	);

	static final Set<Integer> SCROLL_BOX_IDS = Set.of(
		ItemID.LEAGUE_CLUE_BOX_BEGINNER,
		ItemID.LEAGUE_CLUE_BOX_EASY,
		ItemID.LEAGUE_CLUE_BOX_MEDIUM,
		ItemID.LEAGUE_CLUE_BOX_HARD,
		ItemID.LEAGUE_CLUE_BOX_ELITE,
		ItemID.LEAGUE_CLUE_BOX_MASTER
	);

	private final int[] prevItemIds = new int[INVENTORY_SIZE];
	private final int[] prevQuantities = new int[INVENTORY_SIZE];
	private final boolean[] guardedSlots = new boolean[INVENTORY_SIZE];

	private boolean hasSnapshot;
	private int pendingLootClicks;
	private int pendingLootExpireTick = -1;

	ImplingLootTracker()
	{
		Arrays.fill(prevItemIds, -1);
	}

	static boolean isFilledImplingJar(int itemId)
	{
		return IMPLING_JAR_IDS.contains(itemId);
	}

	static boolean isScrollBox(int itemId)
	{
		return SCROLL_BOX_IDS.contains(itemId);
	}

	void reset()
	{
		Arrays.fill(prevItemIds, -1);
		Arrays.fill(prevQuantities, 0);
		Arrays.fill(guardedSlots, false);
		hasSnapshot = false;
		clearPendingLoot();
	}

	void clearPendingLoot()
	{
		pendingLootClicks = 0;
		pendingLootExpireTick = -1;
	}

	void captureSnapshot(Item[] items)
	{
		int[] currIds = new int[INVENTORY_SIZE];
		int[] currQtys = new int[INVENTORY_SIZE];
		fillSnapshot(items, currIds, currQtys);
		System.arraycopy(currIds, 0, prevItemIds, 0, INVENTORY_SIZE);
		System.arraycopy(currQtys, 0, prevQuantities, 0, INVENTORY_SIZE);
		hasSnapshot = true;
	}

	void recordJarLootClick(int currentTick)
	{
		if (pendingLootClicks == 0 || currentTick > pendingLootExpireTick)
		{
			pendingLootClicks = 0;
		}
		pendingLootClicks++;
		pendingLootExpireTick = currentTick + PENDING_LOOT_TICKS;
	}

	void onInventoryChanged(Item[] items, int currentTick, boolean externalContainerOpen)
	{
		int[] currIds = new int[INVENTORY_SIZE];
		int[] currQtys = new int[INVENTORY_SIZE];
		fillSnapshot(items, currIds, currQtys);

		if (!hasSnapshot)
		{
			System.arraycopy(currIds, 0, prevItemIds, 0, INVENTORY_SIZE);
			System.arraycopy(currQtys, 0, prevQuantities, 0, INVENTORY_SIZE);
			hasSnapshot = true;
			return;
		}

		if (pendingLootClicks > 0 && currentTick > pendingLootExpireTick)
		{
			clearPendingLoot();
		}

		int jarsRemoved = countFilledJars(prevItemIds) - countFilledJars(currIds);
		boolean isJarLoot = pendingLootClicks > 0 && jarsRemoved > 0 && !externalContainerOpen;

		if (isJarLoot)
		{
			pendingLootClicks = Math.max(0, pendingLootClicks - jarsRemoved);
			if (pendingLootClicks == 0)
			{
				pendingLootExpireTick = -1;
			}

			for (int i = 0; i < INVENTORY_SIZE; i++)
			{
				int currId = currIds[i];
				if (currId <= 0 || isFilledImplingJar(currId))
				{
					guardedSlots[i] = false;
				}
				else if (currId != prevItemIds[i])
				{
					guardedSlots[i] = true;
				}
				else if (currQtys[i] > prevQuantities[i] && isScrollBox(currId))
				{
					guardedSlots[i] = true;
				}
			}
		}
		else
		{
			updateForNonLootChange(currIds, currQtys);
		}

		System.arraycopy(currIds, 0, prevItemIds, 0, INVENTORY_SIZE);
		System.arraycopy(currQtys, 0, prevQuantities, 0, INVENTORY_SIZE);
	}

	boolean isSlotGuarded(int slot)
	{
		return slot >= 0 && slot < INVENTORY_SIZE && guardedSlots[slot];
	}

	void clearSlot(int slot)
	{
		if (slot >= 0 && slot < INVENTORY_SIZE)
		{
			guardedSlots[slot] = false;
		}
	}

	private void updateForNonLootChange(int[] currIds, int[] currQtys)
	{
		int changedCount = 0;
		int firstChanged = -1;
		int secondChanged = -1;

		for (int i = 0; i < INVENTORY_SIZE; i++)
		{
			if (currIds[i] != prevItemIds[i] || currQtys[i] != prevQuantities[i])
			{
				if (changedCount == 0)
				{
					firstChanged = i;
				}
				else if (changedCount == 1)
				{
					secondChanged = i;
				}
				changedCount++;
			}
		}

		if (changedCount == 2
			&& currIds[firstChanged] == prevItemIds[secondChanged]
			&& currQtys[firstChanged] == prevQuantities[secondChanged]
			&& currIds[secondChanged] == prevItemIds[firstChanged]
			&& currQtys[secondChanged] == prevQuantities[firstChanged])
		{
			boolean tmp = guardedSlots[firstChanged];
			guardedSlots[firstChanged] = guardedSlots[secondChanged];
			guardedSlots[secondChanged] = tmp;
			return;
		}

		for (int i = 0; i < INVENTORY_SIZE; i++)
		{
			if (currIds[i] <= 0 || currIds[i] != prevItemIds[i])
			{
				guardedSlots[i] = false;
			}
		}
	}

	private static void fillSnapshot(Item[] items, int[] ids, int[] qtys)
	{
		Arrays.fill(ids, -1);
		Arrays.fill(qtys, 0);
		if (items == null)
		{
			return;
		}

		int len = Math.min(items.length, INVENTORY_SIZE);
		for (int i = 0; i < len; i++)
		{
			Item item = items[i];
			if (item != null && item.getId() > 0)
			{
				ids[i] = item.getId();
				qtys[i] = item.getQuantity();
			}
		}
	}

	private static int countFilledJars(int[] ids)
	{
		int count = 0;
		for (int id : ids)
		{
			if (isFilledImplingJar(id))
			{
				count++;
			}
		}
		return count;
	}
}
