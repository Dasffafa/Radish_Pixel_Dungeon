package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfFear;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfShock;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHeapSelect;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PickupInterrupt implements Scenario {
	public String describe() { return "连续拾取遇袭和新敌人时收起，已知敌人不影响手动拾取"; }

	public static class Watcher extends Rat {
		int action;
		@Override
		protected boolean act() {
			switch (action) {
				case 1: Dungeon.hero.damage(new DamageInfo(3, DamageType.MAGICAL, this)); break;
				case 2: alignment = Alignment.ENEMY; break;
				case 3: attack(Dungeon.hero, 1, 0, 0); break;
				case 4: hit(this, Dungeon.hero, 0, true); break;
			}
			action = 0;
			spend(TICK);
			return true;
		}
	}

	private WndHeapSelect open(H h) {
		h.tryTap(h.heroPos());
		h.frames(5);
		WndHeapSelect list = h.findWindow(WndHeapSelect.class);
		h.require(list != null, "能手动打开拾取列表");
		return list;
	}

	private void take(H h, Watcher mob, int action, boolean reopen, String label) {
		WndHeapSelect list = open(h);
		int before = h.get(() -> Dungeon.level.heaps.get(Dungeon.hero.pos).size());
		h.input("选取一件", () -> {
			mob.action = action;
			for (Object b : Reflect.<List<?>>get(list, "members")) {
				if (b instanceof RedButton) {
					Reflect.call(b, "onClick", new Class<?>[0]);
					return;
				}
			}
			h.require(false, "找到首项");
		});
		h.waitReady();
		h.frames(5);
		h.check(h.get(() -> mob.action == 0 && Dungeon.level.heaps.get(Dungeon.hero.pos).size() == before - 1),
				label + " 只拿一件且敌人已行动");
		h.check((h.findWindow(WndHeapSelect.class) != null) == reopen, label + " 继续选择=" + reopen);
		h.closeWindows();
	}

	public void run(H h) {
		Arena.start(h);
		int pos = h.heroPos();
		Watcher mob = h.spawn(new Watcher(), pos + 1);
		h.world("多件普通物品", () -> {
			Dungeon.level.drop(new Food(), pos);
			Dungeon.level.drop(new PotionOfHealing(), pos);
			Dungeon.level.drop(new ScrollOfIdentify(), pos);
			Dungeon.level.drop(new Bomb(), pos);
			Dungeon.level.drop(new StoneOfBlink(), pos);
			Dungeon.level.drop(new StoneOfFear(), pos);
			Dungeon.level.drop(new StoneOfShock(), pos);
			Dungeon.hero.checkVisibleMobs();
		});
		take(h, mob, 0, true, "已有敌人但未遇袭");
		take(h, mob, 1, false, "被远程法术击中");
		take(h, mob, 3, false, "敌人挥空");
		take(h, mob, 4, false, "远程法术未命中");
		h.world("暂时离开敌对列表", () -> {
			mob.alignment = Char.Alignment.NEUTRAL;
			Dungeon.hero.checkVisibleMobs();
		});
		take(h, mob, 2, false, "视野出现新敌人");
		open(h);
		h.world("窗口已显示时收到攻击", () -> Dungeon.hero.damage(new DamageInfo(2, DamageType.MAGICAL, mob)));
		h.frames(5);
		h.check(h.findWindow(WndHeapSelect.class) == null, "已显示的窗口也收起");
		h.closeWindows();
		take(h, mob, 0, true, "危险过去后手动拾取最后两件");
	}
}
