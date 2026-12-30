package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.Theme;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollShamanKing;
import com.shatteredpixel.shatteredpixeldungeon.journal.MobBestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.audio.Music;
import rpdtest.Reflect;
import rpdtest.H;
import rpdtest.Scenario;

public class BossOpening implements Scenario {
	public String describe() { return "双王及天狗两个阶段的触发步行动顺序"; }

	private void enter(H h, int cell, int expected, String phase) {
		h.world(phase, () -> {
			Dungeon.hero.move(cell);
			int count = 0;
			for (Mob boss : Dungeon.level.mobs) {
				if (boss instanceof Tengu || boss instanceof GnollKing || boss instanceof GnollShamanKing) {
					count++;
					h.check(boss.cooldown() == 1f, phase + boss.name() + " 首动间隔 " + boss.cooldown());
				}
			}
			h.require(count == expected, phase + " 已触发");
		});
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "BOS-SOP-ENI");
		h.gotoLevel(12, PrisonBossLevel.class);
		h.placeHero(23 * 32 + 10);
		enter(h, 24 * 32 + 10, 1, "天狗一阶段");
		h.frames(3);
		String tengu = h.get(() -> Reflect.get(Music.INSTANCE, "lastPlayed"));
		h.check(h.get(() -> DungeonMusic.current() == Theme.TENGU)
				&& (Theme.TENGU.file(1).equals(tengu) || Theme.TENGU.file(2).equals(tengu)), "天狗战斗曲");
		h.saveAndReload();
		h.world("结束一阶段", () -> ((PrisonBossLevel)Dungeon.level).progress());
		h.frames(3);
		h.check(h.get(() -> DungeonMusic.current() == Theme.TENGU && tengu.equals(Reflect.get(Music.INSTANCE, "lastPlayed"))),
				"读档后天狗暂离场，战斗曲不断");
		h.placeHero(9 * 32 + 10);
		enter(h, 8 * 32 + 10, 1, "天狗二阶段");
		h.frames(3);
		h.check(h.get(() -> tengu.equals(Reflect.get(Music.INSTANCE, "lastPlayed"))), "天狗二阶段沿用同一首");
		h.world("双王沿用原配乐", () -> {
			Theme.CAVES.choose(DungeonMusic.CLASSIC);
			Theme.GNOLLKING.choose(DungeonMusic.CLASSIC);
			Theme.SHAMAN.choose(DungeonMusic.CLASSIC);
		});
		h.gotoLevel(18, GnollKingBossLevel.class);
		h.check(MobBestiary.BOSSES.entities().contains(GnollKing.class)
				&& MobBestiary.BOSSES.entities().contains(GnollShamanKing.class), "豺狼双王各有首领图鉴条目");
		h.check(h.get(() -> Reflect.get(Music.INSTANCE, "lastPlayed") == null), "双王战前静音");
		h.placeHero(182);
		enter(h, 183, 2, "豺狼双王");
		h.frames(3);
		h.check(h.get(() -> Assets.Music.CAVES_BOSS.equals(Reflect.get(Music.INSTANCE, "lastPlayed"))), "双王入场切换战斗曲");
		h.world("击败第一王", () -> {
			Dungeon.hero.lvl = 15;
			Dungeon.hero.exp = 0;
			for (Mob m : Dungeon.level.mobs) {
				if (m instanceof GnollShamanKing) {
					m.die(Dungeon.hero);
					break;
				}
			}
		});
		h.check(h.get(() -> Dungeon.hero.exp == 15), "击败豺狼大祭司实际获得 15 经验");
		h.frames(3);
		h.check(h.get(() -> Dungeon.level.locked && Assets.Music.CAVES_BOSS.equals(Reflect.get(Music.INSTANCE, "lastPlayed"))), "只击败一王仍有战斗曲");
		h.world("击败第二王", () -> {
			for (Mob m : Dungeon.level.mobs) {
				if (m instanceof GnollKing) {
					m.HP = 60;
					Reflect.call(m, "checkFirstHalfHealthTrigger", new Class<?>[0]);
					m.die(Dungeon.hero);
					break;
				}
			}
		});
		h.check(h.get(() -> Dungeon.hero.exp == 30), "再击败豺狼大酋长共获 30 经验");
		h.frames(120);
		h.check(h.get(() -> !Dungeon.level.locked && Reflect.get(Music.INSTANCE, "lastPlayed") == null), "半血切曲不能在胜利后重启音乐");
		h.saveAndReload();
		h.check(h.get(() -> Reflect.get(Music.INSTANCE, "lastPlayed") == null), "通关后重载安静");
	}
}
