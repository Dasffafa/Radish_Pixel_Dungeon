package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.effects.DragonEffects;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

public class DragonCore extends Mob implements IncomingDamageModifier {

	@Override
	protected void collectDamageModifiers(List<IncomingDamageModifier> modifiers) {
		super.collectDamageModifiers(modifiers);
		modifiers.add(this);
	}

	@Override
	public int onAllCalculationFinished(int damage, DamageInfo info) {
		return AttackBundle.limitLikeSlime(this, info, damage, 25);
	}

	private int delay = 3;
	private int aim = -1;
	private int spreadFrom = -1;
	private int sourceId;
	private int[] targets = new int[0];
	private volatile int warningId;
	private CharSprite litSprite;
	private boolean shattered;

	{
		spriteClass = BossSprite.Core.class;
		HP = HT = 50;
		viewDistance = 8;
		defenseSkill = 0;
		EXP = 0;
		maxLvl = -2;
		PASSIVE = new Watch();
		state = PASSIVE;
		properties.add(Property.MINIBOSS);
		properties.add(Property.FIERY);
		properties.add(Property.IMMOVABLE);
		properties.add(Property.STATIC);
	}

	private class Watch extends Passive {
		@Override
		public boolean act(boolean seen, boolean justAlerted) {
			enemySeen = seen;
			if (spreadFrom != -1) {
				if (canSpread(Dungeon.level)) {
					for (int cell : targets) {
						if (cell != spreadFrom && canIgnite(Dungeon.level, cell)) ignite(cell);
					}
				}
				spreadFrom = -1;
				targets = new int[0];
				warningId++;
			} else if (aim != -1) {
				int center = aim;
				aim = -1;
				warningId++;
				if (canIgnite(Dungeon.level, center) && Arrays.stream(targets).anyMatch(cell -> cell == center)) {
					DragonEffects.coreShot(sprite, pos, center);
					spreadFrom = center;
					sourceId = ignite(center);
					showWarning();
				} else {
					targets = new int[0];
				}
			}
			if (delay > 0) delay--;
			if (delay == 0 && seen && !isCharmedBy(enemy) && canIgnite(Dungeon.level, enemy.pos)) {
				aim = enemy.pos;
				// 预警后被挖开的地格不应凭空起火。泼水仍能扑灭预警区内的火焰。
				ArrayList<Integer> cells = ChargingBoss.square(aim, 1);
				cells.removeIf(c -> !canIgnite(Dungeon.level, c));
				targets = ChargingBoss.cells(cells);
				delay = Random.IntRange(3, 5);
				showWarning();
				if (cells.contains(Dungeon.hero.pos)) {
					GLog.w(Messages.get(DragonCore.this, "warn"));
					Dungeon.hero.interrupt();
				}
			}
			if (aim != -1) spendWarningTurn();
			else spendConstant(TICK);
			return true;
		}
	}

	// 旧图可能有龙核看得见入口的补给，开战前不把这九格算入预警和点火范围。
	private static boolean sheltered(Level level, int cell) {
		return level instanceof DragonBossLevel && !level.locked && level.distance(level.entrance(), cell) <= 1;
	}

	// 龙核可能出现在预警区内，旧存档的目标列表也可能包含施法者自身。
	private static boolean canIgnite(Level level, int cell) {
		return !level.water[cell] && !level.solid[cell] && !sheltered(level, cell)
				&& !(level.findMob(cell) instanceof DragonCore);
	}

	// 地火可能要等到下一轮才行动。落地即按普通地火的规则烧到角色、物堆和植被。
	private static int ignite(int cell) {
		boolean wasBurning = Blob.volumeAt(cell, Fire.class) > 0;
		Fire fire = Blob.seed(cell, 3, Fire.class);
		GameScene.add(fire);
		return fire.igniteNow(cell, wasBurning);
	}

	private boolean sameFire(Level level, int center) {
		Fire fire = (Fire) level.blobs.get(Fire.class);
		return fire != null && fire.stillBurning(center, sourceId);
	}

	private boolean canSpread(Level level) {
		return spreadFrom != -1 && canIgnite(level, spreadFrom) && sameFire(level, spreadFrom);
	}

	private void showWarning() {
		final int id = ++warningId;
		final Level level = Dungeon.level;
		int center = aim != -1 ? aim : spreadFrom;
		if (center == -1 || level == null || sprite == null || sprite.parent == null || !canIgnite(level, center)) return;
		// 标记每帧更新，不能在渲染线程遍历随时可能增减的怪物列表。
		boolean spreading = spreadFrom != -1;
		BooleanSupplier valid = () -> warningId == id && isActive() && Dungeon.level == level && level.mobs.contains(this)
				&& !level.water[center] && !level.solid[center] && (!spreading || sameFire(level, center));
		if (!valid.getAsBoolean()) return;
		for (int cell : targets) {
			if (cell == spreadFrom || !canIgnite(level, cell)) continue;
			TargetedCell marker = DragonEffects.coreWarning(cell, () -> valid.getAsBoolean()
					&& !level.water[cell] && !level.solid[cell], pos, center,
					spreading || cell == center ? 1 : 2);
			marker.visible = level.heroFOV[cell];
			sprite.parent.addToBack(marker);
		}
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		if (sprite != null && sprite.parent != null && litSprite != sprite) {
			litSprite = sprite;
			DragonEffects.coreLight(sprite);
		}
		showWarning();
	}

	private CaveDragon dragon() {
		if (Dungeon.level == null) return null;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof CaveDragon && mob.isActive()) return (CaveDragon) mob;
		}
		return null;
	}

	@Override
	public void die(Object cause) {
		// 解除死亡标记时可能再次调用死亡处理，碎裂与掉落只结算一次。
		if (shattered || !Dungeon.level.mobs.contains(this)) return;
		shattered = true;
		warningId++;
		CaveDragon dragon = dragon();
		super.die(cause);
		if (dragon != null && dragon.isActive()) dragon.coreDied(lastAttacker, pos);
	}

	@Override
	public String description() {
		String text = super.description();
		CaveDragon dragon = dragon();
		if (dragon == null || !Dungeon.level.mobs.contains(this)) return text;
		int count = dragon.cores();
		text += "\n\n" + Messages.get(this, "healing", count, CaveDragon.healingPerTurn(count));
		return text + powers(count);
	}

	static String powers(int count) {
		StringBuilder powers = new StringBuilder();
		for (int n = 2; n <= Math.min(8, count); n += 2) {
			powers.append("\n").append(Messages.get(DragonCore.class, "power_" + n));
		}
		return powers.toString();
	}

	@Override
	public void beckon(int cell) {
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("fire_delay", delay);
		bundle.put("fire_aim", aim);
		if (spreadFrom != -1) {
			bundle.put("fire_source", spreadFrom);
			bundle.put("fire_id", sourceId);
		}
		if (aim != -1 || spreadFrom != -1) bundle.put("fire_cells", targets);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		Buff.detach(this, Burning.class);
		if (bundle.contains("fire_delay")) {
			delay = bundle.getInt("fire_delay");
			aim = bundle.getInt("fire_aim");
			spreadFrom = bundle.contains("fire_source") ? bundle.getInt("fire_source") : -1;
			if (spreadFrom != -1) sourceId = bundle.getInt("fire_id");
			if (aim != -1 || spreadFrom != -1) targets = bundle.getIntArray("fire_cells");
		} else if (HT == 100) {
			// 旧档按剩余生命比例换算，移除旧版自带的定命。
			HT = 50;
			HP = (HP + 1) / 2;
			Buff.detach(this, Doom.class);
		}
	}
}
