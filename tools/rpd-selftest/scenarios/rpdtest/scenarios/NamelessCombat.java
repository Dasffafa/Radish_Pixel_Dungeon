package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PoemBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionHero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Reversal;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NamelessSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NamelessSword.Scar;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.Arrays;

public class NamelessCombat implements Scenario {
	public String describe() { return "无名首击距离、闪避、永久剑痕、交叉伤害和重载"; }

	public static class Evasive extends Rat {
		@Override public int defenseSkill(Char attacker) { return INFINITE_EVASION; }
	}

	public static class Guarded extends Rat {
		@Override public boolean isInvulnerable(Class effect) { return true; }
	}

	private int scar(int x, int y) {
		return Blob.volumeAt(Arena.c(x, y), Scar.class);
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		NamelessSword sword = new NamelessSword();
		Rat far = Arena.dummy(h, Arena.c(16,10));
		Rat next = Arena.dummy(h, Arena.c(14,10));
		Rat ally = Arena.dummy(h, Arena.c(12,10));
		Rat behindWall = Arena.dummy(h, Arena.c(10,6));
		h.setTerrain(Arena.c(10,8), Terrain.WALL);
		h.world("武器、距离及预览", () -> {
			for (Category cat : new Category[]{Category.WEP_T4, Category.WEP_T4_NEW}) {
				int i = Arrays.asList(cat.classes).indexOf(NamelessSword.class);
				h.check(i >= 0 && cat.classes.length == cat.probs.length && cat.probs[i] == 5, cat.name() + " 权重");
			}
			h.check(Catalog.MELEE_WEAPONS.items().contains(NamelessSword.class)
					&& WeaponFamily.of(sword) == WeaponFamily.SWORD, "图鉴和斩击分类");
			h.check(sword.tier == 4 && sword.STRReq(0) == 16 && sword.min(0) == 1 && sword.max(0) == 20
					&& sword.min(3) == 4 && sword.max(3) == 32, "初始属性与成长");
			hero.STR = 20;
			hero.belongings.weapon = sword;
			sword.level(3);
			h.check(sword.statsInfo().contains("5"), "鉴定前不泄露强化");
			sword.identify();
			h.check(sword.statsInfo().contains("8"), "鉴定后说明");
			h.check(new PoemBuff().applyFinalDamage(hero, new Wraith(), 100) == 166, "无名与怨灵押韵");
			far.defenseSkill = behindWall.defenseSkill = 0;
			ally.alignment = Char.Alignment.ALLY;
			h.check(!hero.canAttack(behindWall) && !hero.canAttack(ally), "首击不能穿墙或远袭友军");
			h.check(hero.canAttack(far) && hero.canAttack(far) && scar(13,10) == 0, "预览不消耗首击且沿途生物不阻断");
		});
		h.tap(far.pos);
		h.frames(6);
		h.screenshot("first-scar");
		h.world("实际点选、重叠和敌我判定", () -> {
			h.require(hero.pos == Arena.c(10,10) && far.struckByNameless && !hero.canAttack(far), "不走近就打出首击，之后恢复原距离");
			h.check(scar(10,10) == 0 && scar(11,10) == 8 && scar(16,10) == 8 && scar(17,10) == 0, "轨迹含终点不越界");
			h.require(hero.canAttack(next) && !next.struckByNameless, "沿途敌人保留首击");
			sword.level(0);
			h.check(hero.attack(next, 1, 0, Char.INFINITE_ACCURACY) && scar(13,10) == 8, "较弱剑痕不覆盖强痕");
			h.check(next.struckByNameless && !hero.canAttack(next), "首击跟随目标");
			h.check(hero.HP == hero.HT && ally.HP == ally.HT, "玩家和友军不受剑痕伤害");
			next.state = next.PASSIVE;
			far.state = far.PASSIVE;
		});
		int hp = far.HP;
		h.rest(2);
		h.check(h.get(() -> hp - far.HP == 16 && ally.HP == ally.HT), "原地两回合仅敌人受到两次伤害，实扣 " + (hp - far.HP));
		Evasive miss = h.spawn(new Evasive(), Arena.c(14,15));
		h.world("闪避也计作出手", () -> {
			miss.state = miss.PASSIVE;
			miss.HP = miss.HT = 100;
			h.check(!hero.attack(miss) && miss.struckByNameless && !hero.canAttack(miss)
					&& scar(12,12) == 0 && scar(14,15) == 0, "首击打空不留痕，也不能再次远砍");
		});
		Rat diagonal = Arena.dummy(h, Arena.c(14,14));
		h.world("打空后仍能对其他目标发动首击", () -> {
			h.check(hero.attack(diagonal, 0, 0, Char.INFINITE_ACCURACY) && scar(12,12) == 5 && scar(14,14) == 5,
					"命中即使直接伤害为零也留下斜线剑痕");
			diagonal.state = diagonal.PASSIVE;
		});
		Rat cross = Arena.dummy(h, Arena.c(13,8));
		h.world("从另一侧划出交叉剑痕", () -> {
			int origin = hero.pos;
			hero.pos = Arena.c(13,14);
			sword.level(5);
			h.require(hero.attack(cross, 1, 0, Char.INFINITE_ACCURACY), "另一方向命中");
			hero.pos = origin;
			cross.state = cross.PASSIVE;
			h.check(scar(13,10) == 10 && scar(13,13) == 10 && scar(14,10) == 8 && scar(12,12) == 5,
					"仅交叉处按更强剑痕覆盖");
		});
		Evasive dying = h.spawn(new Evasive(), Arena.c(6,10));
		h.world("逆转在闪避后补伤", () -> {
			dying.HP = 1;
			sword.enchant(new Reversal());
			h.check(!hero.attack(dying) && !dying.isAlive(), "逆转补伤击杀");
			h.check(dying.struckByNameless && scar(6,10) == 0 && scar(9,10) == 0, "闪避后的逆转补伤不算首击命中");
			sword.enchant(null);
		});
		Guarded guarded = h.spawn(new Guarded(), Arena.c(6,14));
		h.world("无敌抵挡", () -> {
			guarded.state = guarded.PASSIVE;
			h.require(hero.canAttack(guarded), "对无敌目标仍可发动首击");
			h.check(!hero.attack(guarded) && guarded.HP == guarded.HT && !hero.canAttack(guarded)
					&& scar(6,14) == 0, "无敌抵挡消耗首击，不留痕");
		});
		h.frames(5);
		h.screenshot("cross-scar");
		h.saveAndReload();
		h.frames(5);
		h.screenshot("restored-scar");
		Mob restored = h.get(() -> (Mob) Actor.findChar(Arena.c(16,10)));
		h.require(restored != null, "读档保留目标位置");
		h.check(h.get(() -> restored.struckByNameless && !Dungeon.hero.canAttack(restored)
				&& scar(16,10) == 8 && scar(14,14) == 5 && scar(13,13) == 10), "读档保留首击和各段伤害");
		Mob missed = h.get(() -> (Mob) Actor.findChar(Arena.c(14,15)));
		h.check(h.get(() -> missed != null && missed.struckByNameless && !Dungeon.hero.canAttack(missed)
				&& scar(14,15) == 0), "读档后打空的目标不会返还首击，也不会补画剑痕");
		int before = restored.HP;
		h.rest(1);
		h.check(h.get(() -> before - restored.HP == 8), "重载后剑痕仍然每回合一次");
		h.world("地图切换清除旧场地", () -> {
			Dungeon.level.blobs.get(Scar.class).fullyClear();
			h.check(scar(14,14) == 0 && scar(16,10) == 0, "旧剑痕移除");
		});
		h.frames(3);
		h.screenshot("cleared-scar");
		h.world("隔墙索敌", () -> {
			Buff.affect(Dungeon.hero, MindVision.class, 20f);
			Buff.affect(Dungeon.hero, ChampionHero.Projecting.class).set(18f);
		});
		h.tap(Arena.c(10,6));
		h.check(h.get(() -> Dungeon.hero.pos == Arena.c(10,10) && scar(10,9) == 10
				&& scar(10,8) == 0 && scar(10,7) == 10 && scar(10,6) == 10), "索敌首击越过墙格，剑痕延伸至目标");
	}
}
