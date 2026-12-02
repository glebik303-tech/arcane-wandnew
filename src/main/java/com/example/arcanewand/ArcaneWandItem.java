package com.example.arcanewand;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;
import org.jetbrains.annotations.Nullable;

public class ArcaneWandItem extends Item {
	public static final int ABILITY_COUNT = 3;
	private static final int[] COOLDOWNS = {200, 40, 140}; // в тиках

	public ArcaneWandItem(Settings settings) {
		super(settings);
	}

	public static int getAbility(ItemStack stack) {
		return stack.hasNbt() ? Math.floorMod(stack.getNbt().getInt("Ability"), ABILITY_COUNT) : 0;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);

		// Shift + ПКМ — смена заклинания
		if (player.isSneaking()) {
			int next = (getAbility(stack) + 1) % ABILITY_COUNT;
			stack.getOrCreateNbt().putInt("Ability", next);
			if (!world.isClient) {
				player.sendMessage(Text.translatable("message.arcanewand.selected",
						Text.translatable("ability.arcanewand." + next)).formatted(Formatting.LIGHT_PURPLE), true);
				world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
						SoundCategory.PLAYERS, 1.0f, 1.3f);
			}
			return TypedActionResult.success(stack, world.isClient());
		}

		if (world.isClient) {
			return TypedActionResult.success(stack, true);
		}

		ServerWorld sw = (ServerWorld) world;
		ServerPlayerEntity sp = (ServerPlayerEntity) player;
		int ability = getAbility(stack);

		boolean cast = switch (ability) {
			case 0 -> WandAbilities.starfall(sw, sp);
			case 1 -> WandAbilities.lunarBlink(sw, sp);
			default -> WandAbilities.frostNova(sw, sp);
		};

		if (cast) {
			player.getItemCooldownManager().set(this, COOLDOWNS[ability]);
			return TypedActionResult.consume(stack);
		}
		return TypedActionResult.fail(stack);
	}

	@Override
	public boolean hasGlint(ItemStack stack) {
		return true;
	}

	@Override
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.translatable("tooltip.arcanewand.current",
				Text.translatable("ability.arcanewand." + getAbility(stack))).formatted(Formatting.LIGHT_PURPLE));
		tooltip.add(Text.translatable("tooltip.arcanewand.how").formatted(Formatting.GRAY));
	}
}
