package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultDM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultDM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultShaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.ImpStatue;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SentrySprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.VaultMirrorSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.VaultTokenDoorSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.VaultBossElementalSprite;
import com.watabou.noosa.MovieClip;
import com.watabou.utils.RectF;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultSprites implements Scenario {
	public String describe() { return "宝库守卫与首领动作帧和普通怪物对照"; }

	private void checkRow(H h, CharSprite sprite, int width, int height, int y, String label) {
		h.check(sprite.width == width && sprite.height == height, label + " 尺寸");
		for (String name : new String[]{"idle", "run", "attack", "die", "zap"}) {
			MovieClip.Animation anim = Reflect.get(sprite, name);
			if (anim == null && name.equals("zap")) continue;
			boolean valid = anim != null && anim.frames.length > 0;
			if (valid) {
				for (RectF frame : anim.frames) {
					valid &= frame != null && Math.round(frame.top * sprite.texture.height) == y
							&& Math.round(frame.bottom * sprite.texture.height) == y + height
							&& frame.left >= 0 && frame.right <= 1;
				}
			}
			h.check(valid, label + " " + name + " 全帧在正确行");
		}
	}

	public void run(H h) {
		Arena.start(h);
		h.world("核对普通和宝库精灵", () -> {
			checkRow(h, new Skeleton().sprite(), 12, 15, 0, "普通骷髅");
			checkRow(h, new VaultSkeleton().sprite(), 12, 16, 16, "矮人骷髅");
			checkRow(h, new DM100().sprite(), 16, 14, 0, "普通 DM-100");
			checkRow(h, new VaultDM100().sprite(), 16, 14, 14, "宝库 DM-100");
			checkRow(h, new DM200().sprite(), 21, 18, 0, "普通 DM-200");
			checkRow(h, new VaultDM200().sprite(), 21, 18, 36, "宝库 DM-200");
			checkRow(h, new Shaman.PurpleShaman().sprite(), 12, 15, 30, "紫色萨满");
			CharSprite shaman = new VaultShaman().sprite();
			checkRow(h, shaman, 12, 15, 45, "宝库萨满");
			h.check((int)Reflect.get(shaman, "boltType") == MagicMissile.SHAMAN_ELMO, "宝库萨满使用绿色弹道");
			checkRow(h, new VaultMirrorSprite(), 16, 23, 0, "宝库镜子");
			checkRow(h, new VaultTokenDoorSprite(), 16, 16, 0, "徽记门");
			h.check(new SentrySprite.VaultScan().frame().left == 0.25f, "扫描岗哨使用第二帧");
			h.check(new SentrySprite.VaultLaser().frame().left == 0.5f, "激光岗哨使用第三帧");
			ItemSprite crystal = new ItemSprite(new EscapeCrystal());
			ItemSprite statue = new ItemSprite(new ImpStatue());
			ItemSprite token = new ItemSprite(new DwarfToken());
			h.check(crystal.width == 8 && crystal.height == 16, "脱逃水晶图标");
			h.check(statue.width == 10 && statue.height == 16, "小恶魔雕像图标");
			h.check(token.width == 12 && token.height == 12, "矮人徽记图标");
			VaultBossElementalSprite boss = (VaultBossElementalSprite)new VaultBossElemental().sprite();
			for (VaultBossElemental.ElementalForm form : VaultBossElemental.ElementalForm.values()) {
				boss.setForm(form);
				checkRow(h, boss, 31, 30, Math.min(2, form.ordinal()) * 30, "首领 " + form);
			}
		});
	}
}
