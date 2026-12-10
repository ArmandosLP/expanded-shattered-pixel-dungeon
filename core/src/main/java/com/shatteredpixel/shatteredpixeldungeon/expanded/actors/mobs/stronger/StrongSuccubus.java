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
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.expanded.actors.buffs.ShamanBlessing;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.HashSet;

public class StrongSuccubus extends Succubus {

    @Override
    public void damage(int dmg, Object src) {
        // Custom grim enchant counter, Muahahahahahaha!
        if (HP > 0 && src instanceof Char && ((Char) src).buff(Grim.GrimTracker.class) != null){

            // absorbMagic() uses super.damage() so we have to detach GridTracker to avoid dying
            Grim.GrimTracker tracker = ((Char) src).buff(Grim.GrimTracker.class);
            tracker.detach();

            float finalChance = tracker.maxChance * (float)Math.pow( ((HT - HP) / (float)HT), 2);
            if (Random.Float() < finalChance) {

                absorbMagic( Math.round(HP*resist(Grim.class)), new Grim() );
                sprite.emitter().burst( ShadowParticle.UP, 5 );

                if (!isAlive() && tracker.qualifiesForBadge){
                    Badges.validateGrimWeapon();
                }

                return;
            }
        }

        if ( MagicCounter.CAN_COUNTER_MAGIC.contains( src.getClass() ) && !isImmune( src.getClass() )){
            absorbMagic(dmg, src);
        }else{
            super.damage(dmg, src);
        }
    }

    public void absorbMagic(int dmg, Object src){
        Buff.affect(this, MagicCounter.class).apply(src.getClass(), (int)Math.max(1, (dmg * 0.8f)));
        super.damage( (int)Math.max(1, (dmg * 0.2f)), src);

        if (sprite != null && sprite.visible && isAlive()){
            Sample.INSTANCE.play(Assets.Sounds.DRINK, 1, 0.8f);
            Sample.INSTANCE.play(Assets.Sounds.MELD, 1.2f);
            SpellSprite.show( this, SpellSprite.MAGIC_COUNTER);
            sprite.emitter().burst( ShadowParticle.CURSE, 6 );
        }
    }

    @Override
    public int attackProc(Char enemy, int damage) {
        damage = super.attackProc(enemy, damage);

        MagicCounter counter = buff(MagicCounter.class);
        if (counter != null){ counter.trigger(enemy); }

        return damage;
    }

    @Override
    public String description() {
        return super.description() + "\n\n" + Messages.get(this, "talent");
    }

    public static class MagicCounter extends Buff{

        private Class counterSrc;
        private int counterDmg;

        private static final String COUNTER_SRC = "counter_src";
        private static final String COUNTER_DMG = "counter_dmg";

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(COUNTER_SRC, counterSrc);
            bundle.put(COUNTER_DMG, counterDmg);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            counterSrc = bundle.getClass(COUNTER_SRC);
            counterDmg = bundle.getInt(COUNTER_DMG);
        }

        public void apply(Class src, int dmg){
            if (src == counterSrc){
                counterDmg += dmg;
            }else{
                if (counterSrc != null){
                    trigger(target);
                }
                counterSrc = src;
                counterDmg = dmg;
            }
        }

        public void trigger(Char ch){
            if (Dungeon.level.heroFOV[ch.pos]){
                float volume = Math.min( Math.max(0.2f, (float)counterDmg / 40), 1.5f);
                Sample.INSTANCE.play( Assets.Sounds.BLAST, volume);
                CellEmitter.center(ch.pos).burst(BlastParticle.FACTORY, Math.min( Math.max(counterDmg * 2, 5), 30 ));
            }
            ch.damage(counterDmg, this);
            counterSrc = null;
            counterDmg = 0;
        }

        @Override
        public boolean attachTo(Char target) {
            if (target instanceof StrongSuccubus) return super.attachTo(target);
            return false;
        }

        @Override
        public boolean act() {
            if (counterSrc == null) detach();
            spend(TICK);
            return true;
        }

        public int icon() {
            return BuffIndicator.MAGIC_COUNTER;
        }

        @Override
        public String desc() {
            Object src = Reflection.newInstance(counterSrc);

            String name = "ERROR (Magic counter source not found)";
            if (src instanceof Item){
                name = ((Item) src).trueName();
            } else if (src instanceof Trap) {
                name = ((Trap) src).name();
            } else if (src instanceof Buff) {
                name = ((Buff) src).name();
            } else if (src instanceof ClericSpell) {
                name = ((ClericSpell) src).name();
            } else if (src instanceof Weapon.Enchantment) {
                name = ((Weapon.Enchantment) src).name();
            } else if (src instanceof Char) {
                name = ((Char) src).name();
            } else if (src instanceof ArmorAbility){
                name = ((ArmorAbility) src).name();
            }

            return Messages.get(this, "desc", Math.max(1, counterDmg), name);
        }

        public static final HashSet<Class> CAN_COUNTER_MAGIC = new HashSet<>();
        static {
            CAN_COUNTER_MAGIC.addAll(AntiMagic.RESISTS);

            // Inmune
            CAN_COUNTER_MAGIC.remove( Charm.class );
            CAN_COUNTER_MAGIC.remove( ScrollOfTeleportation.class );

            // Positive buff
            CAN_COUNTER_MAGIC.remove( ShamanBlessing.Red.class );
            CAN_COUNTER_MAGIC.remove( ShamanBlessing.Blue.class );
            CAN_COUNTER_MAGIC.remove( ShamanBlessing.Purple.class );

            // Can Self trigger
            CAN_COUNTER_MAGIC.remove( MagicCounter.class );

            // It would be unfair for the player to receive a MagicCounter from these courses because the player does not control them.
            // Some of them are impossible to happen, like YogFist.BrightFist.LightBeam, but other can technically happen, like Warlock.DarkBolt.
            // In any case, these sources do not have a name() function, MagicCounter buff can not show it in his desc.
            CAN_COUNTER_MAGIC.remove( DM100.LightningBolt.class );
            CAN_COUNTER_MAGIC.remove( Shaman.EarthenBolt.class );
            CAN_COUNTER_MAGIC.remove( CrystalWisp.LightBeam.class );
            CAN_COUNTER_MAGIC.remove( Warlock.DarkBolt.class );
            CAN_COUNTER_MAGIC.remove( Eye.DeathGaze.class );
            CAN_COUNTER_MAGIC.remove( YogFist.BrightFist.LightBeam.class );
            CAN_COUNTER_MAGIC.remove( YogFist.DarkFist.DarkBolt.class );
        }

    }

}
