package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall.FeatherBuff;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.PointF;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Jealousy;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.TrollGround.*;

public class TrollChasm implements Scenario {
	public String describe() { return "巨魔神穿墙击退与本层坠落、羽落和战后修复"; }

	private static void onFloor(H h, TrollGodLevel a, String why) {
		int p = Dungeon.hero.pos;
		h.check(a == Dungeon.level && Dungeon.depth == 30 && p / a.width() >= a.fieldTop()
				&& a.passable[p] && !a.pit[p] && Actor.findChar(p) == Dungeon.hero, why);
	}

	public void run(H h) {
		TrollArena.start(h);
		h.placeHero(c(8,6));
		h.world("先撞墙，后推出", () -> {
			Statistics.spawnersAlive = 4;
			TrollArena.hold();
			TrollGodLevel a = TrollArena.arena();
			Buff.affect(Dungeon.hero, FeatherBuff.class, 20);
			cast(punch(6));
			h.check(gap(c(19,6)) && gap(c(18,6)) && Dungeon.hero.pos == c(17,6)
					&& Dungeon.hero.buff(FeatherBuff.class) != null, "首拳破墙，本次仍有边界");
			int before = Dungeon.hero.HP;
			cast(punch(6));
			onFloor(h, a, "第二拳推出后落回本层内场");
			h.check(Dungeon.hero.buff(FeatherBuff.class) == null && Dungeon.hero.buff(Bleeding.class) == null
					&& before - Dungeon.hero.HP > 0 && before - Dungeon.hero.HP < 80, "飞拳先伤害，羽落只免摔伤");
		});
		h.rest(1);
		h.frames(8);
		h.screenshot("return");
		h.saveAndReload();
		h.placeHero(c(17,6));
		h.world("羽落隔离额外一次摔伤", () -> Buff.affect(Dungeon.hero, FeatherBuff.class, 20));
		h.tryTap(c(18,6));
		h.frames(60);
		h.require(h.findWindow(WndOptions.class) != null, "主动入坑弹出跳跃确认");
		Jealousy counter = new Jealousy();
		Weapon weapon = h.get(() -> (Weapon) Dungeon.hero.belongings.weapon());
		Weapon.Enchantment original = weapon.enchantment;
		h.world("用嫉妒计时器观察英雄行动次数", () -> {
			weapon.enchantment = counter;
			Reflect.set(counter, "checkTimer", 100);
		});
		h.chooseOption(0);
		h.waitReady();
		h.frames(60);
		h.world("确认后不再输入，坠落动画应已完成", () -> {
			weapon.enchantment = original;
			int left = Reflect.get(counter, "checkTimer");
			h.check(left == 99, "确认仅触发一次英雄行动，嫉妒剩余 " + left);
			PointF p = Dungeon.hero.sprite.worldToCamera(Dungeon.hero.pos);
			onFloor(h, TrollArena.arena(), "确认后坠回本层");
			h.check(!Pushing.pushingExistsForChar(Dungeon.hero)
					&& Math.abs(Dungeon.hero.sprite.x - p.x) < 0.1f && Math.abs(Dungeon.hero.sprite.y - p.y) < 0.1f,
					"无需下一次输入，英雄精灵已落在新位置");
			h.check(Dungeon.hero.buff(FeatherBuff.class) == null && Dungeon.hero.buff(Bleeding.class) == null,
					"确认跳跃只结算一次羽落");
		});
		h.screenshot("jump-landed");
		h.world("普通入坑保持本场和原有坠落结算", () -> {
			TrollGodLevel a = TrollArena.arena();
			int before = Dungeon.hero.HP;
			Dungeon.hero.pos = c(18,6);
			a.occupyCell(Dungeon.hero);
			onFloor(h, a, "主动落坑不切层");
			h.check(a.locked && TrollArena.clock() != null && Dungeon.hero.HP < before
					&& Dungeon.hero.buff(Bleeding.class) != null && !Chasm.jumpConfirmed, "正常坠伤与流血保留，仍在战斗");
			Buff.detach(Dungeon.hero, Bleeding.class);
		});
		h.rest(1);
		h.placeHero(c(8,9));
		h.world("掌击后遗留的深渊", () -> {
			TrollGodLevel a = TrollArena.arena();
			Buff.affect(Dungeon.hero, FeatherBuff.class, 20);
			cast(slam(8,9));
			h.check(gap(c(8,9)) && Dungeon.hero.pos == c(8,12), "先击退三格再砸碎预告范围");
			h.check(Dungeon.hero.buff(FeatherBuff.class) == null && Dungeon.hero.buff(Bleeding.class) == null,
					"正常掌击仍结算一次摔伤");
			onFloor(h,a,"击退三格后仍在正常地板");
		});
		h.rest(1);
		h.placeHero(c(14,12));
		h.world("不能击退时只结算一次落地", () -> {
			TrollGodLevel a = TrollArena.arena();
			Dungeon.hero.rooted = true;
			Buff.affect(Dungeon.hero, FeatherBuff.class, 20);
			int hp = Dungeon.hero.HP;
			cast(slam(14,12));
			Dungeon.hero.rooted = false;
			onFloor(h, a, "脚下塌陷回到场地");
			h.check(Dungeon.hero.buff(FeatherBuff.class) == null && Dungeon.hero.buff(Bleeding.class) == null
					&& hp - Dungeon.hero.HP < 80, "同次掌击不重复结算摔伤");
		});
		h.rest(1);
		h.placeHero(c(2,15));
		Rat mob = Arena.dummy(h,c(7,6));
		h.world("怪物飞行与坠落", () -> {
			mob.flying = true;
			cast(punch(6));
			h.check(mob.isAlive(), "飞行目标不会掉入深渊");
			mob.flying = false;
			TrollArena.arena().part(0).HP -= 300;
			cast(punch(6));
			h.check(!mob.isAlive(), "地面怪被推入缺口后按正常坠落处理");
			h.check(TrollArena.arena().part(0).HP == TrollArena.arena().part(0).HT - 50,
					"飞拳推坑造成击杀照旧回复一次生命上限的一半");
		});
		Rat atWall = Arena.dummy(h,c(18,2));
		h.world("首拳直接打碎脚下地板", () -> {
			TrollGodLevel a = TrollArena.arena();
			a.part(0).HP = 900;
			cast(punch(3));
			h.check(!atWall.isAlive() && gap(c(18,2)), "本就在墙边的非飞行目标首拳即坠落");
			h.check(a.part(0).HP == 1150, "碎地造成的坠落也只算一次巨魔神击杀");
		});
		h.gotoLevel(30,TrollGodLevel.class);
		h.placeHero(c(3,8));
		h.world("战后修复与楼梯", () -> {
			TrollGodLevel a = TrollArena.arena();
			if (!a.locked) a.seal();
			TrollArena.hold();
			Statistics.spawnersAlive = 4;
			cast(slam(10,15));
			cast(slam(10,1));
			for (int slot : new int[]{1,2,0}) TrollBrood.hit(a.part(slot),2000);
			h.check(!a.locked && gap(c(9,15)) && a.map[a.entrance()] == Terrain.ENTRANCE
					&& a.map[a.exit()] == Terrain.EXIT, "胜利即开放楼梯，其他地板仍按时恢复");
		});
		h.saveAndReload();
		h.rest(30);
		h.check(h.get(() -> !gap(c(9,15)) && Dungeon.level.map[Dungeon.level.entrance()] == Terrain.ENTRANCE
				&& Dungeon.level.map[Dungeon.level.exit()] == Terrain.EXIT && TrollArena.clock() == null),
				"读档后恢复地板且不覆盖楼梯，不重启战斗");
	}
}
