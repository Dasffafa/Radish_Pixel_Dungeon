package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public abstract class RegionBoss extends Mob {

	private boolean engaged;
	private boolean finished;

	{
		properties.add(Property.BOSS);
	}

	protected boolean shouldShowBossBar() {
		return true;
	}

	protected void engage() {
		if (engaged || !isAlive()) return;
		engaged = true;
		if (shouldShowBossBar()) BossHealthBar.assignBoss(this);
		if (!Dungeon.level.locked) Dungeon.level.seal();
		announce();
	}

	protected void announce() {
		yell(Messages.get(this, "notice"));
		for (Char ally : Actor.chars()) {
			if (ally instanceof DriedRose.GhostHero) ((DriedRose.GhostHero) ally).sayBoss();
		}
	}

	@Override
	public void notice() {
		super.notice();
		engage();
	}

	@Override
	public void damage(DamageInfo info) {
		engage();
		int before = HP;
		super.damage(info);
		if (HP <= 0 || before <= HP) return;
		LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
		if (lock != null) {
			lock.addTime((before - HP) * (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 1f : 1.5f));
		}
		if (before * 2 > HT && HP * 2 <= HT) BossHealthBar.bleed(this, true);
	}

	public abstract String[] baseStats();

	public int baseEvasion() {
		return defenseSkill;
	}

	protected abstract int region();
	protected abstract void finishFight();

	@Override
	public void die(Object cause) {
		if (finished) return;
		finished = true;
		super.die(cause);
		GameScene.bossSlain();
		finishFight();
		Dungeon.level.unseal();
		Badges.validateBossSlain();
		if (Statistics.qualifiedForBossChallengeBadge) Badges.validateBossChallengeCompleted();
		Statistics.bossScores[region()] += (region() + 1) * 1000;
		if (region() >= 2) {
			LloydsBeacon beacon = Dungeon.hero.belongings.getItem(LloydsBeacon.class);
			if (beacon != null) beacon.upgrade();
		}
		yell(Messages.get(this, "defeated"));
	}

	// 龙窟里的首领可能紧贴岩壁阵亡，有限候选可以避免没有相邻落点时一直重试。
	protected void scatterParts() {
		scatterParts(false);
	}

	protected void scatterParts(boolean atFeet) {
		ArrayList<Integer> cells = new ArrayList<>();
		int w = Dungeon.level.width();
		for (int y = -1; y <= 1; y++) {
			for (int x = -1; x <= 1; x++) {
				int cell = pos + x + w * y;
				if (!atFeet && cell != pos && Dungeon.level.insideMap(cell) && Dungeon.level.passable[cell]) cells.add(cell);
			}
		}
		int count = Random.chances(new float[]{0, 0, 6, 3, 1});
		for (int i = 0; i < count; i++) {
			int dest = cells.isEmpty() ? pos : Random.element(cells);
			Item item = region() == 0 ? new GooBlob() : new MetalShard();
			Dungeon.level.drop(item, dest).sprite.drop(pos);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("boss_engaged", engaged);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		engaged = bundle.getBoolean("boss_engaged");
		if (engaged && HP > 0 && shouldShowBossBar()) {
			BossHealthBar.assignBoss(this);
			BossHealthBar.bleed(this, HP * 2 <= HT);
		}
	}
}
