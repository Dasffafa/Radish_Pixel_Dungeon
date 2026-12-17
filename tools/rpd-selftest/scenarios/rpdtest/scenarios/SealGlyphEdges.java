package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Swiftness;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.BarkskinToy;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToy;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SealGlyphEdges implements Scenario {
	public String describe() { return "纹章变更容量、卸下代价、旧档副本与同种刻印去重"; }

	private static class Collector extends Rat {
		static int sources(Armor armor) {
			ArrayList<IncomingDamageModifier> list = new ArrayList<>();
			collectArmorGlyphs(list, armor, Dungeon.hero);
			return list.size();
		}
	}

	private static class CountingStone extends Stone {
		static int times;
		@Override
		public int proc(Armor armor, Char attacker, Char defender, int damage) {
			times++;
			return damage;
		}
	}

	public void run(H h) {
		Arena.start(h);
		Armor armor = h.get(() -> Dungeon.hero.belongings.armor);
		BrokenSeal seal = h.get(armor::checkSeal);
		h.world("旧档曾将护甲刻印同时存进纹章", () -> {
			Hero hero = Dungeon.hero;
			armor.inscribe(new Stone());
			seal.setGlyph(new Stone());
			seal.detachFromArmor(hero);
			h.check(armor.glyph instanceof Stone && Reflect.get(seal, "glyph") == null, "无天赋时旧档隐藏副本不会被拆出");
			LeatherArmor old = new LeatherArmor();
			BrokenSeal copy = new BrokenSeal();
			old.inscribe(new Stone());
			old.affixSeal(copy);
			copy.setGlyph(new Stone());
			old.inscribe(new Swiftness());
			old.detachSeal(hero);
			h.check(old.glyph instanceof Swiftness && Reflect.get(copy, "glyph") == null, "旧档换刻印不能取回原有副本");
			armor.inscribe(null);
			seal.upgrade();
			seal.inscribe(new Stone());
			armor.attachToy(new TieredToy.BagOfHolding());
			for (int i = 0; i < 3; i++) armor.attachToy(new TieredToy.SplittingArrows());
			h.require(armor.toyCount() == 4 && armor.toyCapacity() == 4, "扩容后的护甲已挂满");
		});
		int level = h.get(armor::trueLevel);
		h.input("用升级纹章换下扩容袋", () -> armor.requestAttachToy(Dungeon.hero, seal));
		h.chooseOption(0);
		h.check(h.get(() -> armor.toyCount() == 2 && armor.checkSeal() == seal && seal.attachedTo == armor
				&& armor.trueLevel() == level + 1 && armor.glyph instanceof Stone), "缩容时保留替入纹章并正确加级");
		h.world("强制缩容导致溢出", () -> {
			LeatherArmor spare = new LeatherArmor();
			spare.attachToy(new TieredToy.SplittingArrows());
			spare.attachToy(new TieredToy.SplittingArrows());
			BrokenSeal extra = new BrokenSeal();
			extra.upgrade();
			spare.affixSeal(extra);
			h.require(spare.trueLevel() == 1, "升级可转移到护甲");
			spare.dropExcessToysAfterCapacityChange(Dungeon.hero);
			h.check(spare.trueLevel() == 0 && extra.attachedTo == null && extra.level() == 1, "被挤出不能保留护甲上的临时等级");
		});

		LeatherArmor protectedArmor = h.give(new LeatherArmor());
		BrokenSeal incoming = h.give(new BrokenSeal());
		BarkskinToy bark = new BarkskinToy();
		h.world("生命不足以卸下树肤", () -> {
			protectedArmor.identify();
			protectedArmor.attachToy(bark);
			protectedArmor.attachToy(new TieredToy.SplittingArrows());
			Dungeon.hero.HP = bark.detachHPLoss(Dungeon.hero);
			incoming.inscribe(new Swiftness());
		});
		h.input("尝试替换树肤", () -> protectedArmor.requestAttachToy(Dungeon.hero, incoming));
		h.chooseOption(0);
		h.check(h.get(() -> bark.attachedTo == protectedArmor && protectedArmor.glyph == null
				&& Dungeon.hero.belongings.backpack.contains(incoming)
				&& Reflect.get(incoming, "glyph") instanceof Swiftness), "拒绝危险拆卸，不消耗刻印");
		if (h.get(() -> bark.attachedTo == protectedArmor)) {
			h.world("还剩 1 点生命的安全边界", () -> Dungeon.hero.HP++);
			h.input("允许替换树肤", () -> protectedArmor.requestAttachToy(Dungeon.hero, incoming));
			h.chooseOption(0);
			h.check(h.get(() -> Dungeon.hero.HP == 1 && protectedArmor.glyph instanceof Swiftness), "替换时支付一次卸下代价");
		}
		h.closeWindows();
		LeatherArmor expanded = h.give(new LeatherArmor());
		BrokenSeal candidate = h.give(new BrokenSeal());
		h.world("移除扩容袋将挤掉树肤", () -> {
			expanded.identify();
			expanded.attachToy(new TieredToy.BagOfHolding());
			expanded.attachToy(new TieredToy.SplittingArrows());
			expanded.attachToy(new BarkskinToy());
			expanded.attachToy(new TieredToy.SplittingArrows());
			candidate.inscribe(new Stone());
			Dungeon.hero.HP = 40;
		});
		h.input("不能通过缩容免费取下树肤", () -> expanded.requestAttachToy(Dungeon.hero, candidate));
		h.chooseOption(0);
		h.check(h.get(() -> expanded.toyCount() == 4 && expanded.glyph == null && candidate.attachedTo == null
				&& Dungeon.hero.HP == 40), "溢出会致死，保持所有物品和刻印不变");
		if (h.get(() -> candidate.attachedTo == null)) {
			h.world("生命足够", () -> Dungeon.hero.HP = 41);
			h.input("允许缩容", () -> expanded.requestAttachToy(Dungeon.hero, candidate));
			h.chooseOption(0);
			h.check(h.get(() -> expanded.checkSeal() == candidate && expanded.toyCount() == 2 && Dungeon.hero.HP == 1),
					"主动缩容支付一次溢出代价");
		}
		h.world("护甲与纹章同种刻印", () -> {
			Hero hero = Dungeon.hero;
			hero.HP = hero.HT;
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 1);
			if (armor.checkSeal() == null) armor.affixSeal(new BrokenSeal());
			armor.inscribe(new AntiMagic());
			armor.checkSeal().inscribe(armor.glyph);
		});
		h.saveAndReload();
		h.world("读档后同种刻印仍只生效一次", () -> {
			Hero hero = Dungeon.hero;
			Armor a = hero.belongings.armor;
			h.require(a.glyph instanceof AntiMagic && a.checkSeal().getGlyph() instanceof AntiMagic, "两枚同种刻印存在");
			h.check(a.procLvl() == a.buffedLvl() + 1, "同种刻印读档后仍享受额外一级");
			h.check(Collector.sources(a) == 1, "同类减伤修正只收集一次");
			a.inscribe(new CountingStone());
			a.checkSeal().inscribe(new CountingStone());
			CountingStone.times = 0;
			a.proc(hero, hero, 10);
			h.check(CountingStone.times == 1, "同种刻印不重复触发");
			a.inscribe(new Swiftness());
			h.check(a.checkSeal().getGlyph() instanceof CountingStone, "重新刻印护甲不覆盖独立刻印");
			a.checkSeal().inscribe(null);
		});
	}
}
