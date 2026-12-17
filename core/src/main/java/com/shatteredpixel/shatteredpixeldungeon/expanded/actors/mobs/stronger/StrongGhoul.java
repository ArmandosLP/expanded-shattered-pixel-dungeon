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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class StrongGhoul extends Ghoul {

    @Override
    public void damage(int dmg, Object src) {
        if (fieldOfView == null){
            fieldOfView = new boolean[Dungeon.level.length()];
            Dungeon.level.updateFieldOfView( this, fieldOfView );
        }

        ArrayList<StrongGhoul> ghouls = visibleGhouls();
        int heal = (int) Math.max( 1, Math.ceil( (float) dmg / ghouls.size()) );

        for ( Ghoul ghoul : ghouls ){
            WillingSacrifice ng = ghoul.buff(WillingSacrifice.class);
            if ( ng != null ) ng.extend(heal);
            else Buff.affect(ghoul, WillingSacrifice.class).set(heal, 1);

            if (sprite.visible || ghoul.sprite.visible){
                MagicMissile.boltFromChar(
                        sprite.parent,
                        MagicMissile.BLOOD_CONE,
                        sprite,
                        ghoul.pos,
                        new Callback() {
                            @Override
                            public void call() {
                                SpellSprite.show(ghoul, SpellSprite.WILLING_SACRIFICE);
                                next();
                            }
                        });
            }

        }

        super.damage(dmg, src);
    }

    protected ArrayList<StrongGhoul> visibleGhouls() {
        ArrayList<StrongGhoul> strongGhouls = new ArrayList<>();

        for ( Mob mob : Dungeon.level.mobs.toArray(new Mob[0]) ) {
            if (mob instanceof StrongGhoul && mob != this && fieldOfView[mob.pos]) {
                strongGhouls.add( (StrongGhoul) mob );
            }
        }

        return strongGhouls;
    }

    @Override
    protected Ghoul createGhoul() {
        return new StrongGhoul();
    }

    @Override
    public String description() {
        return super.description() + "\n\n" + Messages.get(this, "talent");
    }

    public static class WillingSacrifice extends Buff {

        protected int left;
        protected int level;

        {
            type = buffType.POSITIVE;
        }

        @Override
        public String desc() {
            return Messages.get(this, "desc", left);
        }

        public void set(int duration, int level) {
            this.left = duration;
            this.level = level;
        }

        public void extend(int duration) {
            left += duration;
        }

        @Override
        public int icon() {
            return BuffIndicator.WILLING_SACRIFICE;
        }

        @Override
        public boolean act() {
            if (target.HP < target.HT) {
                int heal = Math.min(target.HT - target.HP, level);
                if (heal > left) heal = left;
                target.HP = Math.min(target.HT, target.HP + heal);
            }

            //Show the healing amount even when no actual healing, so the player knows the effect is being reduced even at full health.
            target.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(level), FloatingText.HEALING);

            level += 1;
            left -= level;
            if (left <= 0) detach();

            spend( TICK );
            return true;
        }

        private static final String LEFT = "left";
        private static final String LEVEL = "level";

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(LEFT,left);
            bundle.put(LEVEL,level);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            left = bundle.getInt(LEFT);
            level = bundle.getInt(LEVEL);
        }

    }
}
