package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifeLink;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Profane;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Requiem;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

/** 比较同一发死亡凝视，另查经防御处理的魔法攻击和没有施法者的机关。 */
public class ArcanaSpell implements Scenario {
	public String describe() { return "安魂和邪秽对直击法术生效一次，保留持续伤害和机关判定"; }

	private int beam(Eye eye, Hero hero) {
		hero.HP = hero.HT;
		eye.beamCharged = true;
		Reflect.set(eye, "beamCooldown", 0);
		Reflect.set(eye, "beam", new Ballistica(eye.pos, hero.pos, Ballistica.STOP_SOLID));
		Random.pushGenerator(2);
		try {
			eye.deathGaze();
			return hero.HT - hero.HP;
		} finally {
			Random.popGenerator();
		}
	}

	private int take(Hero hero, DamageInfo damage) {
		hero.HP = hero.HT;
		hero.damage(damage);
		return hero.HT - hero.HP;
	}

	private int spell(Hero hero, Char enemy, DamageType type) {
		return take(hero, DamageInfo.of(100, type, enemy, new Warlock.DarkBolt()));
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.setHeroHP(960, 960);
		Eye eye = h.spawn(new Eye(), Arena.c(14, 10));
		h.world("远程法术与承伤", () -> {
			Hero hero = Dungeon.hero;
			Armor armor = hero.belongings.armor();
			armor.identify();
			armor.inscribe(null);
			armor.checkSeal().setGlyph(null);
			int base = beam(eye, hero);
			h.require(base > 0, "大眼激光命中");
			armor.inscribe(new Profane());
			h.check(beam(eye, hero) == Math.round(0.7f * base), "邪秽抵挡已射出的死亡凝视");
			Warlock warlock = new Warlock();
			h.check(spell(hero, warlock, DamageType.MAGICAL) == 70, "邪秽能挡亡灵的暗影弹");
			h.check(spell(hero, eye, DamageType.LIGHTNING) == 70, "直接元素法术也按施法者结算");
			h.check(spell(hero, new Rat(), DamageType.MAGICAL) == 100, "普通施法者不减伤");
			h.check(take(hero, DamageInfo.magical(100, new Eye.DeathGaze())) == 100, "同名机关激光没有恶魔施法者");
			for (DamageType type : new DamageType[]{DamageType.POISON, DamageType.BURNING_STATUS,
					DamageType.DEFERRED, DamageType.TRUE}) {
				h.check(spell(hero, eye, type) == 100, "其他伤害不减免 " + type);
			}
			DamageInfo hit = DamageInfo.of(100, DamageType.MAGICAL, eye, new Eye.DeathGaze());
			int processed = AttackBundle.foldPostProcessing(eye, hero, hit);
			h.check(processed == 70 && take(hero, hit) == 70, "经防御处理的魔法攻击只减免一次");
			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			armor.inscribe(new Requiem());
			int expected = armor.proc(eye, hero, base);
			h.check(expected < Math.round(0.7f * base) && beam(eye, hero) == expected,
					"安魂也按奥术强度抵挡大眼激光");
			h.check(spell(hero, new Wraith(), DamageType.MAGICAL) == 0, "安魂免疫怨灵攻击");
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 0);
			armor.checkSeal().setGlyph(new Profane());
			h.check(spell(hero, warlock, DamageType.MAGICAL) == 51, "未点天赋时不追加纹章减伤");
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 1);
			armor.checkSeal().setGlyph(new Requiem());
			h.check(spell(hero, warlock, DamageType.MAGICAL) == 51, "同名纹章不重复挡法术");
			armor.checkSeal().setGlyph(new Profane());
			h.check(spell(hero, warlock, DamageType.MAGICAL) == 26, "异种纹章按剩余伤害依次结算");
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 2);
			h.check(spell(hero, warlock, DamageType.MAGICAL) == 23, "二级天赋只增强纹章一侧");
			Buff.affect(hero, MagicImmune.class, 5);
			hero.HT = hero.HP = 960;
			h.check(spell(hero, eye, DamageType.MAGICAL) == 0, "魔免仍可独立免疫名单内的法术");
			h.check(take(hero, DamageInfo.of(100, DamageType.MAGICAL, eye, eye)) == 100,
					"魔免期间两枚刻印都不减免名单外的法术");
		});

		Rat guard = Arena.dummy(h, Arena.c(11, 10));
		Wraith wraith = h.spawn(new Wraith(), Arena.c(12, 11));
		h.world("持甲怪物的法术与间接伤害", () -> {
			guard.mobEquipment.armor = new ClothArmor().inscribe(new Requiem());
			int before = guard.HP;
			guard.damage(DamageInfo.of(100, DamageType.MAGICAL, eye, new Eye.DeathGaze()));
			h.check(before - guard.HP == 70, "持甲怪物也能抵挡直接法术");
			LifeLink link = Buff.affect(eye, LifeLink.class);
			link.object = guard.id();
			before = guard.HP;
			int share = LifeLink.shareDamage(eye, 100, DamageType.MAGICAL);
			link.detach();
			h.check(share == 50 && before - guard.HP == 50, "生命联结的另一端不是施法者，实扣 " + (before - guard.HP));

			DamageInfo copy = DamageInfo.indirect(18, DamageType.MAGICAL, eye, link).withResolvedDamage(10);
			h.check(copy.getAttacker() == eye && copy.getSource() == link && copy.getDirectAttacker() == null,
					"调整分摊量时仍能追溯原受害者，不产生新的施法者");

			guard.EXP = 10;
			Dungeon.level.heroFOV[guard.pos] = true;
			before = guard.HP;
			Dungeon.hero.rectorDeadKngithDeadMode = true;
			try {
				wraith.HP = 0;
				wraith.die(Dungeon.hero);
			} finally {
				Dungeon.hero.rectorDeadKngithDeadMode = false;
			}
			h.check(before - guard.HP == 10, "击杀怨灵触发的执行闪电不属于怨灵，实扣 " + (before - guard.HP));
		});
	}
}
