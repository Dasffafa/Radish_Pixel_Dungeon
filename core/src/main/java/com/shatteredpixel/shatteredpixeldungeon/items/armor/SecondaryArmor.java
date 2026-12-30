/*
 * Radish Pixel Dungeon
 *
 * 次要护甲：穿在主要护甲之外的一件附加装备，只提供少量格挡，并附带一个特殊效果。
 * 它不是 Armor 的子类，所以刻印、附魔、强化符石的选择器都选不中它；能用升级卷轴强化。
 * 等级直接用 Item.level，存读档也走 Item 的 "level" 键：早期版本自己另存过一个同名键，
 * 老存档读进来落在同一个字段上，不需要额外兼容。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.InfusedArmbandBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;

public abstract class SecondaryArmor extends EquipableItem {

	private final ArmorIdentification identification = new ArmorIdentification();

	public int tier;
	public int blockMin;
	public int blockMax;
	public int strReq;

	protected SecondaryArmor(int tier, int blockMin, int blockMax, int strReq) {
		this.tier = tier;
		this.blockMin = blockMin;
		this.blockMax = blockMax;
		this.strReq = strReq;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		identification.store(bundle);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		identification.restore(bundle);
	}

	@Override
	public void reset() {
		super.reset();
		identification.reset();
	}

	public void onHit(Hero hero) {
		identification.onHit(this, hero);
	}

	@Override
	public void onHeroGainExp(float levelPercent, Hero hero) {
		identification.onExp(this, hero, levelPercent);
	}

	public boolean readyToIdentify() {
		return !isIdentified() && identification.ready();
	}

	@Override
	public SecondaryArmor upgrade() {
		cursed = false;
		super.upgrade();
		return this;
	}

	private int kingBonus() {
		Hero hero = Dungeon.hero;
		return hero != null && isEquipped(hero) ? RingOfKing.updateMultiplier(hero) : 0;
	}

	@Override
	public int buffedLvl() {
		return level() + kingBonus();
	}

	public int DRMin() {
		return DRMin(buffedLvl());
	}

	public int DRMax() {
		return DRMax(buffedLvl());
	}

	public int DRMin(int lvl) {
		return blockMin + (tier >= 4 ? Math.max(0, lvl) : 0);
	}

	public int DRMax(int lvl) {
		return blockMax + Math.max(0, lvl) * (tier == 5 ? 2 : 1);
	}

	public int STRReq() {
		return STRReq(gearLevel(LevelUse.STRENGTH)) + itemStrengthModifier();
	}

	public int STRReq(int lvl) {
		return strengthForLevel(strReq, lvl);
	}

	public int itemStrengthModifier() {
		Hero hero = Dungeon.hero;
		return hero != null && isEquipped(hero) ? RingOfKing.strengthModifier(hero) : 0;
	}

	@Override
	public boolean isUpgradable() {
		return true;
	}

	@Override
	public int value() {
		int price = 20 * tier * (1 + Math.max(0, visiblyUpgraded()));
		return cursedKnown && cursed ? price / 2 : price;
	}

	@Override
	public boolean isEquipped(Hero hero) {
		return hero.belongings.secondaryArmor() == this;
	}

	@Override
	public boolean doEquip(Hero hero) {
		if (hero.belongings.secondaryArmor == this) return false;
		if (hero.buff(Muramasa.MuramasaMania.class) != null) {
			GLog.n(Messages.get(Muramasa.MuramasaMania.class, "mania"));
			return false;
		}

		// 先为换下的护甲腾出背包格，换装被诅咒阻止时再把新护甲放回去。
		detach(hero.belongings.backpack);
		SecondaryArmor old = hero.belongings.secondaryArmor;
		if (old != null && !old.doUnequip(hero, true, false)) {
			collect(hero.belongings.backpack);
			return false;
		}
		hero.belongings.secondaryArmor = this;
		Catalog.setSeen(getClass());
		cursedKnown = true;
		if (cursed) {
			equipCursed(hero);
			GLog.n(Messages.get(Armor.class, "equip_cursed"));
		}
		activate(hero);
		Talent.onItemEquipped(hero, this);
		hero.spendAndNext(timeToEquip(hero));
		return true;
	}

	@Override
	public boolean doUnequip(Hero hero, boolean collect, boolean single) {
		if (hero.belongings.secondaryArmor != this || !super.doUnequip(hero, collect, single)) return false;
		hero.belongings.secondaryArmor = null;
		return true;
	}

	/**
	 * 怪物受到任意来源的伤害、进入伤害管线之前，由 Mob.damage 调用一次。
	 * 攻击方一侧的修正钩子目前只有普通攻击会走，法杖、投掷物与持续伤害都不经过，
	 * 所以「不分来源」的次要护甲效果只能在受伤入口上挂修正器。
	 */
	public static void procMobDamage(Mob target, DamageInfo info) {
		Hero hero = Dungeon.hero;
		if (hero == null) return;

		// 灌能臂缠留下的增伤挂在英雄身上，换下臂缠后仍在持续，所以不看当前穿着。
		// 必须先于下面的护甲钩子结算：触发增伤的那一发法杖伤害自己吃不到加成。
		if (info.getAttacker() == hero) {
			InfusedArmbandBuff boost = hero.buff(InfusedArmbandBuff.class);
			if (boost != null) info.addPreFinalAddModifier(boost.bonus(), "infused armband bonus");
		}

		SecondaryArmor armor = hero.belongings.secondaryArmor();
		if (armor != null && hero.STR() >= armor.STRReq()) {
			armor.onMobDamaged(hero, target, info);
		}
	}

	/**
	 * 本件护甲对「怪物受到的一次伤害」的修正或触发，只在已装备且力量达标时调用。
	 * 伤害不一定来自英雄（陷阱、盟友、怪物互伤都会进来），要限定来源的子类自己判断 info.getAttacker()。
	 */
	protected void onMobDamaged(Hero hero, Mob target, DamageInfo info) {
	}

	/**
	 * 效果描述里要显示的当前等级数值，按顺序对应 effect_desc 里的 %d。
	 * 子类覆写；没有数值的子类保持空数组。
	 */
	public Object[] effectArgs() {
		return new Object[0];
	}

	@Override
	public String desc() {
		StringBuilder sb = new StringBuilder();
		// 未鉴定时按同种原品描述格挡和特效，实际结算仍使用穿戴中的护甲。
		SecondaryArmor shown = levelKnown ? this : Reflection.newInstance(getClass());
		sb.append(Messages.get(this, levelKnown ? "base_desc" : "typical_desc",
				tier, shown.DRMin(), shown.DRMax(), shown.STRReq()));
		String growth = tier < 4 ? "growth_max" : tier == 4 ? "growth_both" : "growth_split";
		sb.append(" ").append(Messages.get(this, growth));
		// 力量不足那段只在真的不满足力量需求时显示
		if (Dungeon.hero != null && Dungeon.hero.STR() < shown.STRReq()) {
			sb.append("\n\n").append(Messages.get(this, levelKnown ? "strength_penalty" : "strength_unknown"));
		}
		sb.append("\n\n");
		sb.append(Messages.get(this, "flavor"));
		sb.append("\n\n");
		sb.append(Messages.get(this, "effect_desc", shown.effectArgs()));
		if (levelKnown && level > 0) {
			sb.append("\n\n").append(Messages.get(this, "level_desc", level));
		}
		if (cursedKnown && cursed) {
			boolean worn = Dungeon.hero != null && isEquipped(Dungeon.hero);
			sb.append("\n\n").append(Messages.get(Armor.class, worn ? "cursed_worn" : "cursed"));
		} else if (cursedKnown && !levelKnown) {
			sb.append("\n\n").append(Messages.get(Armor.class, "not_cursed"));
		}
		return sb.toString();
	}
}
