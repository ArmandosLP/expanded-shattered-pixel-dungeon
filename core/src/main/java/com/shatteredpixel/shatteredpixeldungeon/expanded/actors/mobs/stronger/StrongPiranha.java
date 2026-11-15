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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.expanded.sprites.StrongPiranhaSprite;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

public class StrongPiranha extends Piranha {

	{
		spriteClass = StrongPiranhaSprite.class;

	}

    @Override
    protected boolean act() {
        if (Dungeon.level.water[pos] && !flying){
            onLand(false);
        }

        if (onLand) {
            sprite.hideAlert();
            sprite.hideInvestigate();
            sprite.hideLost();

            spend(speed());
            targetClosestWaterCell();
            int oldPos = pos;
            if (target != -1 && getCloserToWater(target)){

                if (Dungeon.level.water[pos] && !flying){
                    onLand(false);
                }

                return moveSprite(oldPos, pos);
            }
            return true;
        }else{
            return super.act();
        }
    }

    private boolean cellIsPathable(int cell ){
        if (!Dungeon.level.passable[cell]){
            if (flying || buff(Amok.class) != null){
                if (!Dungeon.level.avoid[cell]){
                    return false;
                }
            } else {
                return false;
            }
        }
        if (Char.hasProp(this, Char.Property.LARGE) && !Dungeon.level.openSpace[cell]){
            return false;
        }
        if (Actor.findChar(cell) != null){
            return false;
        }

        return true;
    }

    protected boolean getCloserToWater( int target ) {
        if (rooted || target == pos || !Dungeon.level.insideMap(target)) {
            return false;
        }

        if (Dungeon.level.adjacent( pos, target )){
            path = null;
            if (cellIsPathable(target)) {
                move( target );
                return true;
            }else{
                targetClosestWaterCell();
            }
        }

        // If Path is not valid, find a new one
        boolean newPath = path == null || path.isEmpty() || !Dungeon.level.adjacent(pos, path.getFirst()) || path.getLast() != target;

        if (!newPath) {
            int nextCell = path.removeFirst();

            // Path is valid, but we don't have access
            if (!cellIsPathable(nextCell)) {
                newPath = true;
                if (!path.isEmpty()) {
                    for (int i : PathFinder.NEIGHBOURS8) {
                        if (Dungeon.level.adjacent(pos, nextCell + i) && Dungeon.level.adjacent(nextCell + i, path.getFirst())) {
                            if (cellIsPathable(nextCell+i)){
                                path.addFirst(nextCell+i);
                                newPath = false;
                                break;
                            }
                        }
                    }
                }
            } else {
                path.addFirst(nextCell);
            }
        }

        if (newPath) {
            targetClosestWaterCell();
            if (this.target != -1) {
                path = Dungeon.findPath(this, this.target, Dungeon.level.passable, fieldOfView, true);
                if (path != null && path.size() > 7){
                    path = null;
                }
            }
        }

        if (path != null && path.getFirst() != -1) {
            move( path.removeFirst() );
            return true;
        }
        return false;
    }

    @Override
    public void dieOnLand() {
        state = WANDERING;
        onLand(true);
    }

    private boolean onLand = false;
    private void onLand(boolean value){
        if (value == onLand) return;

        onLand = value;

        if (onLand){
            Buff.affect(this, Suffocation.class);
            sprite.showLost();
            spend(TICK); // Avoid moving to water immediately
            ((StrongPiranhaSprite)sprite).suffocate();

            for (Class c : new BlobImmunity().immunities()){
                if (c != Electricity.class && c != Freezing.class){
                    immunities.remove(c);
                }
            }
            immunities.remove( Burning.class );
        }else{
            Buff b = buff(Suffocation.class);
            if (b != null) b.detach();
            ((StrongPiranhaSprite)sprite).stopSuffocate();

            for (Class c : new BlobImmunity().immunities()){
                if (c != Electricity.class && c != Freezing.class){
                    immunities.add(c);
                }
            }
            immunities.add( Burning.class );
        }
    }

    // Changes the target of this mob to the closest visible water cell
    private void targetClosestWaterCell(){
        if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()){
            fieldOfView = new boolean[Dungeon.level.length()];
        }
        Dungeon.level.updateFieldOfView( this, fieldOfView );

        PathFinder.buildDistanceMap(pos, Dungeon.level.passable, 7);

        int closetDist = Integer.MAX_VALUE;
        int closetCell = -1;

        for (int cell = 0; cell < fieldOfView.length; cell++){
            if (fieldOfView[cell] && Dungeon.level.water[cell] && Char.findChar(cell) == null){
                if (PathFinder.distance[cell] < closetDist){
                    closetDist = PathFinder.distance[cell];
                    closetCell = cell;
                    if (closetDist == 1) break;
                }
            }
        }

        target = closetCell; // This can set the target to -1, which is intentional
    }

    @Override
    protected boolean canAttack(Char enemy) {
        if (onLand) return false;
        return super.canAttack(enemy);
    }

    @Override
    public float speed() {
        return onLand ? super.speed() / 2 : super.speed();
    }

    @Override
    public CharSprite sprite() {
        StrongPiranhaSprite sprite = (StrongPiranhaSprite)super.sprite();
        if (onLand) sprite.suffocate();
        return sprite;
    }

    @Override
    public String description() {
        return super.description() + "\n\n" + Messages.get(this, "talent");
    }

    public static final String ON_LAND = "on_land";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(ON_LAND,onLand);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        onLand = bundle.getBoolean(ON_LAND);
    }

    // We separate suffocation damage from the mob’s act() to avoid stunning or spending more than one TICK to change damage.
    public static class Suffocation extends Buff{
        @Override
        public boolean act() {
            target.damage(Math.min(target.HT / 10, target.HP), this);
            spend(TICK);
            return true;
        }
    }

}
