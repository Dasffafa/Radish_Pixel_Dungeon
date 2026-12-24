package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class SewerCrocodile extends RegionBoss {

	{
		spriteClass = BossSprite.Crocodile.class;
		HP = HT = 120;
		defenseSkill = 8;
		EXP = 10;
		maxLvl = 15;
	}

	private static final int ROLL_DAMAGE = 30;
	private int lostHealth;
	private int rollStacks;
	private boolean rolling;

	private boolean inWater() {
		return Dungeon.level != null && Dungeon.level.mobs.contains(this) && Dungeon.level.water[pos];
	}

	@Override
	public String[] baseStats() {
		return inWater() ? new String[]{"3-9", "2-5", "12"} : new String[]{"2-8", "1-4", "12"};
	}

	@Override
	public float speed() {
		return super.speed() * (1f + (inWater() ? 0.25f : 0f) + 0.25f * rollStacks);
	}

	@Override
	public int attackSkill(Char target) {
		return 12;
	}

	@Override
	public int damageRoll() {
		return combatRoll(2, 8) + (inWater() ? 1 : 0);
	}

	@Override
	public int drRoll() {
		return super.drRoll() + combatRoll(1, 4) + (inWater() ? 1 : 0);
	}

	@Override
	public void damage(DamageInfo info) {
		int before = HP;
		super.damage(info);
		if (!isAlive() || HP >= before) return;
		lostHealth += before - HP;
		if (lostHealth >= ROLL_DAMAGE) {
			rollStacks += lostHealth / ROLL_DAMAGE;
			lostHealth %= ROLL_DAMAGE;
			if (sprite != null && sprite.visible) GLog.w(Messages.get(this, "frenzy", rollStacks));
		}
	}

	public boolean readyToRoll() {
		return rollStacks > 0;
	}

	@Override
	public String description() {
		String text = super.description();
		return readyToRoll() ? text + "\n\n" + Messages.get(this, "ready", rollStacks, 2 * rollStacks) : text;
	}

	@Override
	public boolean attack(Char victim, float dmgMulti, float dmgBonus, float accMulti) {
		// 击杀提示在命中结算之后才读取，保留本次攻击的类型。
		rolling = readyToRoll();
		try {
			return super.attack(victim, dmgMulti, dmgBonus, accMulti);
		} finally {
			rolling = false;
		}
	}

	@Override
	public int attackProc(Char victim, int damage) {
		if (rolling && readyToRoll()) {
			int strength = 2 * rollStacks;
			rollStacks = 0;
			Bleeding bleed = Buff.affect(victim, Bleeding.class);
			if (bleed != null) bleed.inflict(bleed.level() + strength, SewerCrocodile.class, this);
			if (victim == Dungeon.hero) Statistics.qualifiedForBossChallengeBadge = false;
		}
		return super.attackProc(victim, damage);
	}

	@Override
	protected String heroKilledMessage() {
		return rolling ? Messages.get(this, "roll_kill") : super.heroKilledMessage();
	}

	@Override
	protected int region() {
		return 0;
	}

	@Override
	protected void finishFight() {
		Dungeon.level.drop(new SkeletonKey(Dungeon.depth), pos).sprite.drop();
		scatterParts();
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("roll_stacks", rollStacks);
		bundle.put("roll_progress", lostHealth);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		// 旧档只记半血狂暴，按已失生命补算一次，之后只读剩余层数和进度。
		int lost = Math.max(0, HT - HP);
		rollStacks = bundle.contains("roll_stacks") ? bundle.getInt("roll_stacks") : lost / ROLL_DAMAGE;
		lostHealth = bundle.contains("roll_progress") ? bundle.getInt("roll_progress") : lost % ROLL_DAMAGE;
	}
}
