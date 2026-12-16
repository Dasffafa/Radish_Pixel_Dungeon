package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.MenuPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultFloor implements Scenario {
	public String describe() { return "宝库入口强度、首领房地砖和分支名布局"; }

	private void checkLabel(H h, MenuPane menu, int width) {
		menu.setPos(width - MenuPane.WIDTH, 1);
		RenderedTextBlock name = Reflect.get(menu, "branchName");
		BitmapText depth = Reflect.get(menu, "depthText");
		BitmapText challenges = Reflect.get(menu, "challengeText");
		Image icon = Reflect.get(menu, "challengeIcon");
		h.check(name != null && name.width() > 0 && !name.text().contains(Messages.NO_TEXT_FOUND)
				&& name.left() >= 81 && name.right() < depth.x && "1".equals(depth.text()),
				Messages.lang() + " 宽度 " + width + " 分支名位于支线层号左侧");
		h.check(name != null && challenges.x >= 81 && challenges.y + challenges.baseLine() <= name.top()
				&& icon.y + icon.height() <= name.top(), "挑战图标和数量不遮挡分支名");
	}

	private void checkScaling(H h) {
		int depth = Imp.Quest.entranceDepth;
		h.check(Branches.VAULT.equals(Dungeon.branchId) && Dungeon.depth == 1 && depth == 18
				&& Dungeon.scalingDepth() == depth, "保存局部层号，读档恢复入口强度");
		Burning burning = new Burning();
		Reflect.set(burning, "left", 20f);
		int expected = 0;
		Random.pushGenerator(32);
		try {
			for (int i = 0; i < 20; i++) expected += Char.combatRoll(1, 3 + depth/4);
		} finally {
			Random.popGenerator();
		}
		Random.pushGenerator(32);
		try {
			h.check(burning.remainingDamage() == expected, "同种子燃烧伤害与主线入口一致");
		} finally {
			Random.popGenerator();
		}
		PoisonDartTrap trap = new PoisonDartTrap();
		trap.set(Dungeon.hero.pos);
		h.require(Dungeon.level.traps.get(trap.pos) == null, "中心无陷阱");
		Dungeon.level.traps.put(trap.pos, trap);
		h.check(Reflect.<Integer>call(trap, "poisonAmount", new Class<?>[0]) == 20, "固定毒镖按入口强度");
		Buff.affect(Dungeon.hero, AscensionChallenge.class);
		h.check(Dungeon.scalingDepth() == 26 && Reflect.<Integer>call(trap, "poisonAmount", new Class<?>[0]) == 20,
				"登顶挑战不改变固定陷阱强度");
		Dungeon.level.traps.remove(trap.pos);
		h.check(Reflect.<Integer>call(trap, "poisonAmount", new Class<?>[0]) == 25, "回收陷阱按登顶强度");
		Buff.detach(Dungeon.hero, AscensionChallenge.class);
	}

	public void run(H h) {
		ImpVault.enter(h, "DWARF", 17);
		h.placeHero(h.get(() -> Dungeon.level.pointToCell(((VaultLevel)Dungeon.level).finalRoom().center())));
		h.world("模拟启用新手引导的设备载入宝库", () -> {
			Dungeon.challenges |= Challenges.NO_FOOD;
			SPDSettings.intro(true);
		});
		h.saveAndReload();
		h.check(h.get(() -> !SPDSettings.intro() && IntroAfterRestore.controlsVisible()),
				"分支第一层不能被主线教学锁住界面");
		h.frames(40);
		h.screenshot("vault-floor");
		h.world("检查支线强度与贴图", () -> {
			h.check(Dungeon.level.tilesTex().equals(Assets.Environment.TILES_VAULT)
					&& new CityLevel().tilesTex().equals(Assets.Environment.TILES_CITY), "宝库和主线城市图集隔离");
			checkScaling(h);
			Languages language = Messages.lang();
			try {
				for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
					Messages.setup(lang);
					MenuPane menu = new MenuPane();
					for (int width : new int[]{135, 144, 160, 240}) checkLabel(h, menu, width);
					menu.destroy();
				}
			} finally {
				Messages.setup(language);
			}
			MenuPane current = Reflect.get(ShatteredPixelDungeon.scene(), "menu");
			h.check(Reflect.<RenderedTextBlock>get(current, "branchName").text()
					.equals(Branches.get(Branches.VAULT).getLocalizedName()), "正常宽度使用完整分支名");
		});
	}
}
