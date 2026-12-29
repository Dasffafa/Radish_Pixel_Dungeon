package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipmentTransmuter;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Masamune;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Masamune.MasamuneBless;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Meteor.MeteorBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MasamuneBlessing implements Scenario {

	public String describe() {
		return "正宗的祝福、武器增伤、诅咒换装、临时赐福与流星图鉴";
	}

	private static class HitCounter extends Kinetic {
		int hits;

		@Override
		public int proc(Weapon weapon, Char attacker, Char defender, int damage) {
			hits++;
			return super.proc(weapon, attacker, defender, damage);
		}
	}

	private static class Roll extends Rat {
		static boolean matches(Hero hero, Char enemy, int value) {
			return modifiedAccuracy(hero, 100) == value && modifiedEvasion(hero, enemy, 100) == value;
		}
	}

	private void verifyWords(H h) {
		Languages old = Messages.lang();
		try {
			for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
				Messages.setup(lang);
				boolean zh = lang == Languages.CHINESE;
				String text = new MasamuneBless().journalDesc();
				h.check(text.contains("25%") && text.contains(zh ? "眩晕" : "vertigo")
						&& text.contains(zh ? "幻惑" : "hex"), lang + " 正宗的祝福与免疫");
				MeteorBuff meteor = new MeteorBuff();
				String journal = meteor.journalDesc(), active = meteor.desc();
				h.check(journal.contains(zh ? "流星" : "meteor") && journal.contains(zh ? "漂浮" : "levitation")
						&& journal.contains(zh ? "坠落" : "falling") && journal.contains("50%")
						&& !journal.contains("%%") && !journal.contains("%s"), lang + " 流星余势的来源和效果");
				String timer = zh ? "剩余" : "remaining";
				h.check(!journal.contains(timer) && active.contains(timer)
						&& active.contains("50%") && !active.contains("%%") && !active.contains("%s"),
						lang + " 剩余时间仅在身上显示");
			}
		} finally {
			Messages.setup(old);
		}
	}

	public void run(H h) {
		Arena.start(h);
		Skeleton skeleton = h.spawn(new Skeleton(), Arena.c(11, 10));
		Succubus demon = h.spawn(new Succubus(), Arena.c(12, 10));
		Rat rat = Arena.dummy(h, Arena.c(8, 10));
		h.world("换装与结算", () -> {
			verifyWords(h);
			Hero hero = Dungeon.hero;
			Masamune blade = new Masamune();
			hero.belongings.setWeapon(new Sword());
			hero.belongings.weapon.cursed = true;
			h.require(blade.collect(), "取得正宗");
			h.check(!blade.doEquip(hero) && hero.buff(MasamuneBless.class) == null
					&& Roll.matches(hero, rat, 100), "装备失败没有赐福");
			hero.belongings.weapon.cursed = false;
			h.require(blade.doEquip(hero), "解除诅咒后装备");
			h.check(Roll.matches(hero, rat, 125) && hero.buff(Bless.class) == null, "常驻赐福作用于攻防");
			h.check(!new Hex().attachTo(hero) && !new Vertigo().attachTo(hero), "免疫幻惑和眩晕");
			for (Char enemy : new Char[]{skeleton, demon, rat}) {
				enemy.HT = enemy.HP = 200;
				int damage = blade.proc(hero, enemy, 20);
				h.check(damage == (enemy == rat ? 20 : 27) && enemy.HP == 200,
						enemy.getClass().getSimpleName() + " 仅修正武器伤害，无额外扣血");
			}
			HitCounter kinetic = new HitCounter();
			blade.enchant(kinetic);
			float before = Reflect.get(blade, "usesLeftToID");
			h.require(hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY), "用正宗近战命中");
			h.check(kinetic.hits == 1 && hero.buff(Kinetic.KineticTracker.class) != null,
					"正宗触发一次恒动附魔");
			h.check(Reflect.<Float>get(blade, "usesLeftToID") < before, "正常命中推进武器鉴定");
			blade.enchant(null);
			Buff.detach(hero, Kinetic.KineticTracker.class);
			blade.cursed = true;
			h.check(!blade.doUnequip(hero, true) && hero.buff(MasamuneBless.class) != null,
					"卸下失败保留祝福");
			blade.cursed = false;
			hero.belongings.armor = new ClothArmor();
			hero.talents.get(2).put(Talent.GIFT, 4);
			h.check(blade.buffedLvl() == 7 && hero.belongings.armor.buffedLvl() == 7, "神赐之礼识别正宗");
			Bless timed = Buff.prolong(hero, Bless.class, 10f);
			h.check(Roll.matches(hero, rat, 125) && blade.buffedLvl() == 7, "临时赐福不叠加");
			h.check(blade.doUnequip(hero, true) && hero.buff(MasamuneBless.class) == null
					&& hero.buff(Bless.class) == timed && Roll.matches(hero, rat, 125), "卸刀不移除临时赐福");
			timed.detach();
			hero.talents.get(2).remove(Talent.GIFT);
			h.check(Roll.matches(hero, rat, 100), "临时赐福用尽后恢复");
			hero.belongings.setWeapon(new Sword());
			h.check(blade.equipSecondary(hero) && hero.buff(MasamuneBless.class) != null,
					"装备到副手也有祝福");
			LostInventory lost = Buff.affect(hero, LostInventory.class);
			h.check(hero.buff(MasamuneBless.class) == null && !Bless.activeOn(hero),
					"遗失的武器不提供赐福");
			lost.detach();
			h.check(hero.buff(MasamuneBless.class) != null, "找回装备后恢复");
			EquipmentTransmuter.replaceEquipped(hero, blade, new Sword());
			h.check(hero.buff(MasamuneBless.class) == null && !Bless.activeOn(hero), "副手被替换后移除");
			hero.belongings.setWeapon(new Masamune());
			Buff.detach(hero, MasamuneBless.class);
		});
		h.waitReady();
		h.saveAndReload();
		h.world("旧存档缺少或残留正宗的祝福", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.buffs(MasamuneBless.class).size() == 1 && Bless.activeOn(hero),
					"缺失状态的装备读档后补回一次");
			hero.belongings.setWeapon(new Sword());
			Buff.affect(hero, MasamuneBless.class);
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.buff(MasamuneBless.class) == null
				&& !Bless.activeOn(Dungeon.hero)), "旧档无正宗时清理残留的祝福");
	}
}
