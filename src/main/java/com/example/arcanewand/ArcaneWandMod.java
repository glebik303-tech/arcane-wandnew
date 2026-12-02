package com.example.arcanewand;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class ArcaneWandMod implements ModInitializer {
	public static final String MOD_ID = "arcanewand";

	public static final Item ARCANE_WAND = new ArcaneWandItem(
			new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC));

	@Override
	public void onInitialize() {
		Registry.register(Registries.ITEM, new Identifier(MOD_ID, "arcane_wand"), ARCANE_WAND);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(ARCANE_WAND));

		// Тикаем визуальные эффекты (метеоры, ледяное кольцо)
		ServerTickEvents.END_SERVER_TICK.register(server -> WandEffects.tick());
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> WandEffects.clear());
	}
}
