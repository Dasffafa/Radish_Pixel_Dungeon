package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.SkyWalker;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall.FeatherBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import rpdtest.H;
import rpdtest.Scenario;

/** 用相同生命值对照坠层和同层摔落，分别读取当次伤害与后续流血。 */
public class ArcanaWind implements Scenario {
	public String describe() { return "乘风的冲击、流血、羽落、魔免、纹章和说明"; }

	private void land(H h, boolean changeFloor, int min, int max, int bleed, String label) {
		Hero hero = Dungeon.hero;
		Buff.detach(hero, Bleeding.class);
		Buff.detach(hero, Cripple.class);
		hero.HP = hero.HT;
		Chasm.heroLand(changeFloor);
		int loss = hero.HT - hero.HP;
		Bleeding wound = hero.buff(Bleeding.class);
		float actual = wound == null ? 0 : wound.level();
		h.check(loss >= min && loss <= max && actual == bleed, label + "，冲击 " + loss + "，流血 " + actual);
		h.check((hero.buff(Cripple.class) != null) == (min == 480), label + " 的残废判定");
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.setHeroHP(960, 960);
		h.world("落地对照", () -> {
			Hero hero = Dungeon.hero;
			Armor armor = hero.belongings.armor();
			armor.identify();
			SkyWalker glyph = new SkyWalker();
			armor.inscribe(glyph);
			String base = glyph.desc();
			land(h, true, 120, 120, 20, "不戴戒指");
			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			h.check(base.equals(glyph.desc()), "未知戒指不透露等级");
			land(h, false, 82, 83, 14, "同层摔落与实际戒指强度");
			ring.identify();
			h.check(!base.equals(glyph.desc()) && base.equals(new SkyWalker().desc()), "装备显示当前值，图鉴保留基础值");
			ring.level(0);
			ring.cursed = true;
			land(h, false, 128, 128, 21, "诅咒奥术只削弱剩余部分的减免");
			ring.cursed = false;
			ring.level(8);
			land(h, true, 22, 22, 4, "八级接近封顶，仍有冲击和流血");
			ring.level(9);
			land(h, true, 0, 0, 0, "九级完全消除坠落");
			h.check(hero.buff(Bleeding.class) == null && !glyph.desc().contains("%"), "免摔不附加零层流血，说明不再显示近似值");
			land(h, false, 0, 0, 0, "免摔也保护同层抛起");
			ring.level(4);
			Buff.affect(hero, FeatherBuff.class, 10);
			land(h, false, 0, 0, 0, "羽落优先于乘风");
			h.check(hero.buff(FeatherBuff.class) == null, "羽落照常消耗一次");
			Buff.affect(hero, MagicImmune.class, 5);
			land(h, false, 480, 480, 80, "魔免关闭乘风");
			Buff.detach(hero, MagicImmune.class);
			ring.onLoss(hero);
			hero.belongings.ring = null;
			land(h, false, 120, 120, 20, "摘掉戒指立即还原");
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 2);
			armor.checkSeal().setGlyph(new SkyWalker());
			land(h, false, 112, 113, 19, "同名纹章增幅仅算一次");
			armor.inscribe(null);
			land(h, false, 112, 113, 19, "仅纹章有乘风时依然生效");
		});
		h.saveAndReload();
		h.world("重载", () -> land(h, false, 112, 113, 19, "存读保留纹章乘风"));
	}
}
