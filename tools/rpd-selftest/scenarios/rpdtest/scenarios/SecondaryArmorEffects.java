package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.*;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SecondaryArmorEffects implements Scenario {
	public String describe() { return "次要护甲的攻防触发、力量限制与法杖增伤"; }

	private static void hit(H h, Char victim, DamageType type, Char attacker, Object source, int expected, String label) {
		int before = victim.HP;
		victim.damage(DamageInfo.of(80, type, attacker, source));
		int actual = before - victim.HP;
		h.check(actual == expected, label + " 实扣 " + actual + "，预期 " + expected);
	}

	public void run(H h) {
		Arena.start(h);
		Rat rat = h.spawn(new Rat() {
			@Override public int drRoll() { return 0; }
		}, Arena.c(13, 10));
		Rat other = Arena.dummy(h, Arena.c(14, 11));
		h.world("逐项结算", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.armor = null;
			hero.belongings.weapon = null;
			hero.STR = 30;
			hero.HP = hero.HT = rat.HP = rat.HT = 5000;
			Reflect.set(hero, "defenseSkill", 17);
			int evasion = hero.defenseSkill(rat);
			int base = hero.drRoll();
			InfusedArmband hidden = new InfusedArmband();
			hero.STR = 10;
			String unknown = hidden.desc();
			hidden.upgrade();
			h.check(hidden.STRReq() == 10 && unknown.equals(hidden.desc())
					&& unknown.contains(Messages.get(hidden, "strength_unknown"))
					&& !unknown.contains(Messages.get(hidden, "strength_penalty")), "未鉴定时提示可能过重，不透露达标与否");
			hidden.identify(false);
			h.check(!hidden.desc().contains(Messages.get(hidden, "strength_unknown"))
					&& !hidden.desc().contains(Messages.get(hidden, "strength_penalty")), "鉴定后达标不再提示");
			hero.belongings.secondaryArmor = new BlackBelt();
			hero.belongings.secondaryArmor.identify(false);
			hero.belongings.secondaryArmor.blockMin = hero.belongings.secondaryArmor.blockMax = 3;
			String penalty = Messages.get(hero.belongings.secondaryArmor, "strength_penalty");
			h.check(!penalty.contains("80%"), "不再宣称按比例降低闪避");
			for (int deficit : new int[]{0, 1, 2, 9}) {
				hero.STR = hero.belongings.secondaryArmor.STRReq() - deficit;
				h.check(hero.drRoll() == base + 3, "力量缺口 " + deficit + "，次甲仍正常格挡");
				int expected = Math.max(0, evasion - 2 * deficit);
				h.check(hero.defenseSkill(rat) == expected && hero.currentEvasion() == expected,
						"每缺一点力量扣两点闪避，最低为零，缺口 " + deficit);
				h.check(hero.belongings.secondaryArmor.desc().contains(penalty) == (deficit > 0), "力量不足才显示代价");
			}
			hero.STR = hero.belongings.secondaryArmor.STRReq() - 2;
			Buff.affect(hero, Quarterstaff.DefensiveStance.class, 1f);
			h.check(hero.defenseSkill(rat) == 3 * evasion - 4, "次甲的固定扣减不随防御姿态倍增");
			Buff.detach(hero, Quarterstaff.DefensiveStance.class);
			h.check(hero.attackProc(rat, 80) == 80 && rat.buff(Cripple.class) == null, "未达标时不触发黑带");
			hero.belongings.secondaryArmor.level(2);
			h.check(hero.defenseSkill(rat) == evasion - 2 && hero.attackProc(rat, 80) == 80, "次甲 +2 仍缺一点力量");
			hero.belongings.secondaryArmor.upgrade();
			h.check(hero.defenseSkill(rat) == evasion && hero.attackProc(rat, 80) > 80, "次甲 +3 正好达标，闪避与增伤恢复");
			Buff.detach(rat, Cripple.class);
			hero.belongings.secondaryArmor.level(0);
			hero.STR = 30;
			h.check(hero.defenseSkill(rat) == evasion, "力量恢复时闪避立即恢复");
			h.check(hero.attackProc(rat, 80) == 82 && rat.buff(Cripple.class) != null, "黑带空手加伤并残废");
			hero.belongings.secondaryArmor = new ChampionBelt();
			h.check(hero.attackProc(rat, 80) == 80, "冠军腰带不增伤普通怪");
			rat.properties.add(Char.Property.MINIBOSS);
			h.check(hero.attackProc(rat, 80) == 88, "冠军腰带增伤小头目");
			rat.properties.remove(Char.Property.MINIBOSS);
			Buff.affect(rat, ChampionEnemy.Blessed.class);
			h.check(hero.attackProc(rat, 80) == 88, "冠军腰带增伤精英");
			Buff.detach(rat, ChampionEnemy.Blessed.class);
			hero.belongings.secondaryArmor = new ShiningGloves();
			hit(h, rat, DamageType.MAGICAL, hero, hero, 125, "双方满血时两次增伤");
			hit(h, rat, DamageType.MAGICAL, hero, hero, 100, "仅自身满血增伤");
			hero.HP--;
			hit(h, rat, DamageType.MAGICAL, hero, hero, 80, "双方残血无加成");
			hero.belongings.secondaryArmor = new TridentGauntlet();
			for (DamageType type : new DamageType[]{DamageType.FIRE, DamageType.FROST, DamageType.LIGHTNING}) {
				hit(h, rat, type, hero, hero, 96, "三叉戟护手 " + type);
			}
			hit(h, rat, DamageType.PHYSICAL, hero, hero, 56, "三叉戟物理减伤");
			hit(h, rat, DamageType.PHYSICAL_NO_ARMOR, hero, hero, 56, "三叉戟穿甲减伤");
			hit(h, rat, DamageType.FIRE, other, other, 80, "三叉戟不影响其他来源");
			hero.belongings.secondaryArmor = new GriffinEye();
			hit(h, rat, DamageType.LIGHTNING, other, other, 100, "狮鹫之眼增幅其他来源的闪电");
			hero.STR = 1;
			hit(h, rat, DamageType.LIGHTNING, hero, hero, 80, "力量不足禁用增伤");
			hero.STR = 30;
			hero.belongings.secondaryArmor = new Greaves() {
				@Override public int DRMin() { return 0; }
				@Override public int DRMax() { return 0; }
			};
			hit(h, hero, DamageType.PHYSICAL, other, other, 72, "护胫甲物理减伤");
			hit(h, hero, DamageType.MAGICAL, other, other, 80, "护胫甲不减魔法");
			hero.belongings.secondaryArmor = new ThePure();
			hit(h, hero, DamageType.MAGICAL, other, other, 78, "纯洁者无状态减伤");
			hit(h, hero, DamageType.HUNGER, null, Hunger.class, 80, "纯洁者不能抵消饥饿");
			Buff.affect(hero, Cripple.class, 3);
			hit(h, hero, DamageType.MAGICAL, other, other, 80, "纯洁者有状态不减伤");
			Buff.detach(hero, Cripple.class);
			hero.belongings.secondaryArmor = new WebBelt();
			hit(h, rat, DamageType.POISON, other, other, 92, "蛛网腰带增幅其他来源的毒素");
			Random.pushGenerator(17L);
			try {
				for (int n = 0; n < 32 && Blob.volumeAt(hero.pos, Web.class) == 0; n++) {
					hero.damage(DamageInfo.of(1, DamageType.PHYSICAL, other, other));
				}
				h.check(Blob.volumeAt(hero.pos, Web.class) > 0, "受物理攻击触发蛛网");
			} finally {
				Random.popGenerator();
			}
			hero.belongings.secondaryArmor = new InfusedArmband();
			hit(h, rat, DamageType.MAGICAL, hero, new WandOfMagicMissile(), 80, "触发灌能的法杖不吃本次增伤");
			h.check(hero.shielding() == 2, "灌能提供护盾");
			hit(h, rat, DamageType.MAGICAL, hero, hero, 81, "灌能后续伤害");
		});
	}
}
