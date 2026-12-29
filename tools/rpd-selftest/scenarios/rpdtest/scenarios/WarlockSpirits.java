package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CorruptSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CorruptSpirit.CorruptSpiritDebuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.HashSet;

public class WarlockSpirits implements Scenario {
	public String describe() {
		return "腐化怨灵在角落入场，死亡削弱敌人的命中和闪避，叠加及读档";
	}

	public static class Corner extends TestArenaLevel {
		@Override
		protected boolean build() {
			super.build();
			int start = width()/2 + height()/2 * width();
			for (int y = -4; y <= 1; y++) {
				for (int x = -1; x <= 4; x++) {
					if (x == -1 || y == 1 || x == 4 || y == -4 || (x == 1 && y == -1)) {
						map[start + y*width() + x] = Terrain.WALL;
					}
				}
			}
			return true;
		}
	}

	private ArrayList<CorruptSpirit> spirits() {
		ArrayList<CorruptSpirit> result = new ArrayList<>();
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof CorruptSpirit) result.add((CorruptSpirit)mob);
		}
		return result;
	}

	private void arrival(H h, int count) {
		HashSet<Integer> occupied = new HashSet<>();
		occupied.add(Dungeon.hero.pos);
		ArrayList<CorruptSpirit> spirits = spirits();
		h.check(spirits.size() == count, "应有 " + count + " 只，实际 " + spirits.size());
		for (CorruptSpirit s : spirits) {
			h.check(s.state != s.SLEEPING && s.alignment == Char.Alignment.ALLY, "怨灵清醒且友好 " + s.pos);
			h.check(occupied.add(s.pos) && Dungeon.level.passable[s.pos] && !Dungeon.level.solid[s.pos]
					&& Actor.findChar(s.pos) == s && Dungeon.level.distance(s.pos, Dungeon.hero.pos) <= 2,
					"留在入口附近，不与占格角色重叠 " + s.pos);
		}
	}

	private void stats(H h, int cell, int loss) {
		Mob enemy = Dungeon.level.findMob(cell);
		CorruptSpiritDebuff mark = enemy.buff(CorruptSpiritDebuff.class);
		h.check(mark != null && mark.getAmount() == loss, "减值累计应为 " + loss + "，实际 " + (mark == null ? "-" : mark.getAmount()));
		HitCheckEvent attack = new HitCheckEvent(enemy, Dungeon.hero, false, null, null, 18, 21);
		EventManager.emit(attack);
		h.check(attack.getAccuracy() == 18 - loss && attack.getEvasion() == 21, "敌方攻击只扣精准，实际 " + attack.getAccuracy());
		HitCheckEvent defense = new HitCheckEvent(Dungeon.hero, enemy, true, null, null, 18, 21);
		EventManager.emit(defense);
		h.check(defense.getAccuracy() == 18 && defense.getEvasion() == 21 - loss, "对敌法术只扣目标闪避，实际 " + defense.getEvasion());
		for (CorruptSpirit other : spirits()) {
			h.check(other.buff(CorruptSpiritDebuff.class) == null, "未波及存活的友方");
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		h.world("四级腐化怨灵", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.WARLOCK;
			Talent.initSubclassTalents(hero);
			hero.powerOfImp = true;
			Talent.initT4Talents(hero);
			hero.talents.get(3).put(Talent.CORRUPT_SPIRIT, 4);
		});
		h.gotoLevel(2, Corner.class);
		h.world("两个空位的入口", () -> arrival(h, 3));
		h.screenshot("corner");
		h.gotoLevel(3, TestArenaLevel.class);
		h.world("开阔入口", () -> arrival(h, 3));
		int cell = Arena.c(15, 10);
		h.fillTerrain(16, 1, 16, 19, Terrain.WALL);
		int hidden = Arena.c(18, 10);
		Rat sleeper = h.spawn(new Rat(), hidden);
		Rat rat = Arena.dummy(h, cell);
		h.world("两只怨灵依次战死", () -> {
			h.require(rat.alignment == Char.Alignment.ENEMY && spirits().size() == 3, "三只怨灵和一个敌人");
			spirits().get(0).die(rat);
			stats(h, cell, 3);
			h.require(sleeper.state == sleeper.SLEEPING && !Dungeon.level.heroFOV[hidden], "墙后的老鼠仍在睡觉");
			sleeper.state.act(false, false);
			h.check(sleeper.state == sleeper.SLEEPING && sleeper.buff(CorruptSpiritDebuff.class).getAmount() == 3,
					"怨灵削弱隔墙的睡怪但不惊醒它");
			spirits().get(0).die(rat);
			stats(h, cell, 6);
		});
		h.saveAndReload();
		h.world("重载后再战死一只", () -> {
			arrival(h, 1);
			stats(h, cell, 6);
			Mob enemy = Dungeon.level.findMob(cell);
			spirits().get(0).die(enemy);
			stats(h, cell, 9);
			Mob hiddenRat = Dungeon.level.findMob(hidden);
			hiddenRat.state = hiddenRat.SLEEPING;
			hiddenRat.state.act(false, false);
			h.check(hiddenRat.state == hiddenRat.SLEEPING && hiddenRat.buff(CorruptSpiritDebuff.class).getAmount() == 9,
					"重载与叠加均不惊醒隔墙睡怪");
			HitCheckEvent both = new HitCheckEvent(enemy, enemy, false, null, null, 4, 5);
			EventManager.emit(both);
			h.check(both.getAccuracy() == 0 && both.getEvasion() == 0, "精准和闪避最低降到零");
			HitCheckEvent fixed = new HitCheckEvent(enemy, enemy, false, null, null, Char.INFINITE_ACCURACY, Char.INFINITE_EVASION);
			EventManager.emit(fixed);
			h.check(fixed.getAccuracy() == Char.INFINITE_ACCURACY && fixed.getEvasion() == Char.INFINITE_EVASION, "不改变必中必闪");
		});
	}
}
