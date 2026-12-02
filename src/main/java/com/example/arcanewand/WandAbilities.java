package com.example.arcanewand;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class WandAbilities {
	private WandAbilities() {}

	// ------------------------------------------------------------------
	// 1) ЗВЁЗДОПАД — на цель падает дождь из огненных метеоров
	// ------------------------------------------------------------------
	public static boolean starfall(ServerWorld w, ServerPlayerEntity p) {
		HitResult hit = p.raycast(40.0, 0.0f, false);
		if (hit.getType() == HitResult.Type.MISS) {
			p.sendMessage(Text.translatable("message.arcanewand.no_target"), true);
			return false;
		}
		Vec3d target = hit.getPos();

		// VFX/SFX каста: магический круг на земле + звук призыва
		w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.PLAYERS, 1.2f, 0.8f);
		WandEffects.add(new Task_Circle(w, target, 5.0, 40));

		for (int i = 0; i < 8; i++) {
			double ox = (w.random.nextDouble() - 0.5) * 9.0;
			double oz = (w.random.nextDouble() - 0.5) * 9.0;
			Vec3d land = new Vec3d(target.x + ox, target.y, target.z + oz);
			WandEffects.add(new Meteor(w, p, land, 10 + i * 4 + w.random.nextInt(4)));
		}
		return true;
	}

	/** Падающий метеор: задержка -> полёт 14 тиков с огненным шлейфом -> взрыв без разрушения блоков. */
	private static final class Meteor implements WandEffects.Task {
		private static final int FALL_TICKS = 14;
		private final ServerWorld w;
		private final ServerPlayerEntity owner;
		private final Vec3d land;
		private final Vec3d start;
		private int delay;
		private int age = 0;

		Meteor(ServerWorld w, ServerPlayerEntity owner, Vec3d land, int delay) {
			this.w = w;
			this.owner = owner;
			this.land = land;
			this.delay = delay;
			this.start = land.add((w.random.nextDouble() - 0.5) * 8, 28, (w.random.nextDouble() - 0.5) * 8);
		}

		@Override
		public boolean tick() {
			if (delay-- > 0) return false;
			if (age == 0) {
				w.playSound(null, land.x, land.y, land.z, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH,
						SoundCategory.PLAYERS, 2.0f, 0.5f);
			}
			age++;
			double t = Math.min(1.0, age / (double) FALL_TICKS);
			Vec3d pos = start.lerp(land, t * t); // ускорение при падении
			w.spawnParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 8, 0.25, 0.25, 0.25, 0.02);
			w.spawnParticles(ParticleTypes.LAVA, pos.x, pos.y, pos.z, 1, 0.2, 0.2, 0.2, 0.0);
			w.spawnParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 3, 0.1, 0.1, 0.1, 0.05);
			w.spawnParticles(ParticleTypes.SMOKE, pos.x, pos.y + 0.5, pos.z, 4, 0.2, 0.2, 0.2, 0.01);

			if (age >= FALL_TICKS) {
				impact();
				return true;
			}
			return false;
		}

		private void impact() {
			w.playSound(null, land.x, land.y, land.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.6f, 1.1f);
			w.playSound(null, land.x, land.y, land.z, SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, SoundCategory.PLAYERS, 1.5f, 0.7f);
			w.spawnParticles(ParticleTypes.EXPLOSION, land.x, land.y + 0.3, land.z, 2, 0.3, 0.3, 0.3, 0.0);
			w.spawnParticles(ParticleTypes.FLAME, land.x, land.y + 0.3, land.z, 40, 0.8, 0.4, 0.8, 0.12);
			w.spawnParticles(ParticleTypes.END_ROD, land.x, land.y + 0.5, land.z, 30, 0.6, 0.6, 0.6, 0.25);

			Box box = new Box(land.x - 3, land.y - 2, land.z - 3, land.x + 3, land.y + 3, land.z + 3);
			for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, box, le -> le.isAlive() && le != owner)) {
				e.damage(w.getDamageSources().indirectMagic(owner, owner), 8.0f);
				e.setOnFireFor(4);
			}
		}
	}

	/** Светящийся магический круг на земле. */
	private static final class Task_Circle implements WandEffects.Task {
		private final ServerWorld w;
		private final Vec3d c;
		private final double r;
		private int ticks;

		Task_Circle(ServerWorld w, Vec3d c, double r, int ticks) {
			this.w = w; this.c = c; this.r = r; this.ticks = ticks;
		}

		@Override
		public boolean tick() {
			double rot = ticks * 0.15;
			for (int i = 0; i < 24; i++) {
				double a = rot + i * Math.PI * 2 / 24;
				w.spawnParticles(ParticleTypes.ENCHANT, c.x + Math.cos(a) * r, c.y + 0.15, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
			}
			for (int i = 0; i < 5; i++) { // пятиконечная звезда
				double a1 = -rot + i * Math.PI * 4 / 5;
				double a2 = -rot + (i + 1) * Math.PI * 4 / 5;
				for (int s = 0; s < 6; s++) {
					double f = s / 6.0;
					double x = Math.cos(a1) * (1 - f) + Math.cos(a2) * f;
					double z = Math.sin(a1) * (1 - f) + Math.sin(a2) * f;
					w.spawnParticles(ParticleTypes.END_ROD, c.x + x * r, c.y + 0.15, c.z + z * r, 1, 0, 0, 0, 0);
				}
			}
			return --ticks <= 0;
		}
	}

	// ------------------------------------------------------------------
	// 2) ЛУННЫЙ РЫВОК — мгновенный телепорт вперёд на 14 блоков
	// ------------------------------------------------------------------
	public static boolean lunarBlink(ServerWorld w, ServerPlayerEntity p) {
		Vec3d eye = p.getEyePos();
		Vec3d dir = p.getRotationVec(1.0f);
		Vec3d end = eye.add(dir.multiply(14.0));
		BlockHitResult r = w.raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER,
				RaycastContext.FluidHandling.NONE, p));
		Vec3d dest = r.getType() == HitResult.Type.MISS ? end : r.getPos().subtract(dir.multiply(0.6));

		double eyeOffset = p.getEyeY() - p.getY();
		double dx = dest.x - p.getX();
		double dz = dest.z - p.getZ();
		double baseDy = dest.y - eyeOffset - p.getY();

		// ищем свободное место (сам уровень, потом выше)
		Double okDy = null;
		for (double up = 0; up <= 1.5; up += 0.5) {
			Box moved = p.getBoundingBox().offset(dx, baseDy + up, dz);
			if (w.isSpaceEmpty(p, moved)) { okDy = baseDy + up; break; }
		}
		if (okDy == null || Math.sqrt(dx * dx + dz * dz + okDy * okDy) < 1.5) {
			p.sendMessage(Text.translatable("message.arcanewand.no_space"), true);
			return false;
		}

		Vec3d from = p.getPos().add(0, 1, 0);
		Vec3d to = new Vec3d(p.getX() + dx, p.getY() + okDy, p.getZ() + dz);

		// VFX: вспышка в начале, шлейф вдоль пути, вспышка в конце
		burst(w, from);
		Vec3d line = to.add(0, 1, 0).subtract(from);
		int steps = (int) (line.length() * 3);
		for (int i = 0; i <= steps; i++) {
			Vec3d q = from.add(line.multiply(i / (double) Math.max(1, steps)));
			w.spawnParticles(ParticleTypes.REVERSE_PORTAL, q.x, q.y, q.z, 2, 0.1, 0.1, 0.1, 0.02);
			if (i % 3 == 0) w.spawnParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0.0);
		}
		w.playSound(null, from.x, from.y, from.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.4f);

		p.requestTeleport(to.x, to.y, to.z);
		p.fallDistance = 0;

		burst(w, to.add(0, 1, 0));
		w.playSound(null, to.x, to.y, to.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.8f);
		w.playSound(null, to.x, to.y, to.z, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.5f, 1.6f);
		return true;
	}

	private static void burst(ServerWorld w, Vec3d c) {
		w.spawnParticles(ParticleTypes.PORTAL, c.x, c.y, c.z, 50, 0.4, 0.8, 0.4, 0.8);
		w.spawnParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 20, 0.3, 0.6, 0.3, 0.15);
		w.spawnParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
	}

	// ------------------------------------------------------------------
	// 3) ЛЕДЯНАЯ НОВА — расширяющееся ледяное кольцо замораживает врагов
	// ------------------------------------------------------------------
	public static boolean frostNova(ServerWorld w, ServerPlayerEntity p) {
		Vec3d c = p.getPos();
		w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_PLAYER_HURT_FREEZE, SoundCategory.PLAYERS, 1.5f, 0.7f);
		w.playSound(null, p.getBlockPos(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.0f, 0.6f);
		w.spawnParticles(ParticleTypes.CLOUD, c.x, c.y + 0.2, c.z, 25, 0.3, 0.1, 0.3, 0.1);
		WandEffects.add(new FrostRing(w, p, c, 9.0));
		return true;
	}

	private static final class FrostRing implements WandEffects.Task {
		private final ServerWorld w;
		private final ServerPlayerEntity owner;
		private final Vec3d c;
		private final double maxR;
		private final Set<Entity> hit = new HashSet<>();
		private double r = 0.5;

		FrostRing(ServerWorld w, ServerPlayerEntity owner, Vec3d c, double maxR) {
			this.w = w; this.owner = owner; this.c = c; this.maxR = maxR;
		}

		@Override
		public boolean tick() {
			r += 0.9;
			int points = (int) (r * 10);
			for (int i = 0; i < points; i++) {
				double a = i * Math.PI * 2 / points;
				double x = c.x + Math.cos(a) * r;
				double z = c.z + Math.sin(a) * r;
				w.spawnParticles(ParticleTypes.SNOWFLAKE, x, c.y + 0.2, z, 1, 0.05, 0.1, 0.05, 0.02);
				if (i % 2 == 0) w.spawnParticles(ParticleTypes.SNOWFLAKE, x, c.y + 1.0, z, 1, 0.05, 0.3, 0.05, 0.02);
				if (i % 4 == 0) w.spawnParticles(ParticleTypes.END_ROD, x, c.y + 0.4, z, 1, 0, 0.2, 0, 0.0);
			}
			if (((int) (r * 2)) % 3 == 0) {
				w.playSound(null, c.x, c.y, c.z, SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 1.0f, 1.5f + (float) (r / 10));
			}

			Box box = new Box(c.x - r - 1, c.y - 1, c.z - r - 1, c.x + r + 1, c.y + 3, c.z + r + 1);
			List<LivingEntity> list = w.getEntitiesByClass(LivingEntity.class, box, e -> e.isAlive() && e != owner);
			for (LivingEntity e : list) {
				if (hit.contains(e)) continue;
				double d = Math.hypot(e.getX() - c.x, e.getZ() - c.z);
				if (d <= r + 0.5) {
					hit.add(e);
					e.damage(w.getDamageSources().indirectMagic(owner, owner), 6.0f);
					e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 3));
					e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 0));
					e.setFrozenTicks(e.getMinFreezeDamageTicks() + 100);
					w.spawnParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getBodyY(0.5), e.getZ(), 30, 0.4, 0.6, 0.4, 0.05);
					w.playSound(null, e.getBlockPos(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 0.8f, 1.3f);
				}
			}
			return r >= maxR;
		}
	}
}
