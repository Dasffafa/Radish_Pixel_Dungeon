package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileTears implements Scenario {

	public String describe() { return "跨血线或一次实损十八点触发恐惧，每次恐惧后下一次受伤使用一次水爆"; }

	private boolean afraid(SewerCrocodile boss) {
		return boss.buff(Terror.class) != null;
	}

	private void injure(SewerCrocodile boss, int damage) {
		boss.damage(DamageInfo.trueDamage(damage));
	}

	public void run(H h) {
		int step = pool(h);
		SewerCrocodile initial = h.get(() -> find(SewerCrocodile.class));
		int start = initial.pos;
		int w = h.get(() -> Dungeon.level.width());
		h.world("分别受到两次小伤，停在九十血", () -> {
			initial.state = initial.PASSIVE;
			injure(initial, 17);
			injure(initial, 1);
		});
		advance(h, 1);
		h.check(h.get(() -> initial.HP == 90 && !afraid(initial)), "恰好九十点与分次受伤不触发");
		h.world("越过九十血线", () -> {
			injure(initial, 1);
			h.check(afraid(initial) && initial.brief(initial.buff(Terror.class)), "受击立即短暂恐惧");
		});
		h.saveAndReload();
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		h.require(h.get(() -> afraid(boss) && boss.brief(boss.buff(Terror.class))), "读档保留主动恐惧及禁用期");
		h.screenshot("afraid");
		int door = start + w;
		h.world("恐惧时再受伤", () -> {
			Level.set(door, Terrain.DOOR);
			Level.set(start - w, Terrain.LOCKED_DOOR);
			injure(boss, 1);
			h.check(!afraid(boss) && Reflect.<Boolean>get(boss, "tears"), "恐惧被打消也会记住水爆");
		});
		Rat target = Arena.dummy(h, start + step);
		h.world("准备近身目标", () -> boss.aggro(target));
		advance(h, 1);
		h.frames(20);
		h.world("泪水落地", () -> {
			h.check(boss.pos == start && boss.HP == 88 && !hidden(), "自己不移动不受伤");
			h.check(Dungeon.level.water[start], "水爆中心铺水");
			h.check(Dungeon.level.water[door], "水爆扩过普通门");
			h.check(Dungeon.level.map[start-w] == Terrain.LOCKED_DOOR, "不会冲开上锁的门");
			h.check(target.pos != start + step, "邻近目标被击退");
			h.check(!Reflect.<Boolean>get(boss, "tears") && !Reflect.<Boolean>get(boss, "crying"), "只施放一次并退出动作");
			boss.state = boss.PASSIVE;
			injure(boss, 18);
		});
		h.screenshot("tears");
		advance(h, 1);
		h.check(h.get(() -> !afraid(boss) && boss.HP == 70), "禁用期内恰好十八点不再恐惧");
		h.world("外来恐惧", () -> {
			Buff.detach(boss, Terror.class);
			Buff.affect(boss, Terror.class, 20).object = Dungeon.hero.id();
			injure(boss, 1);
			h.check(Reflect.<Boolean>get(boss, "tears"), "外来恐惧也能触发");
		});
		h.saveAndReload();
		SewerCrocodile current = h.get(() -> find(SewerCrocodile.class));
		h.require(h.get(() -> Reflect.<Boolean>get(current, "tears")), "待施放的水爆能保存");
		advance(h, 1);
		h.world("补齐其余两条血线", () -> {
			h.check(!Reflect.<Boolean>get(current, "tears") && current.pos == start, "即使仍恐惧也优先施放水爆");
			h.require(afraid(current), "较长的恐惧尚未消失");
			injure(current, 1);
			h.check(!Reflect.<Boolean>get(current, "tears"), "同一次恐惧只能哭一次");
			Buff.detach(current, Terror.class);
			current.state = current.PASSIVE;
			injure(current, 9);
		});
		h.check(h.get(() -> current.HP == 59 && !afraid(current)), "禁用期内跨过六十血也不触发");
		advance(h, 1);
		h.world("第四回合", () -> {
			injure(current, 18);
			h.check(!afraid(current), "第四回合仍处于禁用期");
		});
		advance(h, 1);
		h.world("第五回合跨过三十并受重击", () -> {
			for (int i = -1; i <= 1; i++) Level.set(start - step + i*w, Terrain.EMPTY);
			current.aggro(Dungeon.hero);
			injure(current, 18);
			h.check(current.HP == 23 && current.buffs(Terror.class).size() == 1, "重击与血线同时满足只有一次恐惧");
		});
		advance(h, 1);
		h.check(h.get(() -> afraid(current) && current.brief(current.buff(Terror.class))), "英雄下次行动仍能看到短暂恐惧");
		int fled = current.pos;
		h.check(h.get(() -> Dungeon.level.adjacent(start, fled)
				&& Dungeon.level.distance(fled, Dungeon.hero.pos) > Dungeon.level.distance(start, Dungeon.hero.pos)),
				"主动恐惧确实后退一格");
		advance(h, 1);
		h.check(h.get(() -> !afraid(current) && !Reflect.<Boolean>get(current, "tears")
				&& Dungeon.level.distance(current.pos, Dungeon.hero.pos) < Dungeon.level.distance(fled, Dungeon.hero.pos)),
				"恐惧只逃一步，随后不再远离英雄");
		h.world("保持原位等三回合", () -> current.state = current.PASSIVE);
		advance(h, 3);
		h.saveAndReload();
		h.world("恐惧结束后仍有一次机会", () -> {
			SewerCrocodile saved = find(SewerCrocodile.class);
			injure(saved, 1);
			h.check(Reflect.<Boolean>get(saved, "tears"), "等到恐惧消失再读档，仍会哭");
		});
		advance(h, 1);
		h.world("只结算一次", () -> {
			SewerCrocodile saved = find(SewerCrocodile.class);
			injure(saved, 1);
			h.check(!Reflect.<Boolean>get(saved, "tears"), "没有新恐惧就不能再哭");
		});
	}
}
