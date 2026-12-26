package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.damage.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.*;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.DualDuelDaggers;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Category;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Form;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class WeaponMatchups implements Scenario {
	public String describe() { return "武器类别、物理强中弱、混合伤害、护盾和极值"; }

	private DamageInfo packet(Weapon weapon, DamageType type) {
		return new DamageInfo(40, type, Dungeon.hero, weapon, Dungeon.hero);
	}

	private void hit(H h, Mob m, DamageInfo info, int expected) {
		int before = m.HP;
		m.damage(info);
		h.check(before - m.HP == expected, info.getType() + " 预期 " + expected + " 实际 " + (before - m.HP));
	}

	public void run(H h) {
		Arena.start(h);
		int[] mixed = {FloatingText.BURNING, FloatingText.PHYS_DMG};
		int[] icons = FloatingText.weaponIcons(mixed, Form.SLASH, 1f, 0);
		int[] simple = FloatingText.weaponIcons(new int[]{FloatingText.PHYS_DMG}, Form.SLASH, 1f, 0);
		h.check(icons.length == simple.length + 1 && icons[icons.length-1] == FloatingText.BURNING
				&& icons[icons.length-2] == simple[simple.length-1] && simple[simple.length-1] != FloatingText.PHYS_DMG,
				"混合伤害中斩击替代白剑并保留火焰");
		h.check(FloatingText.weaponIcons(mixed, null, 1f, 0)[1] == FloatingText.PHYS_DMG,
				"没有攻击类型时保留白剑");
		for (int special : new int[]{FloatingText.PHYS_DMG_NO_BLOCK, FloatingText.CRIT, FloatingText.CRIT_NO_BLOCK}) {
			icons = FloatingText.weaponIcons(new int[]{special}, Form.SLASH, 1f, 0);
			h.check(icons[icons.length-1] == special, "保留特殊图标 " + special);
		}
		Skeleton bone = h.spawn(new Skeleton(), Arena.c(7, 9));
		Skeleton weak = h.spawn(new Skeleton(), Arena.c(13, 9));
		Skeleton normal = h.spawn(new Skeleton(), Arena.c(10, 8));
		Spear spear = new Spear();
		Mace mace = new Mace();
		Sword sword = new Sword();
		h.world("同一基础伤害", () -> {
			for (Mob m : new Mob[]{bone, weak, normal}) {
				m.HP = m.HT = 2000;
				m.state = m.PASSIVE;
			}
			hit(h, bone, packet(spear, DamageType.PHYSICAL_NO_ARMOR), 30);
			hit(h, normal, packet(sword, DamageType.PHYSICAL_NO_ARMOR), 40);
			hit(h, weak, packet(mace, DamageType.PHYSICAL_NO_ARMOR), 50);
			h.check(WeaponFamily.of(new ThrowingSpear()) == WeaponFamily.SPEAR, "投矛按枪矛处理");
			checkCategory(h, Category.HAMMER, Form.STRIKE, new ThrowingHammer(), new Mace(),
					new WarHammer(), new EchoplexHammer(), new Bolas(), new ThrowingClub());
			checkCategory(h, Category.SCYTHE, Form.SLASH, new Scythe(), new Sickle(), new WarScythe(), new SilentPriceBlade());
			checkCategory(h, Category.SCYTHE, Form.STRIKE, new LockChain());
			checkCategory(h, Category.BLADE, Form.SLASH, new Glaive(), new KillBoatSword(), new CircleSword(), new HeadCleaver());
			checkCategory(h, Category.BLADE, Form.STRIKE, new Taijutsu());
			checkCategory(h, Category.BLADE, Form.PIERCE, new PaperCutter(), new Dagger());
			checkCategory(h, Category.SWORD, Form.PIERCE, new DualDuelDaggers());
			checkCategory(h, Category.OTHER, Form.STRIKE, new Spanner(), new Waterwheel());
			h.check(WeaponFamily.of(new DimensionalRipper()) == WeaponFamily.BLADE, "继承弯刀类别");
			h.check(WeaponFamily.of(new SpiritBow().new SpiritArrow()) == WeaponFamily.ARROW, "灵能弓箭矢");
			h.check(WeaponFamily.SPEAR.category() != WeaponFamily.CROSSBOW.category(), "长枪与火枪分开");
			checkCategory(h, Category.FIREARM, Form.STRIKE, new HolyDecree(), new HeavyCannon());
			checkCategory(h, Category.WHIP, Form.STRIKE, new Whip(), new Flail());
			checkCategory(h, Category.OTHER, Form.PIERCE, new Katar());
			h.check(WeaponFamily.THRUSTING_SWORD.category() == WeaponFamily.Category.SWORD
					&& WeaponFamily.THRUSTING_SWORD.form == WeaponFamily.Form.PIERCE, "刺剑归剑仍突刺");
			for (WeaponFamily.Category category : WeaponFamily.Category.values()) {
				h.check(!category.label().contains("!!!"), "武器类别 " + category);
			}
			h.check(spear.info().contains(WeaponFamily.Form.PIERCE.label()), "武器说明");
			h.check(WeaponMatchup.of(bone).description().contains("25%"), "怪物强弱说明");
		});
		h.frames(5);
		h.screenshot("weapon-30-40-50");
		h.world("物理分量与边界", () -> {
			hit(h, bone, packet(new PaperCutter(), DamageType.PHYSICAL_NO_ARMOR), 30);
			hit(h, bone, packet(mace, DamageType.MAGICAL), 40);
			hit(h, bone, packet(spear, DamageType.TRUE), 40);
			hit(h, bone, packet(mace, DamageType.BLEEDING), 40);
			hit(h, bone, packet(null, DamageType.PHYSICAL_NO_ARMOR), 40);
			hit(h, bone, DamageInfo.of(40, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero, spear), 30);
			hit(h, bone, packet(mace, DamageType.PHYSICAL_NO_ARMOR).setMixedDamage(
					new MixedDamage().add(DamageType.PHYSICAL_NO_ARMOR, 0.5f).add(DamageType.MAGICAL, 0.5f)), 45);
			Buff.affect(bone, Barrier.class).setShield(12);
			hit(h, bone, packet(spear, DamageType.PHYSICAL_NO_ARMOR), 18);
			bone.alignment = Char.Alignment.ALLY;
			hit(h, bone, packet(mace, DamageType.PHYSICAL_NO_ARMOR), 40);
			bone.alignment = Char.Alignment.ENEMY;
			h.check(WeaponMatchup.factor(new Rat(), packet(mace, DamageType.PHYSICAL), DamageType.PHYSICAL) == 1f, "普通目标中性");
			h.check(WeaponMatchup.factor(Dungeon.hero, packet(mace, DamageType.PHYSICAL), DamageType.PHYSICAL) == 1f, "英雄不受影响");
			Weapon[] weapons = {mace, sword, spear};
			for (Mob m : new Mob[]{new Skeleton(), new Crab(), new Guard(), new Brute(), new Snake(), new Swarm()}) {
				int bits = 0;
				for (Weapon w : weapons) {
					float f = WeaponMatchup.factor(m, packet(w, DamageType.PHYSICAL), DamageType.PHYSICAL);
					bits |= f == 1.25f ? 4 : f == 1 ? 2 : f == 0.75f ? 1 : 0;
				}
				h.check(bits == 7, m.name() + " 三档齐全");
			}
			Dungeon.hero.belongings.weapon = mace;
			Dungeon.hero.belongings.thrownWeapon = new ThrowingSpear();
			DamageInfo thrown = AttackBundle.build(Dungeon.hero, bone, 40, false, 1, 1, 0);
			h.check(WeaponMatchup.factor(bone, thrown, thrown.getType()) == 0.75f, "投掷时按投矛而非装备的锤");
			Dungeon.hero.belongings.thrownWeapon = null;
			Random.pushGenerator(2519);
			try {
				DamageResult result = bone.applyDamage(packet(mace, DamageType.PHYSICAL));
				h.check(result.hpDamage == Math.round((40-result.armorBlocked)*1.25f), "护甲之后结算倍率");
			} finally {
				Random.popGenerator();
			}
			h.check(WeaponMatchup.of(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing())
					== WeaponMatchup.NEUTRAL, "双王平衡保持独立");
			h.check(AttackBundle.build(Dungeon.hero, bone, 40, false, 1, 1, 0).getSourceItem() == mace, "实战来源武器");
			Random.pushGenerator(761);
			try {
				int flags = 0;
				for (int i=0; i<200; i++) {
					mace.damageRoll(Dungeon.hero);
					flags |= 1 << (mace.takeRollEdge()+1);
				}
				h.check(flags == 7 && mace.takeRollEdge() == 0, "掷骰极值只记录一次");
				for (Weapon arrow : new Weapon[]{new SpiritBow().new SpiritArrow(), new CompositeCrossbow().new CrossbowArrow()}) {
					int extremes = 0;
					for (int i=0; i<250; i++) {
						arrow.damageRoll(Dungeon.hero);
						extremes |= 1 << (arrow.takeRollEdge()+1);
					}
					h.check(extremes == 7, "箭矢掷骰极值");
				}
			} finally {
				Random.popGenerator();
			}
		});
		h.frames(100);
		h.world("极值图标", () -> {
			DamageInfo low = packet(spear, DamageType.PHYSICAL_NO_ARMOR);
			low.weaponRollEdge = -1;
			hit(h, bone, low.copy(), 30);
			DamageInfo high = packet(mace, DamageType.PHYSICAL_NO_ARMOR);
			high.weaponRollEdge = 1;
			hit(h, weak, high.copy(), 50);
		});
		h.frames(5);
		h.screenshot("weapon-rolls");
		h.frames(100);
		h.world("怪物说明", () -> GameScene.show(new WndInfoMob(bone)));
		h.frames(5);
		h.screenshot("weapon-description");
		h.closeInfoWindows();
		h.world("镰刀说明", () -> GameScene.show(new WndInfoItem(new Scythe())));
		h.frames(5);
		h.screenshot("scythe");
		h.closeInfoWindows();
		h.world("锤子说明", () -> GameScene.show(new WndInfoItem(new WarHammer())));
		h.frames(5);
		h.screenshot("hammer");
	}

	private void checkCategory(H h, Category category, Form form, Weapon... weapons) {
		for (Weapon weapon : weapons) {
			WeaponFamily family = WeaponFamily.of(weapon);
			h.check(family != null && family.category() == category && family.form == form
					&& weapon.info().contains(category.label()), weapon.getClass().getSimpleName() + " 分类和伤害形式");
		}
	}
}
