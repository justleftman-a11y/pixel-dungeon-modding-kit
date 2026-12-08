/* SPDX-License-Identifier: GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.modding.mana;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import java.util.function.Supplier;

/** 전용 이미지 없는 HUD. StatusPane.layout()에서 HP 아래에 배치한다. */
public class ManaBar extends Component {
    private Supplier<ManaPool> source;
    private ColorBlock border, back, fill;
    private BitmapText label;
    private String previousLabel = "";
    private float ratio, textScale = .5f;

    public ManaBar(Supplier<ManaPool> source) { this.source = source; refresh(); }
    @Override protected void createChildren() {
        border = new ColorBlock(1, 1, 0xFF101820); add(border);
        back = new ColorBlock(1, 1, 0xFF172B40); add(back);
        fill = new ColorBlock(1, 1, 0xFF39A8F5); add(fill);
        label = new BitmapText(PixelScene.pixelFont); label.hardlight(0xE4F4FF); add(label);
    }
    public void textScale(float value) {
        if (!Float.isFinite(value) || value <= 0) throw new IllegalArgumentException("textScale must be positive");
        textScale = value; layout();
    }
    @Override protected void layout() {
        if (border == null) return;
        border.x = x; border.y = y; border.size(Math.max(0, width), Math.max(0, height));
        back.x = fill.x = x + 1; back.y = fill.y = y + 1;
        back.size(Math.max(0, width - 2), Math.max(0, height - 2));
        fill.size(Math.max(0, width - 2) * ratio, Math.max(0, height - 2));
        label.scale.set(textScale);
        label.x = x + (width - label.width()) / 2f;
        label.y = y + (height - (label.baseLine() + label.scale.y)) / 2f;
        PixelScene.align(label);
    }
    public void refresh() {
        ManaPool pool = source == null ? null : source.get();
        visible = pool != null;
        if (pool == null) return;
        ManaPool.Snapshot value = pool.snapshot();
        ratio = value.ratio(); fill.visible = value.current > 0 && value.maximum > 0;
        String text = value.label();
        if (!text.equals(previousLabel)) { label.text(text); label.measure(); previousLabel = text; }
        layout(); // 표시할 정수가 같더라도 소수점에 따른 게이지 폭은 매번 갱신한다.
    }
    @Override public void update() { super.update(); refresh(); }
}
