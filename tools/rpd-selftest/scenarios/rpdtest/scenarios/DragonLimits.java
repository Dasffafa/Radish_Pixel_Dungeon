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
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import rpdtest.H;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonLimits implements Scenario {

	public String describe() { return "跨三阶段、吸收宝珠保留更长的火焰之力、无祝福复活后不重置掉落上限"; }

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
		h.world("从满血一击打到四分之一以下", () -> {
			CaveDragon d = find(CaveDragon.class);
			hit(d, 301);
			h.require(d.HP == 99 && d.cores() == 14 && d.buff(CaveDragon.Stunned.class).cooldown() == 2f,
					"只触发一次麻痹，合计六颗新核，实际 " + d.HP + "/" + d.cores());
			h.check(d.properties.contains(Char.Property.ACIDIC) && d.properties.contains(Char.Property.ELECTRIC)
					&& d.properties.contains(Char.Property.ICY) && d.properties.contains(Char.Property.FIERY),
					"跨阶段保留四种属性");
			for (int i = 0; i < 4; i++) hit(find(DragonCore.class), 80);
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
			hit(find(DragonCore.class), 80);
			h.check(items(DragonOrb.class) == 5, "重建后掉落上限不重置，实际 " + items(DragonOrb.class));
		});
	}
}
