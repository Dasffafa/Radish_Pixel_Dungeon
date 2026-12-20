package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlizzardTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.InfernoTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCellContents;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoTrap;
import com.watabou.noosa.Gizmo;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CellTrapDetails implements Scenario {

	public String describe() { return "陷阱上有怪物、英雄或物品时的检视标题、详情与隐藏状态"; }

	private void inspect(H h, int cell, String titleKey, boolean visible, String shot) {
		h.world("检视同格对象", () -> GameScene.examineCell(cell));
		h.frames(6);
		WndCellContents window = h.findWindow(WndCellContents.class);
		h.require(window != null, "打开检视列表 " + shot);
		h.screenshot(shot);
		h.world("核对地形与陷阱条目", () -> {
			Trap trap = Dungeon.level.traps.get(cell);
			String title = null;
			StyledButton entry = null;
			int rows = 0;
			for (Gizmo child : Reflect.<List<Gizmo>>get(window, "members")) {
				if (child instanceof IconTitle) title = Reflect.<RenderedTextBlock>get(child, "tfLabel").text();
				if (child instanceof StyledButton) {
					StyledButton row = (StyledButton)child;
					rows++;
					if (row.text().equals(Messages.titleCase(trap.name()))) entry = row;
				}
			}
			h.check(Messages.get(Level.class, titleKey).equals(title) && !"???".equals(title),
					shot + " 地形标题 " + title);
			h.check(rows == (visible ? 2 : 1) && (entry != null) == visible, shot + " 保留同格对象，只列出已发现的陷阱");
			if (entry != null) {
				h.check(entry.icon() != null, shot + " 陷阱图案");
				Reflect.call(entry, "onClick", new Class<?>[0]);
			}
		});
		h.check((h.findWindow(WndInfoTrap.class) != null) == visible, shot + " 陷阱详情");
		h.closeWindows();
	}

	public void run(H h) {
		Arena.start(h);
		int hero = h.heroPos(), eye = hero + 2, gold = hero - 1;
		h.spawn(new Eye(), eye);
		h.world("重现邪恶之眼站在解离陷阱上", () -> {
			Dungeon.level.drop(new Gold(12), gold).seen = true;
			for (int cell : new int[]{eye, hero}) {
				Level.set(cell, Terrain.TRAP);
				Dungeon.level.setTrap(new DisintegrationTrap().reveal(), cell);
			}
			Level.set(gold, Terrain.SECRET_TRAP);
			Dungeon.level.setTrap(new AlarmTrap().hide(), gold);
		});
		inspect(h, eye, "trap_name", true, "eye");
		inspect(h, hero, "trap_name", true, "hero");
		inspect(h, gold, "floor_name", false, "hidden");
		h.world("危险感知只揭示陷阱", () -> Dungeon.level.traps.get(gold).reveal());
		inspect(h, gold, "trap_name", true, "revealed");
		h.world("地图与陷阱可见性暂不同步", () -> {
			Dungeon.level.traps.get(gold).hide();
			Level.set(gold, Terrain.TRAP);
		});
		inspect(h, gold, "floor_name", false, "unrevealed");
		h.world("发现物品下的陷阱", () -> Dungeon.level.discover(gold));
		inspect(h, gold, "trap_name", true, "gold");
		h.world("切换英文", () -> {
			Messages.setup(Languages.ENGLISH);
			for (Trap trap : new Trap[]{new BlizzardTrap(), new InfernoTrap()}) {
				h.check(!trap.name().contains(Messages.NO_TEXT_FOUND) && !trap.desc().contains(Messages.NO_TEXT_FOUND)
						&& !trap.name().isEmpty() && !trap.desc().isEmpty(), trap.getClass().getSimpleName() + " 英文名称和说明");
			}
		});
		inspect(h, gold, "trap_name", true, "english");
		h.world("拆除陷阱", () -> Dungeon.level.traps.get(gold).disarm());
		inspect(h, gold, "inactive_trap_name", true, "inactive");
		h.world("无效地格不弹窗", () -> {
			GameScene.examineCell(Dungeon.level.length());
			CellSelector.Listener listener = Reflect.getStatic(GameScene.class, "defaultCellListener");
			listener.onRightClick(Dungeon.level.length());
		});
		h.check(h.findWindow(WndCellContents.class) == null, "地图边界以外不检视");
	}
}
