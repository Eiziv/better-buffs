package betterbuffs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SpriteID;

/** A buff the preview can show: the ones from RuneLite's Boosts, Prayer and Timers &amp; Buffs plugins, with their icons. */
final class KnownBuff
{
	/** All active prayers share this name. */
	static final String PRAYER = "PrayerPlugin_PrayerCounter";
	/** Followed by the name of the skill. */
	static final String BOOST = "Boost ";
	static final String NEXT_CHANGE = "BoostsPlugin_StatChangeIndicator";

	private static final List<KnownBuff> TIMERS = Arrays.asList(
		item("STAMINA", "Stamina", ItemID._4DOSESTAMINA),
		item("ANTIFIRE", "Antifire", ItemID._4DOSE1ANTIDRAGON),
		item("OVERLOAD", "Overload", ItemID.NZONE4DOSEOVERLOADPOTION),
		item("CANNON", "Cannon", ItemID.TWPART3),
		item("CANNON_REPAIR", "Broken Cannon", ItemID.MCANNONTOOLKIT),
		sprite("MAGICIMBUE", "Magic imbue", SpriteID.LunarMagicOn._9),
		item("SUPERANTIFIRE", "Super antifire", ItemID._4DOSE3ANTIDRAGON),
		sprite("BIND", "Bind", SpriteID.Magicon2._0),
		sprite("SNARE", "Snare", SpriteID.Magicon2._1),
		sprite("ENTANGLE", "Entangle", SpriteID.Magicon2._2),
		sprite("ICERUSH", "Ice rush", SpriteID.Magicon2._6),
		sprite("ICEBURST", "Ice burst", SpriteID.Magicon2._7),
		sprite("ICEBLITZ", "Ice blitz", SpriteID.Magicon2._8),
		sprite("ICEBARRAGE", "Ice barrage", SpriteID.Magicon2._9),
		item("IMBUEDHEART", "Imbued/Saturated heart", ItemID.IMBUED_HEART),
		sprite("VENGEANCE", "Vengeance", SpriteID.LunarMagicOn._21),
		sprite("HEAL_GROUP", "Heal Group", SpriteID.LunarMagicOn._23),
		item("OVERLOAD_RAID", "Overload", ItemID.RAIDS_VIAL_OVERLOAD_STRONG_4),
		item("PRAYER_ENHANCE", "Prayer enhance", ItemID.RAIDS_VIAL_PRAYER_WEAK_4),
		sprite("GOD_WARS_ALTAR", "God wars altar", SpriteID.Staticons._4),
		item("SCURRIUS_FOOD_PILE", "Scurrius food pile", ItemID.CHEESE),
		sprite("CHARGE", "Charge", SpriteID.Magicon2._3),
		item("STAFF_OF_THE_DEAD", "Staff of the Dead", ItemID.SOTD),
		item("ABYSSAL_SIRE_STUN", "Abyssal Sire Stun", ItemID.ABYSSALSIRE_PET),
		sprite("HOME_TELEPORT", "Home Teleport", SpriteID.Magicon2._37),
		sprite("MINIGAME_TELEPORT", "Minigame Teleport", SpriteID.SideiconsInterface._15),
		item("DRAGON_FIRE_SHIELD", "Dragonfire Shield Special", ItemID.DRAGONFIRE_SHIELD),
		item("DIVINE_SUPER_ATTACK", "Divine Super Attack", ItemID._4DOSEDIVINEATTACK),
		item("DIVINE_SUPER_STRENGTH", "Divine Super Strength", ItemID._4DOSEDIVINESTRENGTH),
		item("DIVINE_SUPER_DEFENCE", "Divine Super Defence", ItemID._4DOSEDIVINEDEFENCE),
		item("DIVINE_SUPER_COMBAT", "Divine Super Combat", ItemID._4DOSEDIVINECOMBAT),
		item("DIVINE_RANGING", "Divine Ranging", ItemID._4DOSEDIVINERANGE),
		item("DIVINE_MAGIC", "Divine Magic", ItemID._4DOSEDIVINEMAGIC),
		item("DIVINE_BASTION", "Divine Bastion", ItemID._4DOSEDIVINEBASTION),
		item("DIVINE_BATTLEMAGE", "Divine Battlemage", ItemID._4DOSEDIVINEBATTLEMAGE),
		item("MOONLIGHT_POTION", "Moonlight potion", ItemID._4DOSEMOONLIGHTPOTION),
		item("ANTIPOISON", "Antipoison", ItemID._4DOSEANTIPOISON),
		item("ANTIVENOM", "Anti-venom", ItemID.ANTIVENOM4),
		sprite("TELEBLOCK", "Teleblock", SpriteID.Magicon2._33),
		sprite("SHADOW_VEIL", "Shadow veil", SpriteID.MagicNecroOn._40),
		sprite("RESURRECT_THRALL", "Resurrect thrall", SpriteID.MagicNecroOn._46),
		sprite("WARD_OF_ARCEUUS", "Ward of Arceuus", SpriteID.MagicNecroOn._31),
		sprite("DEATH_CHARGE", "Death charge", SpriteID.MagicNecroOn._35),
		sprite("MARK_OF_DARKNESS", "Mark of Darkness", SpriteID.MagicNecroOn._30),
		sprite("SHADOW_VEIL_COOLDOWN", "Shadow veil cooldown", SpriteID.MagicNecroOff._40),
		sprite("RESURRECT_THRALL_COOLDOWN", "Resurrect thrall cooldown", SpriteID.MagicNecroOff._46),
		sprite("WARD_OF_ARCEUUS_COOLDOWN", "Ward of Arceuus cooldown", SpriteID.MagicNecroOff._31),
		sprite("DEATH_CHARGE_COOLDOWN", "Death charge cooldown", SpriteID.MagicNecroOff._35),
		sprite("CORRUPTION_COOLDOWN", "Corruption cooldown", SpriteID.MagicNecroOff._33),
		sprite("MARK_OF_DARKNESS_COOLDOWN", "Mark of Darkness cooldown", SpriteID.MagicNecroOff._30),
		sprite("PICKPOCKET_STUN", "Stunned", SpriteID.Staticons._9),
		item("FARMERS_AFFINITY", "Farmer's Affinity", ItemID.GRAIN),
		item("SMELLING_SALTS", "Smelling salts", ItemID.TOA_SUPPLY_STATS_2),
		item("MENAPHITE_REMEDY", "Menaphite remedy", ItemID._4DOSESTATRENEWAL),
		item("LIQUID_ADRENALINE", "Liquid adrenaline", ItemID.TOA_SUPPLY_ENERGY_2),
		item("SILK_DRESSING", "Silk dressing", ItemID.TOA_SUPPLY_HEAL_OVERTIME_2),
		item("BLESSED_CRYSTAL_SCARAB", "Blessed crystal scarab", ItemID.TOA_SUPPLY_PRAYER_OVERTIME_2),
		sprite("SPELLBOOK_SWAP", "Spellbook Reset", SpriteID.LunarMagicOn._39),
		item("SMOULDERING_HEART", "Smouldering heart", ItemID.SMOULDERING_HEART),
		item("SMOULDERING_GLAND", "Smouldering gland", ItemID.SMOULDERING_GLAND),
		item("GOADING", "Goading potion", ItemID._4DOSEGOADING),
		item("PRAYER_REGENERATION", "Prayer regeneration", ItemID._4DOSE1PRAYER_REGENERATION),
		item("SURGE_POTION", "Surge potion", ItemID._4DOSESURGE),
		item("BLIGHTED_OVERLOAD", "Blighted Overload", ItemID.DEADMAN4DOSEOVERLOAD),
		sprite("BURN_DAMAGE_ACCUMULATED", "Burn damage accumulated", SpriteID.Hitmark._41),
		item("BURN_DAMAGE_NEXT_HIT", "Burn damage next hit", ItemID.BONE_CLAW),
		sprite("COLOSSEUM_DOOM", "Doom", SpriteID.Hitmark._40),
		item("CURSE_OF_THE_MOONS_BLUE", "Curse of the Moons (Blue Moon)", ItemID.FROST_MOON_HELM),
		item("CURSE_OF_THE_MOONS_ECLIPSE", "Curse of the Moons (Eclipse Moon)", ItemID.ECLIPSE_MOON_HELM),
		item("STONE_OF_JAS_EMPOWERMENT", "Stone of Jas empowerment", ItemID.WGS_STONE_OF_JAS_DUMMY_ITEM),
		sprite("VENGEANCE_ACTIVE", "Vengeance active", SpriteID.LunarMagicOn._18)
	);

