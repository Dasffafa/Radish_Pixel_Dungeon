package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DesperateAdventurer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.HellFiend;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.MD100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.OversizedCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Phoenix;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RegionalMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RottingCorpse;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.SewerRabbit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.WoodSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Wyvern;
import com.shatteredpixel.shatteredpixeldungeon.journal.MobBestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.watabou.noosa.MovieClip;
import com.watabou.utils.Random;
import com.watabou.utils.RectF;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class RegionalRoster implements Scenario {
	@Override public String describe() {
		return "逐层验证十种区域怪物的生成范围、旧档怪池、图鉴与竖屏详情";
	}

	private void checkFiendFrames(H h, HellFiend fiend) {
		int width = fiend.sprite.texture.width;
		int height = fiend.sprite.texture.height;
		boolean[] ink = new boolean[width];
		for (int x = 0; x < width; x++) {
			for (int y = 0; y < height; y++) {
				ink[x] |= (fiend.sprite.texture.getPixel(x, y) >>> 24) != 0;
			}
		}
		int last = 0;
		int count = 0;
		for (String action : new String[]{"idle", "run", "attack", "die"}) {
			MovieClip.Animation anim = Reflect.get(fiend.sprite, action);
			for (RectF frame : anim.frames) {
				int left = Math.round(frame.left * width);
				int end = Math.round(frame.right * width);
				h.require(left >= last && end <= width, "地狱恶鬼取帧顺序");
				while (last < left) h.require(!ink[last++], "跳过的列必须透明");
				int bodies = 0;
				for (int x = left; x < end; x++) {
					if (ink[x] && (x == 0 || !ink[x - 1])) bodies++;
				}
				h.check(bodies == 1 && (end == width || !ink[end - 1] || !ink[end])
						&& frame.top == 0 && Math.round(frame.bottom * height) == 14,
						"地狱恶鬼 " + action + " 第 " + (++count) + " 帧只有一个完整轮廓");
				last = end;
			}
		}
		h.check(count == 17 && last == width, "包含最后一帧倒地动作");
	}

	@Override public void run(H h) {
		Arena.start(h);
		RegionalMob[] kinds = {new SewerRabbit(), new RottingCorpse(), new DesperateAdventurer(),
				new OversizedCrab(), new WoodSpirit(), new Wyvern(), new MD100(), new Phoenix(),
				new FireCrystalFlower(), new HellFiend()};
		int[][] floors = {{2, 3}, {4, 5}, {8, 9}, {10, 11}, {14, 15}, {16, 17},
				{19, 21}, {21, 23}, {26, 27}, {27, 29}};
		h.world("每层抽取怪物，生成超大螃蟹时额外统计整轮出现概率", () -> {
			String branch = Dungeon.branchId;
			FloorLayout layout = Dungeon.layout;
			Random.pushGenerator(976540);
			try {
				Dungeon.branchId = Branches.MAIN;
				for (FloorLayout style : FloorLayout.values()) {
					Dungeon.layout = style;
					for (int d = 1; d <= style.last; d++) {
						Set<Class<?>> seen = new HashSet<>();
						int count = 0;
						int tries = style == FloorLayout.EXPANDED && (d == 10 || d == 11) ? 1024 : 4;
						for (int i = 0; i < tries; i++) {
							List<Class<? extends Mob>> rotation = Bestiary.getMobRotation(d);
							for (Class<?> type : rotation) {
								if (RegionalMob.class.isAssignableFrom(type)) seen.add(type);
								if (type == OversizedCrab.class) count++;
							}
						}
						Set<Class<?>> want = new HashSet<>();
						if (style == FloorLayout.EXPANDED) {
							for (int i = 0; i < kinds.length; i++) {
								if (floors[i][0] <= d && d <= floors[i][1]) want.add(kinds[i].getClass());
							}
						}
						h.check(seen.equals(want), style + " " + d + " 层新增怪物 " + seen);
						if (tries > 4) h.check(count >= 196 && count <= 316, "螃蟹在 " + count + "/1024 组中出现");
					}
				}
				Dungeon.branchId = Branches.MINING;
				for (Class<?> c : Bestiary.getMobRotation(1)) {
					h.check(!RegionalMob.class.isAssignableFrom(c), "支线不混入普通楼新怪");
				}
			} finally {
				Random.popGenerator();
				Dungeon.layout = layout;
				Dungeon.branchId = branch;
			}
		});

		int index = 0;
		for (RegionalMob mob : kinds) {
			mob.state = mob.PASSIVE;
			h.spawn(mob, Arena.c(8 + index % 5, 8 + 4 * (index / 5)));
			index++;
			h.world("查看 " + mob.getClass().getSimpleName(), () -> {
				h.check(mob.sprite != null && mob.sprite.width() > 0, "精灵已创建");
				if (mob instanceof HellFiend) checkFiendFrames(h, (HellFiend)mob);
				h.check(MobBestiary.REGIONAL.entities().contains(mob.getClass()), "进入区域图鉴");
				h.check(!mob.name().isEmpty() && !mob.description().isEmpty()
						&& !Messages.get(mob, "kill").isEmpty(), "名称、描述与死因齐全");
				GameScene.show(new WndInfoMob(mob));
			});
			h.frames(4);
			h.screenshot("mob-" + mob.getClass().getSimpleName());
			h.closeWindows();
		}
		h.frames(5);
		h.screenshot("ten-regional-mobs");
		h.saveAndReload();
		h.world("读档恢复全部新怪", () -> {
			for (RegionalMob mob : kinds) {
				Char actual = Actor.findChar(mob.pos);
				h.check(actual != null && actual.getClass() == mob.getClass()
						&& actual.HT == mob.HT, "位置和生命上限 " + mob.getClass().getSimpleName());
			}
		});
	}
}
