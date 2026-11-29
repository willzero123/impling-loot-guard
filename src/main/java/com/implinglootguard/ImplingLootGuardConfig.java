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

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(ImplingLootGuardConfig.GROUP)
public interface ImplingLootGuardConfig extends Config
{
	String GROUP = "implinglootguard";

	@ConfigSection(
		name = "Guarded actions",
		description = "Which left-click actions to block on loot from impling jars",
		position = 0
	)
	String guardedActionsSection = "guardedActions";

	@ConfigSection(
		name = "Display",
		description = "Hover text and inventory overlay options",
		position = 1
	)
	String displaySection = "display";

	@ConfigItem(
		keyName = "guardWearWield",
		name = "Wear / Wield / Equip",
		description = "Block left-click Wear, Wield, and Equip on items looted from impling jars",
		position = 0,
		section = guardedActionsSection
	)
	default boolean guardWearWield()
	{
		return true;
	}

	@ConfigItem(
		keyName = "guardEat",
		name = "Eat",
		description = "Block left-click Eat on food looted from impling jars",
		position = 1,
		section = guardedActionsSection
	)
	default boolean guardEat()
	{
		return true;
	}

	@ConfigItem(
		keyName = "guardDrink",
		name = "Drink",
		description = "Block left-click Drink on potions and drinks looted from impling jars",
		position = 2,
		section = guardedActionsSection
	)
	default boolean guardDrink()
	{
		return true;
	}

	@ConfigItem(
		keyName = "guardUse",
		name = "Use",
		description = "Block left-click Use on items looted from impling jars",
		position = 3,
		section = guardedActionsSection
	)
	default boolean guardUse()
	{
		return true;
	}

	@ConfigItem(
		keyName = "guardClean",
		name = "Clean",
		description = "Block left-click Clean on grimy herbs looted from impling jars",
		position = 4,
		section = guardedActionsSection
	)
	default boolean guardClean()
	{
		return true;
	}

	@ConfigItem(
		keyName = "guardClues",
		name = "Clue scrolls & boxes",
		description = "Block left-click Read on clue scrolls and Open on scroll boxes looted from impling jars",
		position = 5,
		section = guardedActionsSection
	)
	default boolean guardClues()
	{
		return false;
	}

	@ConfigItem(
		keyName = "hoverTextMode",
		name = "Hover text",
		description = "Text shown when hovering a guarded item",
		position = 0,
		section = displaySection
	)
	default HoverTextMode hoverTextMode()
	{
		return HoverTextMode.GUARDED;
	}

	@ConfigItem(
		keyName = "showOverlay",
		name = "Show guarded overlay",
		description = "Highlight guarded impling loot items in your inventory",
		position = 1,
		section = displaySection
	)
	default boolean showOverlay()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "overlayColor",
		name = "Overlay color",
		description = "Color used to highlight guarded items in your inventory",
		position = 2,
		section = displaySection
	)
	default Color overlayColor()
	{
		return new Color(110, 120, 125, 80);
	}
}