	static final List<KnownBuff> ALL = all();

	final String name;
	final String description;
	/** Which of these is set says where the icon comes from. */
	final int item;
	final int sprite;
	final Skill skill;

	private KnownBuff(String name, String description, int item, int sprite, Skill skill)
	{
		this.name = name;
		this.description = description;
		this.item = item;
		this.sprite = sprite;
		this.skill = skill;
	}

	private static KnownBuff item(String name, String description, int id)
	{
		return new KnownBuff(name, description, id, -1, null);
	}

	private static KnownBuff sprite(String name, String description, int id)
	{
		return new KnownBuff(name, description, -1, id, null);
	}

	/** A name from the lists that isn't one of these: a buff from another plugin, or a typo. */
	static KnownBuff unknown(String name)
	{
		return new KnownBuff(name, "Not a buff the preview knows: check the spelling, unless it's from another plugin", -1, -1, null);
	}

	boolean isUnknown()
	{
		return item < 0 && sprite < 0 && skill == null;
	}

	/** Boosts show a level; the rest show a time. */
	boolean isBoost()
	{
		return skill != null && !name.equals(NEXT_CHANGE);
	}

	private static List<KnownBuff> all()
	{
		List<KnownBuff> out = new ArrayList<>();
		for (Skill s : Skill.values())
		{
			if (!s.getName().equals("Overall"))
			{
				out.add(new KnownBuff(BOOST + s.getName(), s.getName() + " boost", -1, -1, s));
			}
		}
		out.add(new KnownBuff(NEXT_CHANGE, "Next buff change", -1, -1, Skill.HITPOINTS));
		out.add(sprite(PRAYER, "Active prayer", SpriteID.Prayeron.PIETY));
		out.addAll(TIMERS);
		return Collections.unmodifiableList(out);
	}
}
