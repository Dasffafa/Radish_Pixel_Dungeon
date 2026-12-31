package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Arrays;
import java.util.Comparator;

import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonCores implements Scenario {
	public String describe() { return "龙核预警、点火与水格，宝珠的叠放、自用、投空与破核"; }

	private static CaveDragon dragon() { return find(CaveDragon.class); }
	private static DragonCore core() { return find(DragonCore.class); }
	private static DragonOrb orb() { return Dungeon.hero.belongings.getItem(DragonOrb.class); }

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "CORELIGHT");
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		int entrance = h.heroPos();
		h.detach(Dungeon.hero, Regeneration.class);
		h.setHeroHP(100, 200);
		h.give(new DragonOrb());
		h.give(new DragonOrb());
		h.give(new DragonOrb());
		h.require(h.get(() -> orb().quantity() == 3), "宝珠可叠放");
		h.useAndWait(h.get(DragonCores::orb), DragonOrb.AC_USE);
		h.check(h.get(() -> orb().quantity() == 2 && !Dungeon.level.locked
				&& Dungeon.hero.HP == 150 && Dungeon.hero.buff(FireImbue.class) != null),
				"吸收一颗可回四分之一血并获得火焰之力 " + h.get(() -> Dungeon.hero.HP));
		h.throwAt(h.get(DragonCores::orb), entrance+h.get(() -> Dungeon.level.width()));
		h.check(h.get(() -> orb().quantity() == 1 && items(DragonOrb.class) == 2 && !Dungeon.level.locked),
				"投空时仍能从地上捡回宝珠");
		int center = h.get(() -> Dungeon.level.mobs.stream().filter(DragonCore.class::isInstance)
				.min(Comparator.comparingInt(m -> Dungeon.level.distance(m.pos, entrance))).orElseThrow().pos);
		int w = h.get(() -> Dungeon.level.width());
		h.fillTerrain(center%w-4,center/w-4,center%w+4,center/w+4,Terrain.EMPTY);
		int aim = center+2;
		move(h, aim);
		h.world("放大镜显示全部龙核增益", () -> {
			DragonCore current = (DragonCore)Dungeon.level.findMob(center);
			for (int n = 2; n <= 8; n += 2) {
				h.check(current.description().contains(Messages.get(current,"power_"+n)), "有 " + n + " 核增益");
			}
		});
		h.examine(center);
		h.screenshot("core-eight");
		h.closeWindows();
		h.world("只保留一枚龙核", () -> {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (m instanceof DragonCore && m.pos != center) m.banish();
			}
			h.check(!core().description().contains(Messages.get(core(),"power_2")), "失效增益从详情消失");
		});
		h.setTerrain(aim+w, Terrain.WATER);
		h.setTerrain(aim+w+1, Terrain.WALL);
		for (int i=0; i<3 && h.get(() -> marks() == 0); i++) advance(h, 1);
		h.require(h.get(() -> marks() == 7 && (int)Reflect.get(core(), "aim") == aim && !Dungeon.level.locked),
				"只警告七格干地，瞄准时未唤醒巨龙 " + h.get(RegionBossSupport::marks));
		int delay = h.get(() -> (int) Reflect.get(core(), "delay"));
		h.check(delay >= 3 && delay <= 5, "再次攻击的间隔为三至五回合");
		h.screenshot("core-warning");
		h.saveAndReload();
		h.check(h.get(() -> marks() == 7 && Blob.volumeAt(aim,Fire.class) == 0), "重进后仍有一回合预警");
		h.setTerrain(aim+w+1, Terrain.EMPTY);
		h.setTerrain(aim-1, Terrain.WATER);
		move(h, center-3);
		h.check(h.get(() -> marks() == 6), "预警后泼水少一格，挖开墙壁无新增预警");
		advance(h, 1);
		h.check(h.get(() -> Blob.volumeAt(aim, Fire.class) == 3 && marks() == 5
				&& Arrays.stream(PathFinder.NEIGHBOURS8).noneMatch(o -> Blob.volumeAt(aim+o, Fire.class) > 0)),
				"先只烧中心，保留五格外圈预警");
		h.screenshot("core-center");
		h.saveAndReload();
		h.check(h.get(() -> marks() == 5), "重进后外圈预警仍在，中心不再预警");
		advance(h, 1);
		h.world("次回合点燃外圈", () -> {
			int amount = Blob.volumeAt(aim,Fire.class);
			h.check(amount == 2 && marks() == 0 && Arrays.stream(PathFinder.NEIGHBOURS8)
					.allMatch(o -> Blob.volumeAt(aim+o, Fire.class) == (o == w || o == w+1 || o == -1 ? 0 : 3)), "外圈留三回合火焰，中心不重复点火，水面与新挖的墙安全 " + amount);
			h.check(Blob.volumeAt(Dungeon.hero.pos, Fire.class) == 0, "火焰不跟随移动后的英雄");
		});
		h.screenshot("core-fire");
		h.check(h.get(() -> (int) Reflect.get(core(), "delay") == delay - 2), "存读档不重抽龙核冷却");
		advance(h, delay - 2);
		h.check(h.get(() -> marks() == 9 && (int)Reflect.get(core(), "aim") == Dungeon.hero.pos), "冷却结束重新选取目标");
		h.world("给龙核挂上死亡标记", () -> h.require(
				Buff.prolong(core(), DeathMark.DeathMarkTracker.class, 8f) != null && core().deathMarked,
				"龙核带有死亡标记"));
		h.throwAt(h.get(DragonCores::orb), center);
		h.frames(6);
		h.check(h.get(() -> orb() == null && dragon().cores() == 0 && items(DragonOrb.class) == 3
				&& Dungeon.level.locked && pending(dragon()).equals("AWAKEN")), "投中即击碎满血龙核，掉落一颗并开战");
		h.check(h.get(() -> Blob.volumeAt(aim, Fire.class) == 0 && Blob.volumeAt(Dungeon.hero.pos, Fire.class) == 0),
				"旧火消散，被击碎的龙核不再引燃地面");
	}
}
