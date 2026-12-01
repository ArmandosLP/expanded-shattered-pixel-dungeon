/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.expanded.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.expanded.actors.mobs.stronger.StrongShaman;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShamanSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

public abstract class StrongShamanSprite extends ShamanSprite {

    public void buff( int cell) {

        super.zap( cell );

        MagicMissile.boltFromChar( parent,
                boltType,
                this,
                cell,
                new Callback() {
                    @Override
                    public void call() {
                        ((StrongShaman)ch).onBuffComplete(cell);
                    }
                } );
        Sample.INSTANCE.play( Assets.Sounds.ZAP );
    }

    public static class Red extends StrongShamanSprite {
        {
            boltType = MagicMissile.SHAMAN_RED;
        }

        @Override
        protected int texOffset() {
            return 0;
        }
    }

    public static class Blue extends StrongShamanSprite {
        {
            boltType = MagicMissile.SHAMAN_BLUE;
        }

        @Override
        protected int texOffset() {
            return 21;
        }
    }

    public static class Purple extends StrongShamanSprite {
        {
            boltType = MagicMissile.SHAMAN_PURPLE;
        }

        @Override
        protected int texOffset() {
            return 42;
        }
    }

}
