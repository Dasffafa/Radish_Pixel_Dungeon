package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Firebomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Flashbang;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.FrostBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.List;

public class PrimedBomb extends Mob implements IncomingDamageModifier {
	public enum Payload {
		FIRE(Firebomb.class, Firebloom.Seed.class),
		FROST(FrostBomb.class, Icecap.Seed.class),
		FLASH(Flashbang.class, Blindweed.Seed.class),
		REGROWTH(RegrowthBomb.class, Sungrass.Seed.class);

		final Class<? extends Bomb> bomb;
		final Class<? extends Plant.Seed> seed;

		Payload(Class<? extends Bomb> bomb, Class<? extends Plant.Seed> seed) {
			this.bomb = bomb;
			this.seed = seed;
		}
	}

	private static final int HEALTH = 35;
	private static final int FULL_FUSE = 4;
	private Payload payload;
	private int fuse = FULL_FUSE;

	public PrimedBomb() {}

	PrimedBomb(int cell, Payload payload) {
		this.pos = cell;
		this.payload = payload;
	}

	static Payload rollPayload() {
		return Random.element(Payload.values());
	}

	public Payload payload() {
		return payload;
	}

	{
		spriteClass = BossSprite.Bomb.class;
		HP = HT = HEALTH;
		defenseSkill = EXP = 0;
		maxLvl = -2;
		state = PASSIVE;
		properties.add(Property.INORGANIC);
		properties.add(Property.STATIC);
	}

	@Override
	public boolean isImmune(Class effect) {
		// 只豁免静止属性自带的两项抗性。冻结中的目标依然不能再被冻伤。
		if (effect == Chill.class || effect == Frost.class) {
			for (Buff buff : buffs()) if (buff.immunities().contains(effect)) return true;
			return false;
		}
		return super.isImmune(effect);
	}

	@Override
	public boolean add(Buff effect) {
		if (!super.add(effect)) return false;
		if (effect instanceof Frost && fuse > 0) {
			fuse = FULL_FUSE;
			if (sprite != null) sprite.idle();
		}
		return true;
	}

	@Override
	public CharSprite sprite() {
		// 详情和图鉴只取独立的头像，不会走场上精灵的 link。
		CharSprite image = super.sprite();
		if (image instanceof BossSprite.Bomb) image.linkVisuals(this);
		return image;
	}

	public int remaining() {
		return fuse;
	}

	@Override
	public boolean isAlive() {
		// 死亡标记仍能增伤，但不能让已被击破的炸弹继续倒计时。
		return HP > 0;
	}

	@Override
	protected void collectDamageModifiers(List<IncomingDamageModifier> modifiers) {
		super.collectDamageModifiers(modifiers);
		modifiers.add(this);
	}

	@Override
	public float finalMultiply(int damage, DamageInfo info) {
		return info.getType() == DamageType.FIRE || info.getType() == DamageType.BURNING_STATUS ? 2f : 1f;
	}

	@Override
	public void beckon(int cell) {
		// 狂怒卷轴会先呼唤再施加狂乱，静止属性只免疫后者。
	}

	@Override
	protected void onAdd() {
		super.onAdd();
		// 空中的炸弹已有炉色。直接入场及旧档缺失时才补抽，图鉴不消耗随机数。
		if (payload == null) {
			payload = rollPayload();
			if (sprite != null) sprite.idle();
		}
		Fuse timer = buff(Fuse.class);
		if (timer == null) {
			timer = Buff.affect(this, Fuse.class);
			timer.start();
		}
		if (HP == 0 && deathMarked) timer.timeToNow();
	}

	private boolean frozen() {
		return buff(Frost.class) != null || buff(Chill.class) != null;
	}

	boolean dueAt(float tick) {
		Fuse timer = buff(Fuse.class);
		return fuse == 1 && timer != null && timer.time == tick && isActive() && !frozen();
	}

	public static class Fuse extends Buff {
		static final int PRIORITY = MOB_PRIO - 1;

		{
			actPriority = PRIORITY;
		}

		private void start() {
			spend(TICK);
		}

		@Override
		public boolean act() {
			PrimedBomb bomb = (PrimedBomb) target;
			// 旧档可能正好保留了被死亡标记维持的零血炸弹。
			if (bomb.HP == 0 && bomb.deathMarked) {
				detach();
				bomb.die(this);
			} else if (bomb.isActive() && bomb.frozen()) {
				spend(TICK);
			} else if (!bomb.isActive()) {
				detach();
			} else if (bomb.fuse <= 1) {
				// 同刻到期的引信先一起离场，避免先炸的冰弹重置其余引信。
				List<PrimedBomb> due = new ArrayList<>();
				due.add(bomb);
				for (Mob mob : Dungeon.level.mobs) {
					if (mob != bomb && mob instanceof PrimedBomb && ((PrimedBomb) mob).dueAt(time)) {
						due.add((PrimedBomb) mob);
					}
				}
				if (due.size() == 1) {
					bomb.fuse = 0;
					bomb.detonate();
				} else {
					for (PrimedBomb other : due) other.leave();
					for (PrimedBomb other : due) other.explode();
				}
			} else {
				bomb.fuse--;
				if (bomb.sprite != null) bomb.sprite.idle();
				spend(TICK);
			}
			return true;
		}
	}

	public void detonate() {
		if (!isActive() || !Dungeon.level.mobs.contains(this)) return;
		leave();
		explode();
	}

	private void leave() {
		fuse = 0;
		// 先离场再爆炸，否则连锁引爆会让同一枚炸弹再次吃到自己的伤害。
		banish();
	}

	@Override
	public void die(Object cause) {
		if (banished || fuse <= 0) return;
		fuse = 0;
		super.die(cause);
		// 只有冰杖直接施法击破才拆除。冰冻、冰霜爆炸与法杖近战不算。
		if (cause instanceof WandOfFrost && lastDamageType == DamageType.FROST) {
			for (Mob mob : Dungeon.level.mobs) {
				if (mob instanceof DwarfMech && mob.isActive()) {
					((DwarfMech)mob).salvage(this);
					break;
				}
			}
		} else if (cause != Chasm.class) {
			explode();
		}
	}

	private void explode() {
		Bomb bomb = Reflection.newInstance(payload.bomb);
		bomb.fromPrimedBomb = true;
		if (bomb instanceof RegrowthBomb) ((RegrowthBomb)bomb).explode(pos, false);
		else bomb.explode(pos);
	}

	@Override
	public String journalDesc() {
		return super.description();
	}

	@Override
	public String description() {
		String text = super.description() + "\n\n";
		if (payload != null) text += Messages.get(this, "glow_" + payload.name()) + "\n\n";
		return text + Messages.get(this, fuse == 1 ? "last_turn" : "fuse", fuse);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("bomb_fuse", fuse);
		bundle.put("bomb_payload", payload);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		// 旧档中的炸弹保留剩余生命比例和原引信。已生成的投射物同样会经过这里。
		if (HT == 100) {
			HP = (int) Math.ceil(HP * HEALTH / 100f);
			HT = HEALTH;
		}
		if (bundle.contains("bomb_payload")) payload = bundle.getEnum("bomb_payload", Payload.class);
		if (bundle.contains("bomb_fuse")) fuse = bundle.getInt("bomb_fuse");
	}
}
