package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.SpellVulnerable;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Collections;
import java.util.LinkedHashSet;

public class UnidentifiedWeapons implements Scenario {
	public String describe() { return "未鉴定近战武器的特效、技能和快捷栏不能反推强化等级"; }

	private String summary(MeleeWeapon item) {
		String ability = Reflect.method(item.getClass(), "abilityInfo").getDeclaringClass() == MeleeWeapon.class
				? "" : item.abilityInfo();
		// 三件未投放的旧物品没有物品描述，仍检查它们的数值入口。
		String info = item instanceof Crowbar || item instanceof DirkOfB || item instanceof KnightGS
				? item.statsInfo() + "|" + item.traitsInfo() : item.displayInfo();
		return item.toString() + "|" + info + "|" + ability
				+ "|" + item.status() + "|" + item.special();
	}

	private void compare(H h, MeleeWeapon item, boolean equipped) {
		Hero hero = Dungeon.hero;
		hero.belongings.weapon = equipped ? item : null;
		item.levelKnown = false;
		item.cursedKnown = equipped;
		item.level(0);
		String base = summary(item);
		for (int level : new int[]{2, 3, 10}) {
			item.level(level);
			String current = summary(item);
			h.check(base.equals(current) && !item.levelKnown && item.trueLevel() == level,
					item.getClass().getSimpleName() + (equipped ? " 装备后" : " 背包中") + "未鉴定 +" + level);
		}
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		Rat visible = h.spawn(new Rat(), hero.pos + 1);
		h.world("核对图鉴、非随机掉落和其他可用近战装备", () -> {
			visible.state = visible.PASSIVE;
			Dungeon.level.heroFOV[visible.pos] = true;
			KindOfWeapon original = hero.belongings.weapon;
			Armor armor = hero.belongings.armor;
			LinkedHashSet<Class<?>> types = new LinkedHashSet<>(Catalog.MELEE_WEAPONS.items());
			Collections.addAll(types, Crossbow.class, Shortsword.class, Spear.class, Sword.class,
					AssassinsBlade.class, BattleAxe.class, Crowbar.class, Dirk.class,
					DirkOfB.class, Flail.class, Gauntlet.class, Glaive.class, Greataxe.class, Greatshield.class,
					Greatsword.class, HandAxe.class, HeavyCannon.class, Holyankh.class, JutteChampionWeapon.class,
					Katana.class, KnightGS.class, Longsword.class, Mace.class, MetalCross.class, MultiTool.class,
					PaperCutter.class, Quarterstaff.class, Rapier.class, RoundShield.class, RunicBlade.class, Sai.class,
					Scimitar.class, Sickle.class, SpaceFragment.class, WarHammer.class, WarScythe.class, Whip.class, Yamato.class);
			h.require(types.size() >= 90, "核对近战武器 " + types.size() + " 种");
			h.note("核对近战武器 " + types.size() + " 种");
			for (Class<?> type : types) {
				MeleeWeapon weapon = (MeleeWeapon) Reflection.newInstance(type);
				compare(h, weapon, false);
				compare(h, weapon, true);
			}
			BoneSpear spear = new BoneSpear();
			hero.belongings.weapon = spear;
			spear.level(6);
			BoneSpear.Charger charge = Buff.affect(hero, BoneSpear.Charger.class);
			charge.charges = 4;
			h.check(spear.maxCharges() == 4 && !"4/4".equals(spear.status()) && !spear.info().contains("4/4"),
					"骨矛未鉴定时不通过快捷栏或详情泄露实际充能上限");
			spear.levelKnown = spear.cursedKnown = true;
			h.check("4/4".equals(spear.status()) && spear.info().contains("4/4"), "鉴定后恢复骨矛实际充能");
			charge.detach();
			CircleSword circle = new CircleSword();
			hero.belongings.weapon = circle;
			PlateArmor unknown = new PlateArmor();
			hero.belongings.armor = unknown;
			String before = circle.statsInfo();
			String panel = circle.displayInfo();
			int dmg = circle.max();
			unknown.level(6);
			h.check(before.equals(circle.statsInfo()) && panel.equals(circle.displayInfo()),
					"护甲未鉴定时不泄露转化伤害");
			h.check(circle.max() > dmg, "隐藏说明不影响实际防御转化");
			circle.levelKnown = true;
			String knownPanel = circle.displayInfo();
			unknown.level(3);
			h.check(knownPanel.equals(circle.displayInfo()), "轮刃已鉴定时也不暴露护甲强化");
			unknown.levelKnown = true;
			h.check(!before.equals(circle.statsInfo()), "护甲等级已知时显示转化数值");
			hero.belongings.armor = armor;

			Morello book = new Morello();
			hero.belongings.weapon = book;
			Morello.MorelloCabala cabala = Buff.affect(hero, Morello.MorelloCabala.class);
			cabala.updateMaxCharge(hero);
			String chargeText = cabala.desc();
			book.level(4);
			h.check(!book.levelKnown && !chargeText.equals(cabala.desc()) && cabala.desc().contains("+4")
					&& cabala.buffCharge() == 4, "装备后显示秘典的实际充能加成，不鉴定秘典");
			WandOfMagicMissile wand = new WandOfMagicMissile();
			wand.identify();
			wand.charge(hero);
			wand.updateLevel();
			int cap = wand.maxCharges;
			h.check((wand.curCharges + "/" + cap).equals(wand.status()) && cap == wand.initialCharges() + 4,
					"秘典未鉴定时已鉴定法杖仍显示当前充能和完整上限");
			wand.curChargeKnown = false;
			h.check(("?/" + cap).equals(wand.status()), "充能未知时仍隐藏当前值");
			wand.levelKnown = false;
			h.check(wand.status() == null, "不替法杖自身鉴定等级");
			wand.identify();
			String equipped = cabala.desc();
			book.levelKnown = true;
			h.check((wand.curCharges + "/" + cap).equals(wand.status()), "鉴定秘典不改变法杖的显示");
			wand.stopCharging();
			h.check(equipped.equals(cabala.desc()), "鉴定秘典前后加成显示一致");
			cabala.detach();

			FogSword sword = new FogSword();
			hero.belongings.weapon = sword;
			FogSword.ActBless fog = Buff.affect(hero, FogSword.ActBless.class, 5f);
			String fogText = fog.desc();
			sword.level(4);
			h.check(fogText.equals(fog.desc()), "幻影雾剑未鉴定时隐藏实际闪避加成");
			h.check(fog.iconTextDisplay().isEmpty() && fog.iconFadePercent() == 0, "自身雾影图标不透露持续时间");
			sword.levelKnown = true;
			h.check(!fogText.equals(fog.desc()), "鉴定后恢复闪避加成");
			h.check(!fog.iconTextDisplay().isEmpty(), "鉴定后显示雾影时长");
			fog.detach();
			ReplacePoint points = new ReplacePoint();
			hero.belongings.weapon = points;
			ReplacePoint.PhysicalHitsTracker tracker = Buff.affect(hero, ReplacePoint.PhysicalHitsTracker.class, 1f);
			tracker.updateNextDamage(10, 3, 12, 22);
			h.check(tracker.desc().contains("22") && !tracker.desc().contains("12"), "连击记录只保留已发生的总伤害");
			points.levelKnown = true;
			h.check(tracker.desc().contains("12"), "改锥鉴定后显示实际加成");
			tracker.detach();
			hero.belongings.weapon = original;
		});

		Belladonna flower = new Belladonna();
		h.world("未鉴定颠茄", () -> {
			flower.level(2);
			h.check(!flower.levelKnown && flower.statsInfo().contains("50%") && !flower.statsInfo().contains("84%"),
					"+2 颠茄未鉴定时只显示基础概率");
			h.check(Belladonna.procChance(flower.buffedLvl()) > .83f && Belladonna.procDuration(flower.buffedLvl()) == 7,
					"查看说明不改变实际概率与时长");
		});
		h.input("查看未鉴定物品", () -> GameScene.show(new WndInfoItem(flower)));
		h.frames(4);
		h.screenshot("unknown");
		h.closeWindows();
		h.world("鉴定颠茄", () -> {
			SpellVulnerable effect = Buff.affect(visible, SpellVulnerable.class, 7f);
			effect.setFactor(Belladonna.procFactor(2));
			h.check(effect.desc().contains("47%") && !effect.iconTextDisplay().isEmpty(),
					"未鉴定装备面板只显示基础值，敌方已触发的状态显示实效和回合");
			Bundle data = new Bundle();
			effect.storeInBundle(data);
			SpellVulnerable restored = new SpellVulnerable();
			restored.restoreFromBundle(data);
			h.check(restored.desc().contains("47%"), "读档后保留法术易伤的实际增伤");
			effect.detach();

			Belladonna lastHit = new Belladonna();
			lastHit.level(3);
			Reflect.set(lastHit, "usesLeftToID", 1f);
			Reflect.set(lastHit, "availableUsesToID", 1f);
			lastHit.proc(hero, visible, 1);
			SpellVulnerable actual = visible.buff(SpellVulnerable.class);
			h.check(lastHit.isIdentified() && actual != null && actual.desc().contains("54%"),
					"同一击触发易伤并鉴定时，显示实际增伤");
			flower.identify();
			h.check(flower.statsInfo().equals(Messages.get(flower, "stats_desc", 84,
					Math.round((Belladonna.procFactor(2) - 1f) * 100f), 7f)), "鉴定后显示真实的概率、增伤和时长");
		});
		h.input("查看已鉴定物品", () -> GameScene.show(new WndInfoItem(flower)));
		h.frames(4);
		h.screenshot("identified");
		h.closeWindows();
	}
}
