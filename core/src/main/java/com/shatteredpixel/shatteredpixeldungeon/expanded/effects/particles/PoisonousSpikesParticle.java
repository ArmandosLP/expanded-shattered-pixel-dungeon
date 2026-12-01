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

package com.shatteredpixel.shatteredpixeldungeon.expanded.effects.particles;

import com.shatteredpixel.shatteredpixeldungeon.effects.particles.WebParticle;
import com.watabou.noosa.particles.Emitter;

public class PoisonousSpikesParticle extends WebParticle {

    public static final Emitter.Factory FACTORY = new Emitter.Factory() {
        @Override
        public void emit( Emitter emitter, int index, float x, float y ) {

            PoisonousSpikesParticle web = ((PoisonousSpikesParticle)emitter.recycle( PoisonousSpikesParticle.class ));
            web.reset( x, y ); // random angle, see super.reset()

            PoisonousSpikesParticle web2 = ((PoisonousSpikesParticle)emitter.recycle( PoisonousSpikesParticle.class ));
            web2.reset( x, y );
            web2.angle = web.angle + 90f;

        }
    };

    @Override
    public void reset(float x, float y) {
        super.reset(x, y);
        scale.x = 0.8f;
    }

    public PoisonousSpikesParticle() {
		super();
        color( 0xE59100 );
	}

    @Override
    public void update() {
        super.update();

        float p = left / lifespan;
        am = p < 0.5f ? p : 1 - p;
        scale.y = 1 + p * 5;
    }
}