package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust.DustGhostSpawner;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust.DustWraith;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NamelessSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NamelessSword.Scar;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import rpdtest.H;
import rpdtest.Scenario;

public class NamelessDust implements Scenario {
	public String describe() { return "力量不足时无名的首击、飞行怨灵、剑痕和双语说明"; }

	private DustWraith current() {
		return (DustWraith) Dungeon.level.mobs.stream().filter(DustWraith.class::isInstance).findFirst().orElse(null);
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		NamelessSword sword = new NamelessSword();
		h.world("力量门槛", () -> {
			hero.belongings.weapon = sword;
			sword.identify();
			hero.STR = 16;
			float delay = sword.delayFactor(hero);
			float accuracy = sword.accuracyFactor(hero, null);
			h.require(hero.canSurpriseAttack() && sword.STRReq() == 16, "达标可偷袭");
			hero.STR = 12;
			h.check(!hero.canSurpriseAttack() && sword.delayFactor(hero) > delay
					&& sword.accuracyFactor(hero, null) < accuracy, "力量不足仍有耗时、精准和偷袭惩罚");
			Dungeon.level.drop(new CorpseDust(), hero.pos);
		});
		for (Languages lang : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
			h.world("查看无名", () -> {
				Messages.setup(lang);
				boolean zh = lang == Languages.CHINESE;
				String text = sword.statsInfo();
				h.check(EnchantmentText.readable(text, zh) && text.contains(zh ? "第一次攻击" : "first attack")
						&& text.contains(zh ? "命中" : "hit") && text.contains(zh ? "每回合" : "each turn") && text.contains("5"), "剑痕说明 " + lang);
				h.check(EnchantmentText.readable(new Scar().tileDesc(), zh), "地块说明 " + lang);
				GameScene.show(new WndInfoItem(sword));
			});
			h.frames(5);
			h.screenshot(lang == Languages.CHINESE ? "sword-zh" : "sword-en");
			h.closeWindows();
		}
		h.tap(h.heroPos());
		h.require(h.get(() -> hero.buff(DustGhostSpawner.class) != null), "拾取任务尸尘生效");
		for (int i = 0; i < 4 && h.get(this::current) == null; i++) h.rest(1);
		DustWraith ghost = h.get(this::current);
		h.require(ghost != null, "尸尘实际召唤");
		int target = h.get(() -> ghost.pos);
		h.world("确保第一次攻击落空", () -> {
			ghost.defenseSkill = Char.INFINITE_EVASION;
			ghost.state = ghost.PASSIVE;
			h.require(ghost.defenseSkill(hero) >= Char.INFINITE_EVASION, "目标能闪避直接攻击");
			h.check(ghost.flying && hero.canAttack(ghost) && Dungeon.level.distance(hero.pos, target) > 1,
					"力量不足仍可远程首击飞行怨灵");
		});
		h.tap(target);
		h.frames(8);
		h.check(h.get(() -> ghost.struckByNameless && Blob.volumeAt(target, Scar.class) == 0
				&& ghost.isAlive() && !hero.canAttack(ghost) && hero.pos == Arena.c(10, 10)),
				"未命中时怨灵存活，首击机会消耗且没有剑痕");
		h.screenshot("dust-miss");
		h.world("移除上一只怨灵", () -> { if (ghost.isAlive()) ghost.die(null); });
		for (int i = 0; i < 6 && h.get(this::current) == null; i++) h.rest(1);
		DustWraith next = h.get(this::current);
		h.require(h.get(() -> next != null && !next.struckByNameless && hero.canAttack(next)), "下只怨灵也有独立首击");
		int cell = h.get(() -> next.pos);
		h.world("飞行怨灵被命中", () -> {
			next.state = next.PASSIVE;
			next.HP = next.HT = 5;
			h.require(hero.attack(next, 0, 0, Char.INFINITE_ACCURACY), "力量不足时仍可命中");
			h.check(next.isAlive() && next.struckByNameless && Blob.volumeAt(cell, Scar.class) == 5,
					"命中时留下剑痕");
		});
		h.rest(1);
		h.check(h.get(() -> !next.isAlive()), "飞行怨灵被剑痕击杀");
		h.screenshot("dust-hit");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.buff(DustGhostSpawner.class) != null
				&& Blob.volumeAt(cell, Scar.class) == 5), "重载保留尸尘和剑痕");
	}
}
