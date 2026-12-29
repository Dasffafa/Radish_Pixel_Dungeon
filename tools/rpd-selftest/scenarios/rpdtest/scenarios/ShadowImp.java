package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.ShadowDancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShadowDecoy;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.Arena.c;

public class ShadowImp implements Scenario {
	public String describe() { return "恶魔之力·影舞者的突袭留影和连续闪避"; }

	private static int shadows() {
		int n = 0;
		for (Mob m : Dungeon.level.mobs) if (m instanceof ShadowDecoy) n++;
		return n;
	}

	private static void back(Hero hero) {
		hero.move(c(10, 10), false);
		hero.sprite.place(hero.pos);
		Dungeon.observe();
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.ROGUE);
		Rat first = Arena.dummy(h, c(12, 10));
		h.world("获得恶魔之力", () -> {
			Hero hero = Dungeon.hero;
			hero.lvl = 30;
			hero.subClass = HeroSubClasses.SHADOW_DANCER;
			hero.powerOfImp = true;
			Talent.initSubclassTalents(hero);
			Talent.initT4Talents(hero);
			h.check(hero.talents.get(3).size() == 4 && hero.talentPointsAvailable(4) == 12
					&& hero.talents.get(3).containsKey(Talent.LINGERING_SHADOW)
					&& hero.talents.get(3).containsKey(Talent.SECOND_STEP), "四个不同天赋，共可投入12点");
			ShadowDancer.dashTo(hero, c(13, 10));
			h.check(hero.pos == c(13, 10) && shadows() == 0, "未点留影时穿过也不生成残影");
			back(hero);
			ShadowDancer.onDodged(hero);
			hero.defenseProc(first, 1);
			h.check(hero.buff(ShadowDancer.ShadowDodgeCounter.class).count == 0, "未点余步时受击清零");
			hero.talents.get(3).put(Talent.LINGERING_SHADOW, 4);
			ShadowDancer.dashTo(hero, c(10, 12));
			h.check(hero.pos == c(10, 12) && shadows() == 0, "空突袭无残影");
			back(hero);
		});
		h.setTerrain(c(13, 10), Terrain.WALL);
		h.world("墙前击中但没有穿过", () -> {
			int hp = first.HP;
			ShadowDancer.dashTo(Dungeon.hero, c(14, 10));
			h.check(first.HP < hp && Dungeon.hero.pos == c(11, 10) && shadows() == 0, "贴墙仍受伤，停在身前不留影");
			back(Dungeon.hero);
		});
		h.setTerrain(c(13, 10), Terrain.EMPTY);
		Rat second = Arena.dummy(h, c(15, 10));
		Rat near = Arena.dummy(h, c(10, 8));
		Rat distant = Arena.dummy(h, c(4, 10));
		Rat blocked = Arena.dummy(h, c(10, 13));
		Necromancer caster = h.spawn(new Necromancer(), c(9, 8));
		Necromancer.NecroSkeleton skeleton = h.spawn(new Necromancer.NecroSkeleton(), c(10, 14));
		Scorpio scorpio = h.spawn(new Scorpio(), c(7, 10));
		Rat boss = h.spawn(new Rat() {{ properties.add(Char.Property.BOSS); }}, c(8, 9));
		h.setTerrain(c(10, 11), Terrain.WALL);
		h.world("一串突袭", () -> {
			Hero hero = Dungeon.hero;
			scorpio.aggro(hero);
			Level.set(c(8, 10), Terrain.DOOR);
			scorpio.fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(scorpio, scorpio.fieldOfView);
			Level.set(c(8, 10), Terrain.OPEN_DOOR);
			h.require(!scorpio.fieldOfView[hero.pos] && Dungeon.level.canSeeNow(scorpio, hero.pos), "开门后蝎子的旧视野尚未更新");
			Reflect.set(caster, "mySkeleton", skeleton);
			caster.aggro(hero);
			h.require(skeleton.isTargeting(hero), "亡灵法师原本会指挥骷髅追击");
			for (Rat r : new Rat[]{near, distant, blocked, boss}) {
				r.state = r.HUNTING;
				r.aggro(hero);
			}
			hero.talents.get(2).put(Talent.SHADOW_RUSH, 2);
			ShadowDancer.dashTo(hero, c(13, 10));
			Char image = Actor.findChar(c(10, 10));
			h.require(image instanceof ShadowDecoy && shadows() == 1 && hero.pos > c(15, 10)
					&& second.HP < second.HT, "连穿两人仅最初的起点留影");
			h.check(near.isTargeting(image) && blocked.isTargeting(hero) && distant.isTargeting(hero)
					&& boss.isTargeting(hero) && first.state == first.PASSIVE, "只吸引附近能看见起点的普通敌人");
			h.check(caster.isTargeting(image) && skeleton.isTargeting(hero), "法师看到残影也不让隔墙的骷髅强制换目标");
			h.check(scorpio.isTargeting(image), "刚开门能看见的蝎子转向残影");
			scorpio.destroy();
			Reflect.set(caster, "mySkeleton", null);
			caster.destroy();
			skeleton.destroy();
			ShadowDecoy.leave(first.pos, 4);
			h.check(Actor.findChar(first.pos) == first && image.isAlive(), "起点被占不覆盖角色和旧残影");
			ShadowDecoy.leave(c(11, 10), 2);
			Char replacement = Actor.findChar(c(11, 10));
			h.require(replacement instanceof ShadowDecoy && shadows() == 1 && !image.isAlive(), "新残影替换旧残影");
			int kills = Statistics.enemiesSlain;
			replacement.damage(new DamageInfo(1, DamageType.PHYSICAL, near, null, near));
			h.check(shadows() == 0 && Actor.findChar(c(11, 10)) == null && Statistics.enemiesSlain == kills,
					"残影受击立即消失，不记击杀");
			for (Rat r : new Rat[]{near, distant, blocked, boss}) r.destroy();
			back(hero);
		});
		h.world("余步保留和消耗", () -> {
			Hero hero = Dungeon.hero;
			ShadowDancer.ShadowDodgeCounter counter = hero.buff(ShadowDancer.ShadowDodgeCounter.class);
			int[] turns = {30, 20, 12, 8};
			for (int rank = 1; rank <= 4; rank++) {
				hero.talents.get(3).put(Talent.SECOND_STEP, rank);
				hero.defenseProc(first, 1);
				h.check(hero.buff(Talent.SecondStepCooldown.class) == null, "无进度不消耗余步 +" + rank);
				ShadowDancer.onDodged(hero);
				if (rank > 1) ShadowDancer.onDodged(hero);
				hero.defenseProc(first, 1);
				Talent.SecondStepCooldown cd = hero.buff(Talent.SecondStepCooldown.class);
				h.require(counter.count == 1 && cd != null && cd.cooldown() == turns[rank - 1], "保留一次并进入冷却 +" + rank);
				if (rank < 4) {
					hero.defenseProc(first, 1);
					h.check(counter.count == 0, "冷却期间再次被命中会清零");
					cd.detach();
				}
			}
			hero.talents.get(2).put(Talent.SHADOW_RUSH, 0);
			ShadowDancer.dashTo(hero, c(13, 10));
			h.require(Actor.findChar(c(10, 10)) instanceof ShadowDecoy, "独立的一次突袭也能留影");
		});
		h.rest(1);
		h.saveAndReload();
		h.world("恢复余步和残影", () -> {
			Hero hero = Dungeon.hero;
			Char image = Actor.findChar(c(10, 10));
			h.require(image instanceof ShadowDecoy && image.cooldown() == 3, "读档保留残影位置和剩余时长");
			h.check(hero.buff(Talent.SecondStepCooldown.class).cooldown() == 7, "余步冷却继续倒数");
			ShadowDancer.onDodged(hero);
			ShadowDancer.onDodged(hero);
			h.check(hero.buff(ShadowDancer.ShadowVeil.class) != null
					&& hero.buff(ShadowDancer.ShadowDodgeCounter.class).count == 0, "读档后再闪两次隐身，进度清零");
		});
		h.rest(2);
		h.check(h.get(() -> shadows() == 1), "三回合后残影尚在");
		h.rest(1);
		h.check(h.get(() -> shadows() == 0 && Actor.findChar(c(10, 10)) == null), "残影到期消散，不堵路");
	}
}
