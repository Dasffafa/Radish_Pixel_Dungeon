package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonLimits implements Scenario {

	public String describe() { return "龙核与巨龙的单次减伤、跨三阶段、火焰之力和无祝福复活后的掉落上限"; }

	static void breakCore(DragonCore core) {
		hit(core, 25);
		if (core.isActive()) hit(core, 25);
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "LAIRCAP");
		h.setHeroHP(200, 200);
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		h.world("尚未封门，羊群占满入口周围", () -> {
			int entrance = Dungeon.level.entrance();
			h.require(!Dungeon.level.locked && Dungeon.hero.pos == entrance, "仍在入口");
			for (int offset : PathFinder.NEIGHBOURS8) {
				Sheep sheep = new Sheep();
				sheep.lifespan = 20;
				sheep.pos = entrance + offset;
				GameScene.add(sheep);
			}
			InterlevelScene.mode = InterlevelScene.Mode.RESURRECT;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.frames(8);
		h.check(h.get(() -> !Dungeon.level.locked && Dungeon.level.passable[Dungeon.hero.pos]
				&& Dungeon.level.findMob(Dungeon.hero.pos) == null && items(DragonOrb.class) == 1),
				"入口被围仍可复活，不与羊重叠，未重发宝珠");
		h.require(h.get(() -> Dungeon.hero.belongings.lostInventory()
				&& Dungeon.level.heaps.get(Dungeon.hero.pos).peek() instanceof LostBackpack), "背包掉在原地");
		h.tap(h.heroPos());
		h.waitReady();
		h.check(h.get(() -> !Dungeon.hero.belongings.lostInventory()), "原地捡回背包");
		h.world("已有更长的火焰之力", () -> Buff.affect(Dungeon.hero, FireImbue.class).set(50));
		h.useAndWait(h.give(new DragonOrb()), DragonOrb.AC_USE);
		h.check(h.get(() -> Integer.parseInt(Dungeon.hero.buff(FireImbue.class).iconTextDisplay()) >= 49),
				"吸收宝珠不会缩短已有的火焰之力");
		h.world("龙核与八核巨龙的满额区间及超额三角数", () -> {
			CaveDragon d = find(CaveDragon.class);
			DragonCore core = find(DragonCore.class);
			h.require(d.cores() == 8 && core.HP == 50, "正常开场八颗活跃龙核");
			int[] extra = {0, 1, 1, 2, 2, 2, 3};
			for (int i = 0; i < extra.length; i++) {
				core.HP = core.HT;
				hit(core, 25 + i);
				h.check(core.HT - core.HP == 25 + extra[i], "龙核承受 " + (25 + i) + " 点攻击");
				DamageInfo info = DamageInfo.physicalNoArmor(75 + i, Dungeon.hero);
				h.check(d.onAllCalculationFinished(75 + i, info) == 75 + extra[i],
						"八核巨龙承受 " + (75 + i) + " 点攻击");
			}
			core.HP = core.HT;
			h.check(d.isDormant() && !Dungeon.level.locked, "只伤未破的龙核不唤醒巨龙");
		});
		h.world("从满血一击打到四分之一以下", () -> {
			CaveDragon d = find(CaveDragon.class);
			// 八核时前 75 点全额，超额恰为第 226 个三角数，一击实伤 301。
			hit(d, 75 + 226 * 227 / 2);
			h.require(d.HP == 99 && d.cores() == 8 && d.paralysed == 0 && pending(d).equals("PHASE")
					&& (int)Reflect.get(d, "windup") == 2 && Dungeon.level.openSpace[d.pos],
					"跨三阶段取代苏醒并凿开岩巢，仅启动一次两回合蓄力，实际 " + d.HP + "/" + d.cores());
			h.check(!d.properties.contains(Char.Property.ACIDIC) && !d.properties.contains(Char.Property.ELECTRIC)
					&& !d.properties.contains(Char.Property.ICY) && d.properties.contains(Char.Property.FIERY),
					"跨阶段蓄力不提前获得属性");
		});
		advance(h, 1);
		h.check(h.get(() -> (int)Reflect.get(find(CaveDragon.class), "windup") == 2), "触发回合不提前扣除蓄力时间");
		advance(h, 1);
		h.world("蓄力中受击", () -> {
			CaveDragon d = find(CaveDragon.class);
			int before = d.HP;
			hit(d, 8);
			h.check(before - d.HP == 8 && d.cores() == 8 && pending(d).equals("PHASE") && (int)Reflect.get(d, "windup") == 1,
					"受击不解除或重置转阶段蓄力，未套用普通石雨的易伤");
		});
		h.saveAndReload();
		h.check(h.get(() -> pending(find(CaveDragon.class)).equals("PHASE") && find(CaveDragon.class).cores() == 8
				&& (int)Reflect.get(find(CaveDragon.class), "windup") == 1), "跨三阶段存档保留最后一回合");
		advance(h, 1);
		h.world("跨三阶段只施放一次", () -> {
			CaveDragon d = find(CaveDragon.class);
			h.require(pending(d).equals("null") && d.paralysed == 0 && d.cores() == 16,
					"蓄力结束合计补八核，不再麻痹，实际 " + pending(d) + "/" + d.cores());
			h.check(d.properties.contains(Char.Property.ACIDIC) && d.properties.contains(Char.Property.ELECTRIC)
					&& d.properties.contains(Char.Property.ICY) && d.properties.contains(Char.Property.FIERY),
					"跨阶段保留四种属性");
			int before = d.HP;
			hit(d, 8);
			h.check(before - d.HP == 8 && d.description().contains("75"), "十六颗龙核不改变满额区间");
			for (int i = 0; i < 3; i++) breakCore(find(DragonCore.class));
			before = d.HP;
			hit(d, 8);
			h.check(d.cores() == 13 && before - d.HP == 8 && d.description().contains("75"), "击破龙核也不改变满额区间");
			breakCore(find(DragonCore.class));
			h.check(items(DragonOrb.class) == 5, "含入口在内共五颗宝珠");
		});
		h.saveAndReload();
		h.world("无祝福复活重建龙窟", () -> {
			h.require(Dungeon.level.locked, "已封门");
			InterlevelScene.mode = InterlevelScene.Mode.RESURRECT;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.frames(8);
		h.world("重建后再次击破龙核", () -> {
			h.require(find(CaveDragon.class).isDormant() && items(DragonOrb.class) == 5, "旧宝珠保留且不重发入口补给");
			breakCore(find(DragonCore.class));
			h.check(find(CaveDragon.class).cores() == 7, "重建后的龙核确已被击碎");
			h.check(items(DragonOrb.class) == 5, "重建后掉落上限不重置，实际 " + items(DragonOrb.class));
		});
	}
}
