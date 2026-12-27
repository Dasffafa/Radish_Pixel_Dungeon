package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollShamanKing;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.MixedDamage;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.Cleanse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic.ConservedDamage;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_TwinKingToughness implements Scenario {

	@Override
	public String describe() {
		return "双王坚韧分辨物理和魔法，免疫只挡对应成分，半血能力跨存档只触发一次";
	}

	private Mob boss(Class<? extends Mob> type) {
		return Dungeon.level.mobs.stream().filter(type::isInstance).findFirst().get();
	}

	private void hit(H h, Mob target, DamageInfo info, int expected) {
		int before = target.HP;
		target.damage(info);
		int lost = before - target.HP;
		h.check(lost == expected, target.name() + " " + info.getType() + " 预期扣 " + expected + "，实扣 " + lost);
	}

	private void both(H h, DamageInfo info, int kingLoss, int shamanLoss) {
		Mob king = boss(GnollKing.class), shaman = boss(GnollShamanKing.class);
		king.HP = king.HT;
		shaman.HP = shaman.HT;
		hit(h, king, info, kingLoss);
		hit(h, shaman, info, shamanLoss);
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.setHeroHP(300, 300);
		h.gotoLevel(18, GnollKingBossLevel.class);
		h.world("进入双王战", () -> Dungeon.level.seal());
		h.world("角色施法、非角色物理、暴击和零伤害", () -> {
			// 普通物理不指定攻击者，避免随机护甲掷值干扰对坚韧本身的判断。
			both(h, DamageInfo.of(40, DamageType.PHYSICAL, this), 30, 40);
			both(h, new DamageInfo(40), 30, 40);
			both(h, DamageInfo.of(40, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero), 30, 40);
			both(h, DamageInfo.of(40, DamageType.MAGICAL, Dungeon.hero), 40, 30);
			both(h, DamageInfo.of(40, DamageType.TRUE, Dungeon.hero), 40, 40);
			both(h, DamageInfo.of(15, DamageType.LIGHTNING, this)
					.addFlatModifier(5, "test").setCritical(true, 2f), 40, 30);
			both(h, DamageInfo.of(0, DamageType.MAGICAL, Dungeon.hero), 0, 0);
			both(h, DamageInfo.of(5, DamageType.PHYSICAL_NO_ARMOR, this)
					.addFinalAddModifier(-5, "test"), 0, 0);
		});
		h.world("八点物理与三十二点火焰，免疫火焰后只剩物理部分", () -> {
			DamageInfo mixed = DamageInfo.of(40, DamageType.MIXED, Dungeon.hero).setMixedDamage(
					new MixedDamage().add(DamageType.PHYSICAL_NO_ARMOR, 0.2f).add(DamageType.FIRE, 0.8f));
			both(h, mixed, 38, 32);
			Mob king = boss(GnollKing.class), shaman = boss(GnollShamanKing.class);
			Buff.affect(king, BlobImmunity.class, 5f);
			Buff.affect(shaman, BlobImmunity.class, 5f);
			both(h, mixed, 6, 8);
			h.check(mixed.getDamage() == 40 && mixed.getMixed().percentAt(0) == 0.2f, "原伤害及成分不被改写");
			Buff.detach(king, BlobImmunity.class);
			Buff.detach(shaman, BlobImmunity.class);
			king.HP = shaman.HP = 100;
			hit(h, king, DamageInfo.magical(25, Dungeon.hero), 25);
			hit(h, shaman, DamageInfo.physicalNoArmor(25, Dungeon.hero), 25);
		});
		h.saveAndReload();
		h.world("正好半血尚未激怒，再减一点各触发一次", () -> {
			Mob king = boss(GnollKing.class), shaman = boss(GnollShamanKing.class);
			h.check(!BossHealthBar.isBleeding(king) && !BossHealthBar.isBleeding(shaman), "半血读档不提前亮起激怒标记");
			hit(h, king, DamageInfo.physicalNoArmor(1, Dungeon.hero), 1);
			hit(h, shaman, DamageInfo.magical(1, Dungeon.hero), 1);
			ConservedDamage stored = king.buff(ConservedDamage.class);
			h.check(stored != null && stored.damageBonus() == 30 && shaman.buff(Haste.class) != null,
					"大酋长储存 30 点伤害，大祭司获得极速");
			h.check(king.buff(Cleanse.class) != null && shaman.buff(Cleanse.class) != null, "两位首领都获得净化");
			Buff.detach(king, ConservedDamage.class);
			Buff.detach(shaman, Haste.class);
			king.HP = shaman.HP = 100;
		});
		h.saveAndReload();
		h.world("回血后读档，损失五十点生命时对应伤害乘以 0.675", () -> {
			Mob king = boss(GnollKing.class), shaman = boss(GnollShamanKing.class);
			h.check(BossHealthBar.isBleeding(king) && BossHealthBar.isBleeding(shaman), "已激怒的标记在回血和读档后仍保留");
			hit(h, king, DamageInfo.physicalNoArmor(40, Dungeon.hero), 27);
			hit(h, shaman, DamageInfo.magical(40, Dungeon.hero), 27);
			h.check(king.buff(ConservedDamage.class) == null && shaman.buff(Haste.class) == null, "再次跌破半血不重复储伤或加速");
		});
	}
}
