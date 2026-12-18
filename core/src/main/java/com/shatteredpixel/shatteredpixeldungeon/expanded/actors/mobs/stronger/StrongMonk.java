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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.expanded.sprites.StrongMonkSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

public class StrongMonk extends Monk {

    private float dragonKickCooldown = 0;
    private float dashCooldown = 0;

	{
		spriteClass = StrongMonkSprite.class;
        HUNTING = new StrongMonk.Hunting();
	}
    private static final int DASH_RANGE = 4;
    private static final int MIN_DISTANCE_FOR_DASH = 3;
    private static final int KICK_POWER = 4;

    private void kick(Char enemy){
        //trace a ballistica to our target (which will also extend past them)
        Ballistica trajectory = new Ballistica(pos, enemy.pos, Ballistica.STOP_TARGET);
        //trim it to just be the part that goes past them
        trajectory = new Ballistica(trajectory.collisionPos, trajectory.path.get(trajectory.path.size() - 1), Ballistica.PROJECTILE);

        int oldPos = enemy.pos;
        if (attack(enemy, 1.5f, 0, 2.5f)){
            Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
            if ( oldPos != enemy.pos || !enemy.isActive() || trajectory.dist <= 0 ){ return; }

            WandOfBlastWave.throwChar(enemy, trajectory, KICK_POWER, true, false, Monk.class);
            Buff.affect(enemy, Paralysis.class, 2);

            // Maintain aggro after kick (WandOfBlastWave.throwChar() Pushing actor)
            Actor afterKickAgro = new Actor() {
                { actPriority = VFX_PRIO; }
                @Override
                protected boolean act() {
                    beckon( enemy.pos );
                    remove(this);
                    return true;
                }
            };
            add(afterKickAgro);
        }
    }

    @Override
    public void move(int step, boolean travelling) {
        if (travelling) dashCooldown -= 0.5f;
        super.move(step, travelling);
    }

    @Override
    protected boolean doAttack( Char enemy ) {
        if (dragonKickCooldown > 0) {
            return super.doAttack(enemy);
        }

        // Cant dragon kick if the enemy has their back covered
        Ballistica ballistica = new Ballistica(pos, enemy.pos, Ballistica.STOP_TARGET);
        int charBack = ballistica.path.get(ballistica.dist + 1);
        if (Dungeon.level.solid[charBack] || Actor.findChar(charBack) != null){
            return super.doAttack(enemy);
        }

        spend(TICK);
        dragonKickCooldown = 6;
        Invisibility.dispel(this);

        if (sprite != null && (sprite.visible || enemy.sprite.visible)) {

            // We use Duelist, Monk subclass, DragonKick name because it is the "same" combat technique.
            sprite.showStatus(CharSprite.POSITIVE, Messages.titleCase( Messages.get( MonkEnergy.MonkAbility.DragonKick.class, "name" ) ));

            ((StrongMonkSprite) sprite).dragonKick(enemy.pos, new Callback() {
                @Override
                public void call() {
                    kick(enemy);
                    next();
                }
            });
            return false;
        }else{
            kick(enemy);
            return true;
        }
    }

    @Override
    protected void spend( float time ) {
        dragonKickCooldown -= time;
        dashCooldown -= time;
        super.spend( time );
    }

    private void occupyCell(int cell){
        if (Dungeon.level.map[pos] == Terrain.OPEN_DOOR) { Door.leave( pos ); }
        pos = cell;
        Dungeon.level.occupyCell(this);
    }

    private class Hunting extends Mob.Hunting{
        @Override
        public boolean act( boolean enemyInFOV, boolean justAlerted ) {
            enemySeen = enemyInFOV;

            if (dashCooldown > 0 || rooted || !enemySeen || canAttack( enemy ) || MIN_DISTANCE_FOR_DASH >= distance(enemy)) {
                return super.act( enemyInFOV, justAlerted );
            }

            Ballistica dash = new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE);
            if (dash.collisionPos != enemy.pos) return super.act( enemyInFOV, justAlerted );

            int dashPos = -1;
            for (int pathCell : dash.subPath(1, DASH_RANGE)){
                if (Dungeon.level.pit[pathCell]) return super.act( enemyInFOV, justAlerted );

                if (!Dungeon.level.solid[pathCell] &&
                        Actor.findChar(pathCell) == null &&
                        (!Char.hasProp(StrongMonk.this, Property.LARGE) || Dungeon.level.openSpace[pathCell])
                ){
                    dashPos = pathCell;
                }else{
                    break;
                }
            }

            // Don't do 1 cell dashes
            if (dashPos == -1 || Dungeon.level.distance(pos, dashPos) <= 1) return super.act( enemyInFOV, justAlerted );

            dashCooldown = 8;

            final int finalDashPos = dashPos;
            if (sprite.visible || Dungeon.hero.fieldOfView[finalDashPos]){

                Sample.INSTANCE.play(Assets.Sounds.MISS);
                sprite.emitter().start(Speck.factory(Speck.JET), 0.01f, Math.round(4 + 2*Dungeon.level.trueDistance(pos, finalDashPos)));
                sprite.showStatus(CharSprite.POSITIVE, Messages.titleCase( Messages.get( MonkEnergy.MonkAbility.Dash.class, "name" ) ));

                sprite.jump(pos, finalDashPos, 0, 0.1f, new Callback() {
                    @Override
                    public void call() {
                        next();
                    }
                });
                if ( enemy == Dungeon.hero ) { Dungeon.hero.interrupt(); }
                occupyCell(finalDashPos);
                spend( TICK );
                return false;
            } else {
                occupyCell(finalDashPos);
                spend( TICK );
                return true;
            }
        }
    }

    @Override
    public String description() {
        return super.description() + "\n\n" + Messages.get(this, "talent");
    }

    private static final String DRAGON_KICK_COOLDOWN = "dragon_kick_cooldown";
    private static final String DASH_COOLDOWN = "dash_cooldown";

    @Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put(DRAGON_KICK_COOLDOWN, dragonKickCooldown);
        bundle.put(DASH_COOLDOWN, dashCooldown);
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		dragonKickCooldown = bundle.getFloat( DRAGON_KICK_COOLDOWN );
        dashCooldown = bundle.getFloat( DASH_COOLDOWN );
	}

}
