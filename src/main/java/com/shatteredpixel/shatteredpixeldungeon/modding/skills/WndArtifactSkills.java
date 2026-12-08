/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Uses Shattered Pixel Dungeon's Window/IconButton/Chrome UI APIs.
 * Shattered Pixel Dungeon Copyright (C) 2014-2026 Evan Debenham.
 */
package com.shatteredpixel.shatteredpixeldungeon.modding.skills;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.NinePatch;

/** 키는 이 창이 열려 있을 때만 가로챈다. 게임 전체 단축키를 덮어쓰지 않는다. */
public class WndArtifactSkills extends Window {
    private static final int WIDTH = 140, SIZE = 20, GAP = 4;
    private final Hero hero;
    private final SkillArtifact artifact;
    private final SkillButton[] buttons = new SkillButton[ArtifactSkills.COUNT];
    private boolean infoMode;

    public WndArtifactSkills(Hero hero, SkillArtifact artifact) {
        this.hero = hero; this.artifact = artifact;
        RenderedTextBlock title = PixelScene.renderTextBlock("기술 목록", 9);
        title.maxWidth(WIDTH - 18); title.setPos(0, 0); add(title);
        IconButton info = new IconButton(Icons.INFO.get()) {
            @Override protected void onClick() { infoMode = !infoMode; icon.hardlight(infoMode ? 0xFFDF76 : 0xFFFFFF); }
            @Override protected String hoverText() { return infoMode ? "시전 모드" : "스킬 설명 보기"; }
        };
        info.setRect(WIDTH - 16, 0, 16, 16); add(info);
        RenderedTextBlock description = PixelScene.renderTextBlock("기술을 선택하세요. QWERT / ASDFG", 6);
        description.maxWidth(WIDTH); description.setPos(0, 20); add(description);
        int top = (int)description.bottom() + 8;
        int left = (WIDTH - (5 * SIZE + 4 * GAP)) / 2;
        for (int index = 0; index < ArtifactSkills.COUNT; index++) {
            int column = index == 9 ? 4 : index < 4 ? index : index - 4;
            int row = index < 4 || index == 9 ? 0 : 1;
            SkillButton button = new SkillButton(index); buttons[index] = button;
            button.setRect(left + column * (SIZE + GAP), top + row * (SIZE + 9), SIZE, SIZE); add(button);
            RenderedTextBlock key = PixelScene.renderTextBlock(ArtifactSkills.LABELS[index], 5);
            key.setPos(button.left() + (SIZE - key.width()) / 2, button.bottom()); add(key);
        }
        resize(WIDTH, top + SIZE * 2 + 17);
    }

    @Override public boolean onSignal(KeyEvent event) {
        if (event.pressed) {
            int index = ArtifactSkills.indexForKey(event.code);
            if (index >= 0) { selectSlot(index); return true; }
        }
        return super.onSignal(event);
    }

    private void selectSlot(int index) {
        ArtifactSkills.Skill skill = ArtifactSkills.get(index);
        if (infoMode) {
            GameScene.show(new WndTitledMessage(Icons.INFO.get(), skill == null ? "미등록 기술" : skill.name(),
                    skill == null ? "ArtifactSkills.register()로 스킬을 연결할 수 있습니다." : skill.description()));
            return;
        }
        if (!ArtifactSkills.canUse(hero, artifact, index)) { GLog.w("미등록·미해금 기술이거나 현재 사용할 수 없습니다."); return; }
        hide(); // 먼저 창을 닫아야 뒤의 타일을 선택할 수 있다.
        ArtifactSkills.select(hero, artifact, index);
    }

    private class SkillButton extends IconButton {
        private final int index;
        private final NinePatch frame;
        SkillButton(int index) {
            super(Icons.TARGET.get()); this.index = index;
            frame = Chrome.get(Chrome.Type.TOAST); addToBack(frame);
            if (!ArtifactSkills.canUse(hero, artifact, index)) icon.hardlight(.35f, .35f, .35f);
        }
        @Override protected void layout() {
            super.layout();
            if (frame != null) { frame.size(width, height); frame.x = x; frame.y = y; }
        }
        @Override protected void onClick() { selectSlot(index); }
        @Override protected void onPointerUp() {
            super.onPointerUp();
            if (!ArtifactSkills.canUse(hero, artifact, index)) icon.hardlight(.35f, .35f, .35f);
        }
        @Override protected String hoverText() {
            ArtifactSkills.Skill skill = ArtifactSkills.get(index);
            return ArtifactSkills.LABELS[index] + " — " + (skill == null ? "미등록" : skill.name())
                    + " / 유물 +" + ArtifactSkills.requiredLevel(index);
        }
    }
}
