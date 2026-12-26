package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Firebomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Flashbang;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.FrostBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.List;

public class PrimedBomb extends Mob implements IncomingDamageModifier {
	public enum Payload { FIRE, FROST, FLASH, REGROWTH }

	private Payload payload;
	private int fuse = 4;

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
		HP = HT = 100;
		defenseSkill = EXP = 0;
		maxLvl = -2;
		state = PASSIVE;
		properties.add(Property.INORGANIC);
		properties.add(Property.STATIC);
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
	protected void collectDamageModifiers(List<IncomingDamageModifier> modifiers) {
		super.collectDamageModifiers(modifiers);
		modifiers.add(this);
	}

	@Override
	public float finalMultiply(int damage, DamageInfo info) {
		// 只压低超过阈值的部分，避免更强的攻击反而打得更少。火焰另计。
		float factor = damage > 75 && !info.ignoresDamageLimits() ? (75 + (damage - 75) * 0.2f) / damage : 1f;
		return info.getType() == DamageType.FIRE || info.getType() == DamageType.BURNING_STATUS ? factor * 2 : factor;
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
		if (buff(Fuse.class) == null) Buff.affect(this, Fuse.class).start();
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
			if (!bomb.isActive() || --bomb.fuse <= 0) {
				detach();
				bomb.detonate();
			} else {
				if (bomb.sprite != null) bomb.sprite.idle();
				spend(TICK);
			}
			return true;
		}
	}

	public void detonate() {
		if (!isActive() || !Dungeon.level.mobs.contains(this)) return;
		fuse = 0;
		// 先离场再爆炸，否则连锁引爆会让同一枚炸弹再次吃到自己的伤害。
		banish();
		Bomb bomb;
		switch (payload) {
			case FIRE: bomb = new Firebomb(); break;
			case FROST: bomb = new FrostBomb(); break;
			case FLASH: bomb = new Flashbang(); break;
			default: new RegrowthBomb().explode(pos, false); return;
		}
		bomb.explode(pos);
	}

	@Override
	public String description() {
		String text = super.description() + "\n\n";
		if (payload != null) text += Messages.get(this, "glow_" + payload.name()) + "\n";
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
		if (bundle.contains("bomb_payload")) payload = bundle.getEnum("bomb_payload", Payload.class);
		if (bundle.contains("bomb_fuse")) fuse = bundle.getInt("bomb_fuse");
	}
}
