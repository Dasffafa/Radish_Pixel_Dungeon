package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Swiftness;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Survival;
import rpdtest.H;
import rpdtest.Scenario;

public class SealGlyphPower implements Scenario {
	public String describe() { return "精巧纹章的强度加成只跟随纹章上的正面刻印"; }

	private void close(H h, float actual, float expected, String label) {
		h.check(Math.abs(actual - expected) < 0.0001f, label + " 实际 " + actual + " 预期 " + expected);
	}

	public void run(H h) {
		Arena.start(h);
		h.world("同一名战士依次更换护甲与纹章刻印", () -> {
			Hero hero = Dungeon.hero;
			hero.HP = hero.HT / 2;
			Armor armor = hero.belongings.armor;
			BrokenSeal seal = armor.checkSeal();
			h.require(seal != null, "初始护甲带纹章");
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 1);
			armor.inscribe(new Swiftness());
			seal.setGlyph(new Obfuscation());
			float speed = armor.speedFactor(hero, 1f);
			float stealth = armor.stealthFactor(hero, 0f);
			float accuracy = Survival.accuracyMultiplier(hero, 0);
			h.require(speed > 1f && stealth > 0f && accuracy > 1f, "一级天赋可分别触发迅捷、晦暗和武器求生");
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 2);
			close(h, armor.speedFactor(hero, 1f), speed, "异种护甲刻印无加成");
			close(h, armor.stealthFactor(hero, 0f), stealth * 1.25f, "纹章刻印增强四分之一");
			close(h, Survival.accuracyMultiplier(hero, 0), accuracy, "武器求生不吃纹章加成");
			armor.inscribe(new Obfuscation());
			seal.setGlyph(new Swiftness());
			close(h, armor.speedFactor(hero, 1f), speed * 1.25f, "换到纹章后迅捷增强");
			close(h, armor.stealthFactor(hero, 0f), stealth, "换到护甲后晦暗无加成");
			seal.setGlyph(new com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Bulk());
			close(h, hero.sealGlyphMultiplier(seal.getGlyph().getClass()), 1f, "纹章上的诅咒没有加成");
			seal.setGlyph(null);
			close(h, armor.stealthFactor(hero, 0f), stealth, "空白纹章无加成");
			seal.setGlyph(new Obfuscation());
			h.check(armor.procLvl() == armor.buffedLvl() + 1, "同名刻印按高一级触发");
			float combined = armor.stealthFactor(hero, 0f);
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 1);
			close(h, combined, armor.stealthFactor(hero, 0f) * 1.25f, "同名刻印只增强一次");
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 2);
		});
		h.saveAndReload();
		h.world("读档仍按当前纹章判断", () -> {
			Hero hero = Dungeon.hero;
			Armor armor = hero.belongings.armor;
			h.require(armor.procLvl() == armor.buffedLvl() + 1, "读档仍有同名加成");
			armor.detachSeal(hero);
			float actual = armor.stealthFactor(hero, 0f);
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 1);
			close(h, actual, armor.stealthFactor(hero, 0f), "已卸纹章无加成");
		});
	}
}
