package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RoyalGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfConcentration;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CelestialSphere;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Gizmo;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CombatFeedback implements Scenario {
	public String describe() { return "天球仪持有者、濒死虹卫、圣杯确认和集中之戒"; }

	public void run(H h) {
		Arena.start(h);
		PrismaticImage guard = h.spawn(new PrismaticImage(), Arena.c(11, 10));
		h.world("注魂命中濒死虹卫", () -> {
			Hero hero = Dungeon.hero;
			hero.HT = hero.HP = 100;
			guard.duplicate(hero, 0);
			guard.HT = 10;
			guard.die(this);
			Item.curUser = hero;
			WandOfTransfusion wand = new WandOfTransfusion();
			wand.level(3);
			wand.onZap(new Ballistica(hero.pos, guard.pos, Ballistica.PROJECTILE));
			h.check(guard.HP == 10 && guard.shielding() == 4, "濒死虹卫生命和溢出盾 " + guard.HP + "/" + guard.shielding());
			h.check(hero.HP == 95, "注魂施法代价只收一次 " + hero.HP);
			PrismaticImage gone = new PrismaticImage();
			gone.HP = 0;
			Reflect.set(gone, "deathTimer", 0);
			h.check(gone.heal(10) == 0 && !gone.isAlive(), "消散后不可复活");
			Rat rat = new Rat();
			rat.HP = 0;
			h.check(rat.heal(10) == 0, "普通死亡目标不复活");
		});
		h.world("天球仪按持有者判定", () -> {
			Hero hero = Dungeon.hero;
			CelestialSphere sphere = new CelestialSphere();
			Mob[] mobs = {new Statue(), new RoyalGuard()};
			float[] before = new float[2];
			for (int i = 0; i < mobs.length; i++) {
				mobs[i].mobEquipment.weapon = sphere;
				before[i] = rolled(mobs[i]);
			}
			int reach = sphere.reachFactor(hero);
			for (int i = 0; i < 6; i++) {
				Wand wand = new WandOfMagicMissile();
				wand.level(5);
				hero.belongings.backpack.items.add(wand);
			}
			h.check(sphere.reachFactor(hero) == reach + 2 && hero.wandLevel() >= 30, "玩家六杖增加两格射程");
			for (int i = 0; i < mobs.length; i++) {
				Mob mob = mobs[i];
				h.check(sphere.reachFactor(mob) == 1, mob.name() + " 射程 " + sphere.reachFactor(mob));
				h.check(rolled(mob) == before[i] && mob.wandLevel() == 0, mob.name() + " 伤害不借用玩家法杖");
			}
		});
		h.world("额外力量与武器原始极值", () -> {
			Hero hero = Dungeon.hero;
			WornShortsword sword = new WornShortsword();
			int old = hero.STR;
			int highLow = 0, lowMid = Integer.MAX_VALUE;
			Random.pushGenerator(1251L);
			try {
				hero.STR = sword.STRReq() + 19;
				for (int i = 0; i < 1024; i++) {
					int damage = sword.damageRoll(hero);
					int edge = sword.takeRollEdge();
					if (edge < 0) highLow = Math.max(highLow, damage);
					if (edge == 0) lowMid = Math.min(lowMid, damage);
				}
			} finally {
				Random.popGenerator();
				hero.STR = old;
			}
			h.check(highLow > lowMid, "力量溢出19时最低掷点可比中间掷点伤害高 " + highLow + " > " + lowMid);
		});
		h.world("集中之戒装备与升级", () -> {
			Hero hero = Dungeon.hero;
			RingOfConcentration ring = new RingOfConcentration();
			float base = hero.baseCritDamage();
			ring.doEquip(hero);
			h.check(close(hero.baseCritDamage(), base + 0.1f), "零级戒指倍率 " + hero.baseCritDamage());
			ring.upgrade();
			h.check(close(hero.baseCritDamage(), base + 0.2f), "一级戒指倍率 " + hero.baseCritDamage());
			ring.level(20);
			h.check(close(hero.baseCritDamage(), 3f), "高等级倍率封顶");
			ring.level(2);
		});
		h.waitReady();
		h.saveAndReload();
		h.world("重载与卸下戒指", () -> {
			Hero hero = Dungeon.hero;
			RingOfConcentration ring = hero.belongings.getItem(RingOfConcentration.class);
			float multiplier = AttackBundle.rollCritical(hero, new Rat(), 10).multiplier;
			h.check(close(multiplier, 1.8f), "读档后攻击倍率 " + multiplier);
			ring.doUnequip(hero, false, false);
			h.check(close(hero.baseCritDamage(), 1.5f), "卸下后恢复原倍率 " + hero.baseCritDamage());
		});
		h.waitReady();
		h.world("低风险圣杯血祭", () -> {
			Hero hero = Dungeon.hero;
			hero.HP = hero.HT = 60;
			ChaliceOfBlood cup = new ChaliceOfBlood();
			hero.belongings.artifact = cup;
			cup.level(2);
			for (int level = 0; level <= 9; level++) {
				cup.level(level);
				int center = 5 + 3 * level * level;
				int span = 2 + level * level / 2;
				String range = Messages.get(cup, "prick_damage", center - span, center + span);
				h.check(cup.desc().contains(range), "圣杯 +" + level + " 显示 " + range);
			}
			cup.level(2);
			cup.execute(hero, ChaliceOfBlood.AC_PRICK);
		});
		h.frames(4);
		WndOptions confirm = h.findWindow(WndOptions.class);
		h.checkFatal(confirm != null, "低风险也先确认");
		h.check(h.get(() -> warningMatches(confirm, 13, 21, false)), "安全血祭显示基础值和修正说明");
		h.screenshot("prick");
		h.input("选择取消", () -> {
			confirm.hide();
			Reflect.call(confirm, "onSelect", new Class[]{int.class}, 1);
		});
		h.frames(4);
		h.check(h.get(() -> Dungeon.hero.HP == 60 && Dungeon.hero.belongings.artifact.level() == 2), "取消不扣血也不升级");
		h.world("致命血祭", () -> {
			Hero hero = Dungeon.hero;
			ChaliceOfBlood cup = (ChaliceOfBlood)hero.belongings.artifact;
			cup.level(9);
			hero.HP = hero.HT = 280;
			Buff.affect(hero, Barrier.class).setShield(10);
			h.check(hero.shielding() == 10, "生命与护盾合计正好达到九级伤害上限");
			h.check(cup.desc().contains("206") && cup.desc().contains("290"), "九级圣杯基础伤害 206～290");
			cup.execute(hero, ChaliceOfBlood.AC_PRICK);
		});
		h.frames(5);
		WndOptions lethal = h.findWindow(WndOptions.class);
		h.check(h.get(() -> lethal.camera.width <= PixelScene.uiCamera.width && lethal.camera.height <= PixelScene.uiCamera.height), "致命警告完整显示");
		h.check(h.get(() -> warningMatches(lethal, 206, 290, true)), "致命血祭包含额外警告");
		h.screenshot("lethal");
		h.closeWindows();
		h.world("护盾刚好高于风险线", () -> {
			Hero hero = Dungeon.hero;
			hero.buff(Barrier.class).setShield(11);
			hero.belongings.artifact.execute(hero, ChaliceOfBlood.AC_PRICK);
		});
		h.frames(4);
		WndOptions safe = h.findWindow(WndOptions.class);
		h.check(h.get(() -> warningMatches(safe, 206, 290, false)), "护盾超过伤害上限时不额外警告");
		h.closeWindows();
		h.world("满级与诅咒", () -> {
			Buff.detach(Dungeon.hero, Barrier.class);
			Dungeon.hero.HP = Dungeon.hero.HT = 60;
			Hero hero = Dungeon.hero;
			ChaliceOfBlood cup = (ChaliceOfBlood)hero.belongings.artifact;
			cup.level(10);
			h.check(!cup.actions(hero).contains(ChaliceOfBlood.AC_PRICK) && !cup.desc().contains("357"), "满级不提示血祭");
			cup.level(2);
			cup.cursed = true;
			h.check(!cup.actions(hero).contains(ChaliceOfBlood.AC_PRICK) && !cup.desc().contains("21"), "诅咒不提示血祭");
			cup.cursed = false;
			cup.execute(hero, ChaliceOfBlood.AC_PRICK);
		});
		h.frames(4);
		WndOptions yes = h.findWindow(WndOptions.class);
		h.input("确认一次", () -> {
			yes.hide();
			Reflect.call(yes, "onSelect", new Class[]{int.class}, 0);
			h.check(Dungeon.hero.belongings.artifact.level() == 3 && Dungeon.hero.HP < 60, "确认后扣血并只升一级");
		});
		h.waitReady();
	}

	private static boolean warningMatches(WndOptions window, int min, int max, boolean lethal) {
		String main = Messages.get(ChaliceOfBlood.class, "prick_warn", min, max);
		String extra = Messages.get(ChaliceOfBlood.class, "prick_lethal");
		for (Gizmo child : Reflect.<List<Gizmo>>get(window, "members")) {
			if (child instanceof RenderedTextBlock) {
				String text = ((RenderedTextBlock)child).text();
				if (text.contains(main) && text.contains(extra) == lethal) return true;
			}
		}
		return false;
	}

	private static float rolled(Mob mob) {
		Random.pushGenerator(50L);
		try {
			return AttackBundle.rollBaseDamage(mob).damage;
		} finally {
			Random.popGenerator();
		}
	}

	private static boolean close(float a, float b) {
		return Math.abs(a-b) < 0.0001f;
	}
}
