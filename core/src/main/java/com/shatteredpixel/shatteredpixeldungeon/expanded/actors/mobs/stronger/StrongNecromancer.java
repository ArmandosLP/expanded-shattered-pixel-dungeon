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

package com.shatteredpixel.shatteredpixeldungeon.expanded.actors.mobs.stronger;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PhantomPiranha;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotHeart;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotLasher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpectralNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.expanded.items.artifacts.Spectronomicon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.HashSet;

public class StrongNecromancer extends Necromancer {
	
	{
		HUNTING = new StrongNecromancer.Hunting();
	}

    public static final String ZAP_POS = "zap_pos";
    protected int zapPos = -1;

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(ZAP_POS, zapPos);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        zapPos = bundle.getInt(ZAP_POS);
    }

    @Override
    public String description() {
        return super.description() + "\n\n" + Messages.get(this, "talent");
    }

    protected class Hunting extends Necromancer.Hunting {

        @Override
        public boolean act(boolean enemyInFOV, boolean justAlerted) {
            enemySeen = enemyInFOV;

            if (enemySeen && !summoning){

                // Hero is not inside Dungeon.level.mobs, so custom logic is necessary
                if (alignment == Dungeon.hero.alignment){
                    if (isCharZapValid(Dungeon.hero)){
                        zapPos = Dungeon.hero.pos;
                        spend(TICK);
                        sprite.zap(zapPos);
                        return false;
                    }
                }

                for (Mob mob : Dungeon.level.mobs){
                    if ( isCharZapValid(mob) ){
                        zapPos = mob.pos;
                        spend(TICK);

                        if (sprite != null && sprite.visible){
                            sprite.zap(zapPos);
                            return false;
                        }else {
                            onZapComplete();
                            return true;
                        }
                    }
                }

            }

            return super.act(enemyInFOV, justAlerted);
        }
    }

    protected static final HashSet<Class<? extends Char>> invalidZapChars = new HashSet<>();
    static {
        // Support mobs
        invalidZapChars.add(Necromancer.class);
        invalidZapChars.add(StrongNecromancer.class);
        invalidZapChars.add(SpectralNecromancer.class);

        // Normal Necromancer logic
        invalidZapChars.add(NecroSkeleton.class);

        // Most of the time, can't get to enemy
        invalidZapChars.add(Piranha.class);
        invalidZapChars.add(StrongPiranha.class);
        invalidZapChars.add(PhantomPiranha.class);
        invalidZapChars.add(RotHeart.class);
        invalidZapChars.add(RotLasher.class);

        // Allies that make no sense to buff
        invalidZapChars.add(Spectronomicon.WeakWraith.class);
        invalidZapChars.add(SmokeBomb.NinjaLog.class);
        invalidZapChars.add(WandOfWarding.Ward.class); // Hmm, Not sure about this one.
    }

    private boolean isCharZapValid(Char ch){
        if ( invalidZapChars.contains(ch.getClass()) ) return false;
        if ( ch.buff(Adrenaline.class) != null )       return false;
        return fieldOfView[ch.pos] && ch.alignment != enemy.alignment && ch.alignment != Alignment.NEUTRAL && alignment == ch.alignment;
    }


    @Override
    public void onZapComplete() {
        if (zapPos != -1){
            Char zapChar = Char.findChar(zapPos);
            zapPos = -1;

            if (zapChar == null || zapChar.sprite == null || !zapChar.isAlive()){
                return;
            }

            if (sprite.visible || zapChar.sprite.visible) {
                sprite.parent.add(new Beam.HealthRay(sprite.center(), zapChar.sprite.center()));
                Sample.INSTANCE.play( Assets.Sounds.RAY );
            }

            Buff.affect(zapChar, Adrenaline.class, 3f);
            if (zapChar instanceof Mob) { ((Mob) zapChar).beckon(enemy.pos); }
            next();
            return;
        }

        super.onZapComplete();
    }
}
