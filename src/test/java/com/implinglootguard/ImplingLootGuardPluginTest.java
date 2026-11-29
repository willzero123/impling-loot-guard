package com.implinglootguard;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class ImplingLootGuardPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(ImplingLootGuardPlugin.class);
		RuneLite.main(args);
	}
}
