package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Searchlight;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SearchlightRoom;
import rpdtest.H;
import rpdtest.Scenario;

public class SearchBeam implements Scenario {

	public static class Listener extends Rat {
		int alarms;
		@Override public void beckon(int cell) { alarms++; }
		@Override protected boolean act() { spend(TICK); return true; }
	}

	public String describe() { return "追光囚室移动相位、报警、遮挡、折返与读档"; }

	private static boolean lit(int cell) {
		return SideRooms.device(Searchlight.class).lit(cell);
	}

	public void run(H h) {
		int light = SideRooms.visit(h, 1, SearchlightRoom::onThisFloor, Searchlight.class);
		int w = h.get(() -> Dungeon.level.width());
		int mid = light + 2*w;
		h.placeHero(light + w);
		SideRooms.overview(h, "beam");
		float before = h.now();
		int setting = h.get(SPDSettings::ambientLight);
		h.world("关闭环境反光", () -> SPDSettings.ambientLight(0));
		h.frames(6);
		h.screenshot("plain");
		h.world("高档反光", () -> SPDSettings.ambientLight(2));
		h.frames(6);
		h.screenshot("bright");
		h.check(before == h.now() && h.get(() -> lit(mid) && !lit(mid+1)), "切换环境光不推进扫灯或扩大范围");
		h.world("还原光影设置", () -> SPDSettings.ambientLight(setting));
		SideRooms.open(h, light);
		h.screenshot("lamp");
		h.chooseOption(0);
		h.frames(4);
		h.require(h.get(() -> lit(mid) && !lit(mid+1)), "中央光带起始");
		Listener rat = h.spawn(new Listener(), mid-1);
		int hp = h.get(() -> Dungeon.hero.HP);
		h.rest(1);
		h.check(h.get(() -> lit(mid) && rat.alarms == 1 && Dungeon.hero.HP == hp), "站光下警报一次且灯无伤害");
		h.saveAndReload();
		SideRooms.overview(h, "restored");
		h.check(h.get(() -> lit(mid)), "读档仍在第一列");
		Listener newcomer = h.spawn(new Listener(), mid+3);
		h.rest(1);
		h.check(h.get(() -> newcomer.alarms == 1 && Dungeon.hero.HP == hp), "同列第二回合也会引来刚靠近的怪物");
		h.check(h.get(() -> lit(mid+1) && !lit(mid)), "读档后一回合右移");
		h.placeHero(mid+1+2*w);
		Listener shaded = h.spawn(new Listener(), mid-3);
		SideRooms.overview(h, "cover");
		h.check(h.get(() -> !lit(Dungeon.hero.pos) && lit(mid+1)), "光带被石柱截断");
		h.rest(2);
		h.check(h.get(() -> shaded.alarms == 0 && lit(light+2+w) && !lit(mid+2+w)), "柱后无警报，第二根石柱截光");
		h.placeHero(mid);
		h.rest(4);
		h.check(h.get(() -> lit(mid+4)), "移至最右侧");
		h.saveAndReload();
		h.rest(2);
		h.check(h.get(() -> lit(mid+3)), "右侧折返，读档不原地多停一拍");
		h.rest(14);
		h.check(h.get(() -> lit(mid-4)), "移至最左侧");
		h.rest(2);
		h.check(h.get(() -> lit(mid-3)), "左侧折返");
	}
}
