package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DragonBreath;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

import java.util.Arrays;
import java.util.Comparator;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonCoreFire implements Scenario {
	public String describe() { return "龙核免疫燃烧和龙息，水爆魔药可造成伤害"; }

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "CORELIGHT");
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		h.setHeroHP(1000, 1000);
		int entrance = h.heroPos();
		DragonCore core = h.get(() -> (DragonCore) Dungeon.level.mobs.stream().filter(DragonCore.class::isInstance)
				.min(Comparator.comparingInt(m -> Dungeon.level.distance(m.pos, entrance))).orElseThrow());
		int c = core.pos, w = h.get(() -> Dungeon.level.width());
		h.fillTerrain(c%w-4, c/w-4, c%w+4, c/w+4, Terrain.EMPTY);
		h.world("先保留一颗龙核", () -> {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (m instanceof DragonCore && m != core) m.banish();
		});
		DragonCore other = h.spawn(new DragonCore(), c+2);
		h.world("只让第一颗龙核施法", () -> Reflect.set(other, "delay", 60));
		move(h, c+1);
		for (int i = 0; i < 5 && h.get(() -> (int)Reflect.get(core, "aim") == -1); i++) advance(h, 1);
		h.require(h.get(() -> (int)Reflect.get(core, "aim") == c+1), "站在两核之间触发预告");
		h.world("检查贴身预警，模拟旧档中的两颗龙核都在火区", () -> {
			int[] cells = Reflect.get(core, "targets");
			h.check(cells.length == 7 && Arrays.stream(cells).noneMatch(p -> p == c || p == c+2), "排除自己和相邻龙核");
			Reflect.set(core, "targets", new int[]{c, c+1, c+2});
		});
		h.saveAndReload();
		h.check(h.get(() -> marks() == 1), "旧档恢复时也只预警会起火的一格");
		move(h, c-3);
		h.setTerrain(c, Terrain.GRASS);
		h.setTerrain(c+2, Terrain.HIGH_GRASS);
		advance(h, 1);
		h.check(h.get(() -> Blob.volumeAt(c+1, Fire.class) == 3 && Blob.volumeAt(c, Fire.class) == 0
				&& Blob.volumeAt(c+2, Fire.class) == 0), "旧档照常点燃原落点，两颗龙核都不起火");
		h.saveAndReload();
		advance(h, 1);
		DragonCore loaded = h.get(() -> (DragonCore) Dungeon.level.findMob(c));
		DragonCore neighbor = h.get(() -> (DragonCore) Dungeon.level.findMob(c+2));
		h.check(h.get(() -> Blob.volumeAt(c, Fire.class) > 0 && Blob.volumeAt(c+2, Fire.class) > 0
				&& loaded.buff(Burning.class) == null && neighbor.buff(Burning.class) == null),
				"存读档后龙核的火仍烧草，但不经草地烧回龙核");
		advance(h, 4);
		h.check(h.get(() -> loaded.HP == loaded.HT && neighbor.HP == neighbor.HT
				&& Dungeon.level.map[c] != Terrain.GRASS && Dungeon.level.map[c+2] != Terrain.HIGH_GRASS),
				"草已烧掉，两颗龙核生命不变");
		h.world("龙息飘过龙核所在的格子", () -> {
			Reflect.set(loaded, "delay", 60);
			GameScene.add(Blob.seed(c, 3, DragonBreath.class));
		});
		advance(h, 10);
		h.check(h.get(() -> Dungeon.level.map[c] == Terrain.CUSTOM_DECO_EMPTY && loaded.HP == loaded.HT
				&& loaded.buff(Burning.class) == null && find(CaveDragon.class).isDormant()), "火焰水留在地上，不持续烧伤龙核");
		h.world("玩家点燃脚下的地面", () -> {
			GameScene.add(Blob.seed(c, 3, Fire.class));
			GameScene.add(Blob.seed(c+2, 3, Fire.class));
		});
		advance(h, 1);
		h.check(h.get(() -> Char.hasProp(loaded, Char.Property.FIERY) && loaded.buff(Burning.class) == null
				&& neighbor.buff(Burning.class) == null && loaded.HP == loaded.HT), "普通地火也无法点燃龙核");
		h.world("水爆魔药在两颗龙核间爆开", () -> new AquaBrew().shatter(c+1));
		h.check(h.get(() -> loaded.HP < loaded.HT && neighbor.HP < neighbor.HT
				&& loaded.pos == c && neighbor.pos == c+2), "两颗龙核都遭受水爆伤害，位置不动");
		spark(h, false);
		spark(h, true);
	}

	private static void spark(H h, boolean douse) {
		h.gotoLevel(18, DragonBossLevel.class);
		h.detach(Dungeon.hero, Burning.class);
		DragonCore core = h.get(() -> (DragonCore) Dungeon.level.mobs.stream().filter(DragonCore.class::isInstance)
				.max(Comparator.comparingInt(m -> Dungeon.level.distance(m.pos, Dungeon.level.entrance()))).orElseThrow());
		int w = h.get(() -> Dungeon.level.width());
		int aim = core.pos + (core.pos%w > w/2 ? -3 : 3);
		h.fillTerrain(Math.min(aim, core.pos)%w-1, aim/w-1, Math.max(aim, core.pos)%w+1, aim/w+1, Terrain.EMPTY);
		h.world("独立观察一次龙核点火", () -> {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (m instanceof DragonCore && m != core) m.banish();
			Reflect.set(core, "delay", 1);
		});
		move(h, aim);
		advance(h, 1);
		h.require(h.get(() -> marks() == 9 && Dungeon.hero.buff(Burning.class) == null), "预警阶段不会点燃，预警格数 " + h.get(RegionBossSupport::marks));
		if (!douse) h.setTerrain(aim+w, Terrain.GRASS);
		h.world("中心与外圈各放一张卷轴", () -> {
			// 旧地火正好在龙核点火后半回合行动，不能立刻越过预警烧到旁边的草。
			Fire fire = Blob.seed(aim-w*2, 1, Fire.class);
			GameScene.add(fire);
			fire.fullyClear();
			if (!douse) GameScene.add(Blob.seed(aim-w, 4, Fire.class));
			fire.time = Actor.now()+0.75f;
			core.time = Actor.now()+0.25f;
			Dungeon.level.drop(new ScrollOfIdentify(), aim);
			Dungeon.level.drop(new ScrollOfIdentify(), aim+w);
		});
		advance(h, 0.5f);
		h.saveAndReload();
		advance(h, 0.5f);
		h.check(h.get(() -> Dungeon.hero.buff(Burning.class) != null && Dungeon.level.heaps.get(aim) == null
				&& Dungeon.level.heaps.get(aim+w) != null && Blob.volumeAt(aim+w, Fire.class) == 0),
				"中心的人和卷轴立刻着火，旁边的卷轴还在");
		h.check(h.get(() -> Blob.volumeAt(aim, Fire.class) == 3 && marks() == 8),
				"旧地火没有提前消耗这次点火，八格外圈仍在预警");
		if (!douse) h.screenshot("center-hit");
		move(h, aim+w);
		h.detach(Dungeon.hero, Burning.class);
		if (douse) {
			h.world("扑灭中心的火", () -> Fire.extinguish(aim));
			h.frames(5);
			h.check(h.get(() -> marks() == 0), "火源熄灭时外圈预警消失");
			h.world("同一格另起一把火", () -> GameScene.add(Blob.seed(aim, 3, Fire.class)));
		}
		h.saveAndReload();
		h.check(h.get(() -> marks() == (douse ? 0 : 8)), "读档只显示未被扑灭的外圈预警");
		advance(h, 1);
		if (douse) {
			h.check(h.get(() -> Dungeon.hero.buff(Burning.class) == null && Dungeon.level.heaps.get(aim+w) != null
					&& Blob.volumeAt(aim+w, Fire.class) == 0), "同格重新点火并读档，也不会触发已取消的外扩");
		} else {
			h.check(h.get(() -> Dungeon.hero.buff(Burning.class) != null && Dungeon.level.heaps.get(aim+w) == null
					&& Blob.volumeAt(aim+w, Fire.class) == 3), "外圈起火时人和卷轴也立刻着火");
			h.check(h.get(() -> Blob.volumeAt(aim-w, Fire.class) == 5), "已有的普通火焰照常消耗");
			h.screenshot("ring-hit");
		}
	}
}
