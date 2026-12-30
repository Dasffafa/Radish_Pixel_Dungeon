package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Foliage;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.Arrays;

public class PurityAreas implements Scenario {

	public String describe() { return "净化药剂的投掷范围、环境解除和饮用免疫"; }

	public void run(H h) {
		Arena.start(h);
		h.fillTerrain(13, 4, 13, 16, Terrain.WALL);
		Shopkeeper shop = h.spawn(new Shopkeeper(), Arena.c(9, 10));
		h.world("落点三格内外和墙后", () -> {
			int center = Arena.c(11, 10);
			int edge = Arena.c(8, 7);
			int far = Arena.c(7, 10);
			int behind = Arena.c(14, 10);
			for (Class<? extends Blob> type : Arrays.asList(ToxicGas.class, Fire.class,
					Inferno.class, Electricity.class, StormCloud.class, Tengu.FireAbility.FireBlob.class,
					ConfusionGas.class, Freezing.class)) {
				for (int cell : new int[]{edge, far, behind}) {
					Blob.seed(cell, 5, type);
				}
				h.require(Blob.volumeAt(edge, type) > 0, type.getSimpleName() + " 已生成");
				new PotionOfPurity().shatter(center);
				h.check(Blob.volumeAt(edge, type) == 0, type.getSimpleName() + " 清除三格内的环境效果");
				h.check(Blob.volumeAt(far, type) > 0 && Blob.volumeAt(behind, type) > 0,
						type.getSimpleName() + " 保留范围外和墙后效果");
			}

			Blob.seed(edge, 1, Foliage.class);
			Blob.seed(edge, 1, MagicalFireRoom.EternalFire.class);
			h.require(!Dungeon.level.passable[edge], "永恒之火阻挡通行");
			new PotionOfPurity().shatter(center);
			h.check(Blob.volumeAt(edge, MagicalFireRoom.EternalFire.class) == 0
					&& Dungeon.level.passable[edge], "清除永恒之火后恢复通行");
			h.check(Blob.volumeAt(edge, Foliage.class) > 0, "不移除无害的植被效果");
			h.check(Dungeon.hero.buff(BlobImmunity.class) == null, "投掷不授予环境免疫");
			new PotionOfPurity().apply(Dungeon.hero);
			h.check(Dungeon.hero.buff(BlobImmunity.class) != null
					&& Dungeon.hero.isImmuneTo(DamageType.TOXIC) && Dungeon.hero.isImmuneTo(DamageType.FIRE)
					&& Dungeon.hero.isImmuneTo(DamageType.LIGHTNING) && Dungeon.hero.isImmuneTo(DamageType.CORROSIVE)
					&& Dungeon.hero.isImmune(ConfusionGas.class), "饮用保留原有伤害与环境免疫");
			h.check(Blob.volumeAt(far, ToxicGas.class) > 0, "饮用本身不清场");
		});
		h.world("店主首次警告", () -> {
			int near = Arena.c(5, 10);
			int outside = Arena.c(4, 10);
			h.require(Dungeon.level.heroFOV[shop.pos], "店主在视野内");
			Blob.seed(near, 7, ToxicGas.class);
			Blob.seed(outside, 7, ToxicGas.class);
			Blob.seed(near, 7, Fire.class);
			shop.processHarm();
			h.check(Blob.volumeAt(near, ToxicGas.class) == 0 && Blob.volumeAt(near, Fire.class) == 0,
					"店主警告时清除四格内的毒气和火焰");
			h.check(Blob.volumeAt(outside, ToxicGas.class) > 0, "店主警告保留四格以外的毒气");
		});
	}
}
