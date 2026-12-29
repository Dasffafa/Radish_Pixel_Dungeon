package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FogSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FogSword.ActBless;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FogSwordTrail implements Scenario {

	public String describe() { return "雾剑命中后闪避判定、装备与图鉴显示一致"; }

	private static int hits(Rat rat, Hero hero) {
		int hits = 0;
		Random.pushGenerator(1707L);
		try {
			for (int n = 0; n < 64; n++) {
				if (Char.hit(rat, hero, 2f, false)) hits++;
			}
			return hits;
		} finally {
			Random.popGenerator();
		}
	}

	public void run(H h) {
		Arena.start(h);
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		h.world("雾剑命中前后", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.armor = null;
			Reflect.set(hero, "defenseSkill", 25);
			FogSword sword = new FogSword();
			hero.belongings.setWeapon(sword);
			Dungeon.observe();
			int before = hits(rat, hero);
			h.require(before > 0 && before < 64 && hero.currentEvasion() == 25, "对照组有命中和落空");
			sword.proc(hero, rat, 0);
			h.check(hero.buff(ActBless.class) == null, "武器结算时攻击力为零不叠加雾影");
			sword.proc(hero, rat, 1);
			ActBless fog = hero.buff(ActBless.class);
			h.require(fog != null, "武器命中后已有雾影");
			h.check(hero.defenseSkill(rat) == 30 && hero.currentEvasion() == 30, "未升级的雾影使闪避从25增到30");
			h.check(hits(rat, hero) < before, "相同随机序列下实际躲过更多攻击");
			String hidden = fog.desc();
			sword.level(4);
			h.check(hidden.equals(fog.desc()) && fog.iconTextDisplay().isEmpty(), "未鉴定时不显示等级加成和时长");
			h.check(hero.defenseSkill(rat) == 34, "未鉴定也有36%的实际加成");
			sword.levelKnown = true;
			Languages old = Messages.lang();
			try {
				for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
					Messages.setup(lang);
					h.check(fog.desc().contains("36%") && !fog.journalDesc().contains("%"), lang + " 战斗实值与静态说明分开");
				}
			} finally {
				Messages.setup(old);
			}
			Buff.prolong(hero, Degrade.class, 5f);
			int bonus = 20 + sword.buffedLvl() * 4;
			h.check(bonus < 36 && hero.defenseSkill(rat) == 25 + bonus / 4 && fog.desc().contains(bonus + "%"),
					"降级时描述和判定使用同一有效等级");
			Buff.detach(hero, Degrade.class);
			hero.belongings.setWeapon(new Sword());
			h.check(hero.currentEvasion() == 25 && hits(rat, hero) == before, "换下雾剑没有额外闪避");
			hero.belongings.setWeapon(sword);
			h.check(hero.currentEvasion() == 34, "换回时仍有雾影");
			LostInventory lost = Buff.affect(hero, LostInventory.class);
			h.check(hero.currentEvasion() == 25 && fog.iconTextDisplay().isEmpty(), "背包遗失时雾影不生效");
			lost.detach();
			Random.pushGenerator(481L);
			try {
				h.require(!rat.attack(hero, 1f, 0, 0f), "近战落空");
				Invisibility cloak = hero.buff(Invisibility.class);
				h.check(cloak != null && cloak.cooldown() == 1f,
						"近战闪避只触发一次隐身，实测时长 " + (cloak == null ? 0 : cloak.cooldown()));
				Buff.detach(hero, Invisibility.class);
			} finally {
				Random.popGenerator();
			}
			rat.destroy();
		});
		h.saveAndReload();
		h.world("存档与到期", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.buff(ActBless.class) != null && hero.currentEvasion() == 34, "读档后雾影有效且只算一次");
			Buff.detach(hero, ActBless.class);
			h.check(hero.currentEvasion() == 25, "雾影到期恢复原闪避");
			hero.defenseVerb();
			h.check(hero.buff(Invisibility.class) != null && hero.buff(Invisibility.class).cooldown() == 1f,
					"仅调用闪避反馈的法术也触发一回合隐身");
			Buff.detach(hero, Invisibility.class);
			hero.belongings.setWeapon(new Sword());
			hero.defenseVerb();
			h.check(hero.buff(Invisibility.class) == null, "换剑后闪避不再隐形");
		});
		DwarfMech mech = h.spawn(new DwarfMech(), Arena.c(10, 14));
		h.world("闪避勾爪", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.setWeapon(new FogSword());
			Reflect.set(hero, "defenseSkill", Char.INFINITE_EVASION);
			mech.fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(mech, mech.fieldOfView);
			Reflect.set(mech, "aim", hero.pos);
			Reflect.call(mech, "hook", new Class[]{});
			h.check(hero.buff(Invisibility.class) != null, "勾爪落空也能隐身");
			Buff.detach(hero, Invisibility.class);
			Reflect.set(hero, "defenseSkill", 25);
			mech.destroy();
		});
		GnollKing king = h.spawn(new GnollKing(), Arena.c(8, 10));
		int hp = h.get(() -> Dungeon.hero.HP);
		h.input("豺狼王突进命中", () -> {
			Reflect.set(king, "leapPos", Arena.c(12, 10));
			king.HUNTING.act(true, false);
		});
		h.require(h.waitUntil(() -> king.pos == Arena.c(12, 10), 180), "突进落地");
		h.check(h.get(() -> Dungeon.hero.HP < hp && Dungeon.hero.buff(Invisibility.class) == null),
				"被突进打伤不显示闪避也不凭空隐身");
	}
}
