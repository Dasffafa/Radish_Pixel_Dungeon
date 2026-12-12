package com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.skins;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.HeroDefinition;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.SkinDefinition;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BallisticsProfessorSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;

/**
 * 弹道学教授皮肤 - 女猎手的可选皮肤变体。
 */
public class BallisticsProfessorSkin extends SkinDefinition {

	public static final int INDEX = HeroClasses.HUNTRESS_SKIN_PROFESSOR;

	/** 作者开关：true = 选人界面使用立绘，false = 使用像素小人。 */
	public static final boolean USE_PORTRAIT = true;

	public BallisticsProfessorSkin(HeroDefinition base) {
		super(base);
	}

	@Override public int skinIndex() { return INDEX; }

	@Override public String skinName() { return "BALLISTICS_PROFESSOR"; }

	@Override public boolean customSprite() { return true; }

	@Override public String asset() { return Assets.Sprites.BALLISTICS_PROFESSOR; }

	@Override public String portrait() { return Assets.Sprites.BALLISTICS_PROFESSOR_PORTRAIT; }

	@Override public boolean usePortrait() { return USE_PORTRAIT; }

	@Override public Class<? extends HeroSprite> spriteClass() { return BallisticsProfessorSprite.class; }

	@Override public int frameW() { return 12; }
	@Override public int frameH() { return 16; }

	@Override public int[] idleFrames() { return new int[]{ 0, 0, 0, 1, 0, 0, 1, 1 }; }
}
