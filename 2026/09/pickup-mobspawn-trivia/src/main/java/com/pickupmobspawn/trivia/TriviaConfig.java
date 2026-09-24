package com.pickupmobspawn.trivia;

import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;

import com.pickupmobspawn.PickupMobSpawn;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Reads {@code config/pickupmobspawn/trivia.json5}, writing a commented sample
 * file
 * the first time the mod runs so there is something to edit.
 *
 * <p>
 * Gson's lenient reader accepts the JSON5 features a hand-edited config
 * actually
 * uses - comments, unquoted keys, single quotes and trailing commas - so no
 * extra
 * parser dependency is needed.
 */
public final class TriviaConfig {
	private static final String FILE_NAME = "trivia.json5";

	private final List<TriviaQuestion> questions;
	private final boolean enabledByDefault;

	private TriviaConfig(List<TriviaQuestion> questions, boolean enabledByDefault) {
		this.questions = List.copyOf(questions);
		this.enabledByDefault = enabledByDefault;
	}

	public List<TriviaQuestion> questions() {
		return questions;
	}

	public boolean enabledByDefault() {
		return enabledByDefault;
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(PickupMobSpawn.MOD_ID).resolve(FILE_NAME);
	}

	/**
	 * Never throws: a broken or unreadable config falls back to the built-in
	 * questions
	 * so a typo in the file cannot stop the game from loading.
	 */
	public static TriviaConfig load() {
		Path path = path();

		try {
			if (!Files.exists(path)) {
				Files.createDirectories(path.getParent());
				try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
					writer.write(SAMPLE);
				}
				PickupMobSpawn.LOGGER.info("Wrote sample trivia config to {}", path);
			}

			return parse(Files.readString(path, StandardCharsets.UTF_8));
		} catch (Exception e) {
			PickupMobSpawn.LOGGER.error("Could not read {} - falling back to the built-in questions", path, e);
			return fallback();
		}
	}

	private static TriviaConfig parse(String source) {
		JsonObject root = readObject(source);
		boolean enabledByDefault = root.has("enabledByDefault") && root.get("enabledByDefault").getAsBoolean();

		List<TriviaQuestion> parsed = new ArrayList<>();
		JsonArray questions = root.getAsJsonArray("questions");

		for (JsonElement element : questions) {
			JsonObject entry = element.getAsJsonObject();
			String question = entry.get("question").getAsString();

			List<String> choices = new ArrayList<>();
			for (JsonElement choice : entry.getAsJsonArray("choices")) {
				choices.add(choice.getAsString());
			}

			String answer = entry.get("answer").getAsString().trim();
			int answerIndex = answer.length() == 1 ? TriviaQuestion.letterToIndex(answer.charAt(0)) : -1;

			// Skip only the bad entries: one malformed question should not cost the
			// player every other question in the file.
			if (choices.size() != TriviaQuestion.CHOICE_COUNT || answerIndex < 0) {
				PickupMobSpawn.LOGGER.warn(
						"Skipping trivia question {}: needs exactly {} choices and an answer of A-D",
						question, TriviaQuestion.CHOICE_COUNT);
				continue;
			}

			parsed.add(new TriviaQuestion(question, choices, answerIndex));
		}

		if (parsed.isEmpty()) {
			PickupMobSpawn.LOGGER.warn("No usable questions in {} - falling back to the built-in questions", path());
			return fallback();
		}

		PickupMobSpawn.LOGGER.info("Loaded {} trivia questions.", parsed.size());
		return new TriviaConfig(parsed, enabledByDefault);
	}

	/** Strips the JSON5-only syntax, then reads what is left with Gson. */
	private static JsonObject readObject(String source) {
		JsonReader json = new JsonReader(new java.io.StringReader(Json5.toJson(source)));
		json.setStrictness(com.google.gson.Strictness.LENIENT);
		return JsonParser.parseReader(json).getAsJsonObject();
	}

	/**
	 * The sample file's questions, so the mod still works if the file is unusable.
	 */
	private static TriviaConfig fallback() {
		List<TriviaQuestion> parsed = new ArrayList<>();

		for (JsonElement element : readObject(SAMPLE).getAsJsonArray("questions")) {
			JsonObject entry = element.getAsJsonObject();
			List<String> choices = new ArrayList<>();
			for (JsonElement choice : entry.getAsJsonArray("choices")) {
				choices.add(choice.getAsString());
			}
			parsed.add(new TriviaQuestion(
					entry.get("question").getAsString(),
					choices,
					TriviaQuestion.letterToIndex(entry.get("answer").getAsString().charAt(0))));
		}

		return new TriviaConfig(parsed, false);
	}

	private static final String SAMPLE = """
			// Pickup Trivia - questions asked when you pick up an item.
			//
			// Toggle the feature in game with /pickuptrivia on|off, and reload this file
			// without restarting with /pickuptrivia reload.
			{
				// Whether trivia is on as soon as the server starts.
				enabledByDefault: false,

				// Every question needs exactly four choices, listed in A, B, C, D order,
				// and an answer of "A", "B", "C" or "D".
				questions: [
					{
						question: "Which block is required to craft a beacon?",
						choices: ["Diamond", "Nether Star", "Emerald", "Echo Shard"],
						answer: "B",
					},
					{
						question: "How many eyes of ender are needed to fill an end portal?",
						choices: ["9", "12", "14", "16"],
						answer: "B",
					},
					{
						question: "Which mob does a creeper flee from?",
						choices: ["Cats", "Wolves", "Pigs", "Bats"],
						answer: "A",
					},
					{
						question: "At which Y level do diamonds generate most often?",
						choices: ["Y -11", "Y -59", "Y 11", "Y -32"],
						answer: "B",
					},
					{
						question: "How many blocks of obsidian does a nether portal need at minimum?",
						choices: ["10", "12", "14", "8"],
						answer: "A",
					},
					{
						question: "What is the maximum enchantment level an enchanting table can offer?",
						choices: ["25", "30", "40", "50"],
						answer: "B",
					},
					{
						question: "How many bookshelves are needed for maximum enchanting power?",
						choices: ["12", "15", "16", "20"],
						answer: "B",
					},
					{
						question: "Which mob drops the totem of undying?",
						choices: ["Evoker", "Vindicator", "Pillager", "Ravager"],
						answer: "A",
					},
					{
						question: "What is the nether-to-overworld coordinate ratio?",
						choices: ["1:4", "1:8", "1:16", "1:2"],
						answer: "B",
					},
					{
						question: "Which biome is required for a woodland mansion to generate?",
						choices: ["Taiga", "Dark Forest", "Jungle", "Swamp"],
						answer: "B",
					},
					{
						question: "How many ancient debris does one netherite ingot require?",
						choices: ["2", "3", "4", "6"],
						answer: "C",
					},
					{
						question: "At which Y level is ancient debris most common?",
						choices: ["Y 8", "Y 15", "Y 22", "Y 31"],
						answer: "B",
					},
					{
						question: "What does a piglin trade in exchange for gold ingots?",
						choices: ["Emeralds", "Bartered loot", "Netherite", "Quartz only"],
						answer: "B",
					},
					{
						question: "Which mob can be cured from a zombified state?",
						choices: ["Villager", "Piglin", "Horse", "All of these"],
						answer: "D",
					},
					{
						question: "What is the maximum level of the Fortune enchantment?",
						choices: ["II", "III", "IV", "V"],
						answer: "B",
					},
					{
						question: "Which potion ingredient creates a Potion of Weakness?",
						choices: ["Fermented spider eye", "Ghast tear", "Magma cream", "Glistering melon"],
						answer: "A",
					},
					{
						question: "Which effect does a beacon NOT provide?",
						choices: ["Haste", "Jump Boost", "Night Vision", "Strength"],
						answer: "C",
					},
					{
						question: "How much experience does a bottle o' enchanting drop?",
						choices: ["1-3", "3-11", "5-10", "7-15"],
						answer: "B",
					},
					{
						question: "What block do endermen never pick up?",
						choices: ["Grass block", "Obsidian", "Sand", "Gravel"],
						answer: "B",
					},
					{
						question: "Which mob is immune to fall damage?",
						choices: ["Iron golem", "Skeleton", "Zombie", "Spider"],
						answer: "A",
					},
					{
						question: "How many villagers are needed for an iron golem to spawn naturally?",
						choices: ["2", "3", "5", "8"],
						answer: "B",
					},
					{
						question: "What is the maximum stack size of ender pearls?",
						choices: ["1", "16", "32", "64"],
						answer: "B",
					},
					{
						question: "Which wood type does NOT come from a naturally generating tree?",
						choices: ["Crimson", "Warped", "Mangrove", "None of these"],
						answer: "D",
					},
					{
						question: "What does a sculk catalyst produce when a mob dies near it?",
						choices: ["Sculk blocks", "XP orbs", "Echo shards", "Wardens"],
						answer: "A",
					},
					{
						question: "How many hearts does the Ender Dragon have?",
						choices: ["100", "150", "200", "250"],
						answer: "C",
					},
					{
						question: "Which item is needed to respawn the Ender Dragon?",
						choices: ["4 end crystals", "2 end crystals", "1 dragon egg", "4 eyes of ender"],
						answer: "A",
					},
					{
						question: "Which block has the highest blast resistance?",
						choices: ["Obsidian", "Bedrock", "Netherite block", "Ancient debris"],
						answer: "B",
					},
					{
						question: "Which enchantment cannot be applied to a trident?",
						choices: ["Loyalty", "Channeling", "Mending", "Sharpness"],
						answer: "D",
					},
					{
						question: "Under what condition does Channeling summon lightning?",
						choices: ["During thunderstorms", "At night", "In the nether", "Always"],
						answer: "A",
					},
					{
						question: "How many blocks does a full-power beacon pyramid need?",
						choices: ["81", "164", "244", "320"],
						answer: "B",
					},
					{
						question: "What is the maximum level of the Looting enchantment?",
						choices: ["II", "III", "IV", "V"],
						answer: "B",
					},
					{
						question: "Which mob is repelled by soul fire blocks?",
						choices: ["Piglins", "Blazes", "Hoglins", "Striders"],
						answer: "A",
					},
					{
						question: "How many wither skeleton skulls are needed to summon the Wither?",
						choices: ["2", "3", "4", "5"],
						answer: "B",
					},
					{
						question: "Which block can a Warden not detect vibrations through?",
						choices: ["Wool", "Stone", "Water", "Glass"],
						answer: "A",
					},
					{
						question: "What is the maximum light level in Minecraft?",
						choices: ["12", "14", "15", "16"],
						answer: "C",
					},
					{
						question: "Which crop grows fastest on hydrated farmland with bone meal?",
						choices: ["Wheat", "Melon", "Sugar cane", "Bamboo"],
						answer: "D",
					},
					{
						question: "Which villager profession trades mending books?",
						choices: ["Librarian", "Cleric", "Cartographer", "Toolsmith"],
						answer: "A",
					},
					{
						question: "What block is required for a villager to become a fletcher?",
						choices: ["Fletching table", "Smithing table", "Loom", "Barrel"],
						answer: "A",
					},
					{
						question: "How many raid waves are there on Hard difficulty?",
						choices: ["3", "5", "7", "9"],
						answer: "C",
					},
					{
						question: "Which mob can pick up and drop blocks?",
						choices: ["Enderman", "Zombie", "Skeleton", "Creeper"],
						answer: "A",
					},
					{
						question: "What does a sniffer dig up?",
						choices: ["Ancient seeds", "Bones", "Amethyst", "Fossils"],
						answer: "A",
					},
					{
						question: "Which item reduces knockback when held in the offhand?",
						choices: ["Shield", "Totem", "Turtle helmet", "None"],
						answer: "A",
					},
					{
						question: "How long does one coal power a furnace?",
						choices: ["8 items", "10 items", "12 items", "16 items"],
						answer: "A",
					},
					{
						question: "What fuel smelts the most items per item?",
						choices: ["Coal block", "Lava bucket", "Blaze rod", "Dried kelp block"],
						answer: "B",
					},
					{
						question: "Which biome can amethyst geodes generate in?",
						choices: ["Only caves", "Any overworld biome", "Only deserts", "Only deep dark"],
						answer: "B",
					},
					{
						question: "What does Depth Strider III do?",
						choices: ["Removes water movement slowdown", "Lets you breathe underwater", "Speeds up mining", "Prevents drowning"],
						answer: "A",
					},
					{
						question: "Which structure contains the only naturally generating enchanted golden apples?",
						choices: ["Bastion remnant", "Mineshaft", "Ocean monument", "End city"],
						answer: "A",
					},
					{
						question: "What is the rarest naturally generating block?",
						choices: ["Dragon egg", "Command block", "Emerald ore", "Bee nest"],
						answer: "A",
					},
					{
						question: "Which mob deals the most melee damage on Hard difficulty?",
						choices: ["Ravager", "Iron golem", "Warden", "Wither"],
						answer: "C",
					},
					{
						question: "How many layers of snow make a full block?",
						choices: ["4", "6", "8", "16"],
						answer: "C",
					},
					{
						question: "What is required to grow a huge fungus in the nether?",
						choices: ["Bone meal on nylium", "Bone meal on soul sand", "Water", "Lava"],
						answer: "A",
					},
					{
						question: "Which enchantment turns water into frosted ice as you walk?",
						choices: ["Frost Walker", "Depth Strider", "Soul Speed", "Feather Falling"],
						answer: "A",
					},
					{
						question: "How many chunks make up a simulation distance of 1?",
						choices: ["The player's chunk only", "3x3", "5x5", "9x9"],
						answer: "A",
					},
					{
						question: "Which block repairs a tool with no XP cost but strips its enchantments?",
						choices: ["Crafting table", "Anvil", "Grindstone", "Smithing table"],
						answer: "C",
					},
					{
						question: "What does a grindstone do to enchantments?",
						choices: ["Removes and refunds XP", "Upgrades them", "Combines them", "Transfers them"],
						answer: "A",
					},
					{
						question: "Which mob is affected by Instant Damage as healing?",
						choices: ["Zombie", "Spider", "Slime", "Creeper"],
						answer: "A",
					},
					{
						question: "How many bees can live in one beehive?",
						choices: ["1", "2", "3", "4"],
						answer: "C",
					},
					{
						question: "Which dimension has no weather?",
						choices: ["Nether only", "End only", "Both nether and end", "None"],
						answer: "C",
					},
					{
						question: "What is the maximum build height in modern versions?",
						choices: ["Y 256", "Y 320", "Y 384", "Y 512"],
						answer: "B",
					},
					{
						question: "How deep does the overworld go?",
						choices: ["Y 0", "Y -32", "Y -64", "Y -128"],
						answer: "C",
					},
				],
			}
			""";
}
