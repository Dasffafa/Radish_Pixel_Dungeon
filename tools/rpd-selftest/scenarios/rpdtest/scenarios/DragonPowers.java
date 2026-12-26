package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DragonBreath;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap;
import com.watabou.utils.Random;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonPowers implements Scenario {
	public String describe() { return "巨龙的苏醒击退、石雨、飞石、吐息灭火、龙核护盾与突进"; }

	private static CaveDragon dragon() { return find(CaveDragon.class); }

	static void prime(H h, String skill, int phase) {
		h.world("指定蓄力 " + skill, () -> {
			CaveDragon d = dragon();
			Reflect.set(d, "phase", phase);
			// 定向测试指定技能，不让上一个阶段的首次追击消耗准备动作。自然追击另见 DragonRush。
			Reflect.set(d, "pursue", false);
			Buff.detach(d, CaveDragon.Recovery.class);
			Reflect.call(d, "interruptSkill", new Class[0]);
			Random.pushGenerator(31415);
			try {
				for (int i=0; i<32 && !skill.equals(pending(d)); i++) {
					Reflect.call(d, "prepare", new Class[]{Char.class}, Dungeon.hero);
				}
			} finally {
				Random.popGenerator();
			}
			h.require(skill.equals(pending(d)), "已准备 " + skill + "，实际 " + pending(d));
		});
		h.frames(5);
	}

	private static int count(String field) {
		return ((int[]) Reflect.get(dragon(), field)).length;
	}

	private static void removeCore(int n) {
		for (int i = 0; i < n; i++) find(DragonCore.class).banish();
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "DRAGONSKL");
		h.setHeroHP(1000,1000);
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		int c = h.get(() -> dragon().pos);
		int w = h.get(() -> Dungeon.level.width());
		h.fillTerrain(c % w - 6, c / w - 6, c % w + 6, c / w + 6, Terrain.EMPTY);
		h.world("隔离布甲的随机减伤", () -> Dungeon.hero.belongings.armor = null);
		move(h, c+1);
		advance(h, 1);
		advance(h, 2);
		h.check(h.get(() -> Dungeon.hero.HP <= 985 && Dungeon.hero.HP >= 975 && Dungeon.hero.pos == c+4), "苏醒物伤和三格击退 " + h.get(() -> Dungeon.hero.HP+"/"+(Dungeon.hero.pos-c)));
		h.world("隔离回复和护盾", () -> {
			CaveDragon d = dragon();
			d.HP -= 80;
			Buff.prolong(d,CaveDragon.Stunned.class,10);
		});
		advance(h, 4);
		h.saveAndReload();
		advance(h, 3);
		h.check(h.get(() -> dragon().shielding() == 30 && dragon().HP == 400), "八核满十回合获得30点护盾，实测 " + h.get(() -> dragon().shielding()));
		advance(h, 2);
		h.check(h.get(() -> dragon().shielding() == 28), "两回合后按奥术护盾规则衰减两点");
		h.world("拆掉首枚龙核", () -> {
			Buff.detach(dragon(),CaveDragon.Stunned.class);
			Buff.detach(dragon(),Barrier.class);
			removeCore(1);
		});
		move(h, c+2);
		for (int i = 0; i < 4; i++) {
			prime(h,"METEORS",i);
			int n = new int[]{3,5,8,8}[i];
			h.check(h.get(() -> count("points") == n && count("area") >= 25), "陨石数量 " + n + " 与五核强化");
			prime(h,"ROCKS",i);
			int m = Math.min(i+1,3)*5;
			h.check(h.get(() -> count("points") == m && count("area") == m), "落石数量 " + m);
		}
		prime(h,"METEORS",0);
		h.world("验证蓄力增伤", () -> {
			DamageInfo info = DamageInfo.of(10, DamageType.TRUE, Dungeon.hero, Dungeon.hero).addFinalAddModifier(5, "bonus");
			dragon().damage(info);
			h.check(dragon().HP == 370 && info.getDamage() == 15, "含最终加数的承伤翻倍，原出伤包不变");
		});
		advance(h, 1);
		h.saveAndReload();
		h.frames(20);
		h.screenshot("meteors");
		h.check(h.get(() -> marks() > 0 && count("points") == 3), "蓄力中读档保留预警及落点");
		advance(h,2);
		h.check(h.get(() -> pending(dragon()).equals("null") && Dungeon.hero.buff(Burning.class) != null
				&& marks() == 0), "陨石雨点燃且移除预警");
		h.detach(Dungeon.hero, Burning.class);
		prime(h,"ROCKS",0);
		h.world("落石蓄力增伤", () -> {
			int hp=dragon().HP;
			hit(dragon(),5);
			h.check(dragon().HP == hp-10,"落石雨蓄力受到双倍伤害");
		});
		advance(h,3);
		h.check(h.get(() -> Dungeon.hero.buff(Paralysis.class) != null || h.gameLogContains("麻痹")), "落石施加麻痹");
		h.detach(Dungeon.hero, Paralysis.class);
		move(h,c+2);
		prime(h,"BREATH",0);
		advance(h,3);
		h.check(h.get(() -> Blob.volumeAt(c+2,DragonBreath.class) > 0 && Dungeon.hero.buff(Burning.class) != null), "吐息点燃落点");
		h.screenshot("fire-cloud");
		h.world("用水爆所用的间歇泉覆盖吐息", () -> {
			GeyserTrap trap = new GeyserTrap();
			trap.pos = c+2;
			trap.activate();
			h.check(Dungeon.level.water[c+2] && Blob.volumeAt(c+2,DragonBreath.class) == 0, "水覆盖后立即清除火云");
		});
		advance(h, 1);
		h.check(h.get(() -> Blob.volumeAt(c+2, DragonBreath.class)==0), "相邻火云不渗入水格");
		h.world("清理火云", () -> Dungeon.level.blobs.get(DragonBreath.class).fullyClear());
		move(h,c+2*w);
		for (int offset : new int[]{3*w,w*2+1,w*2-1}) h.setTerrain(c+offset,Terrain.MINE_BOULDER);
		prime(h,"THROW",2);
		h.check(h.get(() -> count("points")==3), "三枚飞石");
		int[] rocks = h.get(() -> Reflect.get(dragon(),"points"));
		advance(h,1);
		h.world("飞石实物与混乱", () -> {
			for (int rock:rocks) h.check(Dungeon.level.map[rock] != Terrain.MINE_BOULDER,"飞石已从地图移除");
			h.check(Dungeon.hero.buff(Blindness.class) != null && Dungeon.hero.buff(Vertigo.class) != null, "三核以上黑暗、混乱");
			removeCore(7);
			Buff.detach(Dungeon.hero,Blindness.class);
			Buff.detach(Dungeon.hero,Vertigo.class);
			h.check(!(boolean)Reflect.call(dragon(),"canAttack", new Class[]{Char.class},Dungeon.hero), "无龙核不能攻击两格外");
		});
		h.world("排除间歇泉击退造成的位移", () -> {
			if (dragon().pos != c) dragon().move(c,false);
			dragon().sprite.place(c);
		});
		h.setTerrain(c+7, Terrain.EMPTY);
		h.setTerrain(c+8, Terrain.EMPTY);
		move(h,c+8);
		h.setTerrain(c+3,Terrain.WALL);
		prime(h,"BURROW",0);
		int hp=h.get(() -> dragon().HP);
		advance(h,1);
		h.check(h.get(() -> dragon().pos > c && dragon().pos < c+3 && hp-dragon().HP >=10 && hp-dragon().HP <=20),
				"撞墙自伤并停下 " + h.get(() -> dragon().pos-c) + "/" + (hp-h.get(() -> dragon().HP)));
		h.world("旧版只记录了瞄准点", () -> {
			Bundle stored = new Bundle();
			dragon().storeInBundle(stored);
			stored.remove("blocked_cell");
			stored.remove("core_trail");
			stored.put("blocked_aim", Dungeon.hero.pos);
			CaveDragon restored = new CaveDragon();
			restored.restoreFromBundle(stored);
			h.check((int) Reflect.get(restored, "blockedCell") == dragon().pos
					&& (int) Reflect.get(restored, "coreTrail") == -1, "旧档沿用撞停位置且不会凭空追击");
		});
		h.world("同一堵墙前不重复撞击", () -> {
			h.require(dragon().distance(Dungeon.hero) > 5 && !dragon().rooted, "复测时仍满足遁地的距离与移动条件");
			Buff.detach(dragon(), CaveDragon.Recovery.class);
			Reflect.call(dragon(), "prepare", new Class[]{Char.class}, Dungeon.hero);
			h.check(!pending(dragon()).equals("BURROW") && !pending(dragon()).equals("null"), "改用远攻");
		});
		h.saveAndReload();
		move(h,c+8+w);
		h.world("横移后仍是同一段岩壁", () -> {
			Reflect.call(dragon(), "interruptSkill", new Class[0]);
			Buff.detach(dragon(), CaveDragon.Recovery.class);
			Reflect.call(dragon(), "prepare", new Class[]{Char.class}, Dungeon.hero);
			h.check(!pending(dragon()).equals("BURROW") && !pending(dragon()).equals("null"),
					"换一格引诱且读档后也不再撞同一堵墙");
		});
		h.setTerrain(c+3,Terrain.EMPTY);
		prime(h,"BURROW",0);
		h.check(h.get(() -> pending(dragon()).equals("BURROW")), "挖开岩壁后可重新遁地");
		move(h,c-5);
		prime(h,"BURROW",0);
		advance(h,1);
		h.check(h.get(() -> dragon().pos == c-4), "无阻挡时突进到单位身旁");
	}
}
