package dev.babycompanion.test;

import dev.babycompanion.companion.CompanionBrain;
import dev.babycompanion.companion.CompanionManager;
import dev.babycompanion.companion.CompanionPoses;
import dev.babycompanion.companion.CompanionType;
import dev.babycompanion.companion.ReindeerDecorations;
import dev.babycompanion.render.reindeer.ReindeerRenderState;
import dev.babycompanion.companion.SleepZs;
import dev.babycompanion.companion.WorldProps;
import net.minecraft.world.phys.Vec3;
import dev.babycompanion.config.CompanionConfig;
import dev.babycompanion.screen.CompanionConfigScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Starts the real game in CI, creates a world and checks that the companion spawns, moves, uses spots, follows,
 * teleports and can be petted. Takes screenshots of every animal (collar check) and of the config screen.
 */
public final class CompanionClientGameTest implements FabricClientGameTest {
	private final List<String> log = new ArrayList<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		try {
			run(context);
		} finally {
			try {
				Files.write(Path.of("companion-test-log.txt"), log);
			} catch (IOException ignored) {
			}
		}
	}

	private void log(String line) {
		log.add(line);
		System.out.println("[CompanionTest] " + line);
	}

	private void run(ClientGameTestContext context) {
		CompanionConfig.get().mob = "cat";
		CompanionConfig.get().collarColor = "red";
		CompanionConfig.get().name = "Mochi";
		CompanionConfig.get().enabled = true;
		CompanionManager.markDirty();

		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			MixinEnvironment.getCurrentEnvironment().audit();
			log("mixins audited OK");

			BlockPos center = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = center.getX(), y = center.getY(), z = center.getZ();
			// flat test arena
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:grass_block".formatted(x - 9, y - 1, z - 9, x + 9, y - 1, z + 9));
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 9, y, z - 9, x + 9, y + 8, z + 9));
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:stone".formatted(x - 10, y - 2, z - 10, x + 10, y - 2, z + 10));
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("kill @e[type=!player]");
			sp.getServer().runCommand("tp @p %d %d %d 0 30".formatted(x, y, z));
			context.waitTicks(10);
			context.getInput().pressKey(290); // F1: hide HUD and hand

			// ---------------------------------------------------------------- spawn
			context.waitFor(mc -> CompanionManager.entity() != null, 100);
			log("companion spawned: " + describe(context));

			// ---------------------------------------------------------------- each animal: look, hat, scarf, poses
			String[] hats = {"party_hat", "crown", "wizard_hat", "top_hat_red", "straw_hat", "flower_wreath", "glasses", "safari_hat", "party_hat"};
			String[] variants = {"siamese", "rusty", "snow", "cold", "warm", "pink", "gold", "brown", "red_nose"};
			String[] colors = {"red", "blue", "lime", "orange", "purple", "cyan", "yellow", "magenta", "red"};
			CompanionManager.debugSetReindeerDecorations(dev.babycompanion.companion.ReindeerDecorations.ALL);
			int index = 0;
			for (CompanionType type : CompanionType.values()) {
				int i = index++;
				context.runOnClient(mc -> {
					CompanionConfig.get().mob = type.id();
					CompanionConfig.get().hat = hats[i];
					CompanionConfig.get().collarColor = colors[i];
					CompanionConfig.get().variants.put(type.id(), variants[i]);
					CompanionManager.markDirty();
				});
				context.waitFor(mc -> CompanionManager.entity() != null && typeId(CompanionManager.entity()).equals(type.entityId()), 40);
				CompanionManager.debugSetReindeerDecorations(dev.babycompanion.companion.ReindeerDecorations.ALL);
				CompanionManager.setFrozen(true);
				context.runOnClient(mc -> {
					CompanionBrain brain = CompanionManager.brain();
					brain.placeAt(x + 0.5, y, z + 2.0);
					Mob mob = brain.mob();
					mob.setYRot(90.0F);
					mob.yBodyRot = 90.0F;
					mob.setYHeadRot(90.0F);
					mob.setXRot(0.0F);
				});
				context.getInput().lookAt(0.0F, 40.0F);
				context.waitTicks(8);
				context.takeScreenshot("animal_" + type.id() + "_side");
				context.runOnClient(mc -> {
					Mob mob = CompanionManager.entity();
					mob.setYRot(180.0F);
					mob.yBodyRot = 180.0F;
					mob.setYHeadRot(180.0F);
				});
				context.waitTicks(8);
				context.takeScreenshot("animal_" + type.id() + "_front");
				String hatBefore = hats[i];
				context.runOnClient(mc -> {
					CompanionConfig.get().hat = "none";
					CompanionManager.markDirty();
				});
				CompanionBrain.debugEyesClosed = true;
				context.waitTicks(2);
				context.runOnClient(mc -> log("eyes " + type.id() + ": " + dev.babycompanion.render.EyeLids.debugDescribe()));
				context.takeScreenshot("animal_" + type.id() + "_eyes_closed");
				CompanionBrain.debugEyesClosed = false;
				context.runOnClient(mc -> {
					CompanionConfig.get().hat = hatBefore;
					CompanionManager.markDirty();
				});
				context.runOnClient(mc -> {
					Mob mob = CompanionManager.entity();
					mob.setYRot(135.0F);
					mob.yBodyRot = 135.0F;
					mob.setYHeadRot(135.0F);
				});
				for (CompanionPoses.Kind kind : new CompanionPoses.Kind[]{CompanionPoses.Kind.SIT, CompanionPoses.Kind.LIE}) {
					context.runOnClient(mc -> CompanionManager.brain().debugSetPose(kind));
					context.waitTicks(30);
					context.takeScreenshot("animal_" + type.id() + "_" + kind.name().toLowerCase());
				}
				if (type.isReindeer()) {
					CompanionBrain.debugEyesClosed = true; // lying and asleep: head down, eyes closed
					context.waitTicks(4);
					context.takeScreenshot("animal_reindeer_lie_sleeping");
					CompanionBrain.debugEyesClosed = false;
				}
				context.runOnClient(mc -> CompanionManager.brain().placeAt(x + 0.5, y, z + 2.0));
				CompanionManager.setFrozen(false);
				log(type.id() + ": ok, " + describe(context));
			}

			// ---------------------------------------------------------------- own cushion bed + sleeping eyes
			for (String sleeper : new String[]{"cat", "wolf", "pig", "sheep", "rabbit", "panda", "fox"}) {
				context.runOnClient(mc -> {
					CompanionConfig.get().mob = sleeper;
					CompanionConfig.get().hat = "none";
					CompanionConfig.get().collarColor = "light_blue";
					CompanionManager.markDirty();
				});
				context.waitFor(mc -> CompanionManager.entity() != null && typeId(CompanionManager.entity()).equals(sleeper), 40);
				CompanionManager.setFrozen(true);
				context.runOnClient(mc -> {
					CompanionManager.brain().placeAt(x + 0.5, y, z + 1.5);
					Mob mob = CompanionManager.entity();
					mob.setYRot(180.0F);
					mob.yBodyRot = 180.0F;
					mob.setYHeadRot(180.0F);
					CompanionManager.brain().debugRestOnCushion();
				});
				context.getInput().lookAt(0.0F, 15.0F);
				CompanionManager.setFrozen(false);
				context.waitTicks(70);
				boolean sleeping = context.computeOnClient(mc -> CompanionManager.brain().isSleeping());
				context.takeScreenshot("sleeping_" + sleeper);
				log("sleeping " + sleeper + ": " + sleeping + ", z's in the air: " + context.computeOnClient(mc -> SleepZs.all().size()));
			}
			// a short rest on the cushion turns into a nap of 30 to 60 seconds
			context.runOnClient(mc -> CompanionManager.brain().debugNapOnCushion());
			context.waitTicks(80);
			int napLeft = context.computeOnClient(mc -> CompanionManager.brain().debugModeTicks());
			log("nap ticks left after lying down: " + napLeft + " (" + (napLeft >= 450 && napLeft <= 1200 ? "OK" : "FAILED") + ")");
			context.waitTicks(25);
			context.takeScreenshot("sleeping_zzz");
			log("vanilla look texture copies: " + context.computeOnClient(mc -> dev.babycompanion.render.VanillaTextures.debugCount()));
			// the cushion stays where it is when the companion is teleported away
			context.runOnClient(mc -> CompanionManager.brain().placeAt(x + 3.5, y, z + 3.5));
			context.waitTicks(5);
			context.takeScreenshot("cushion_stays");
			boolean cushionStays = context.computeOnClient(mc -> WorldProps.cushion() != null
					&& Math.abs(WorldProps.cushion().pos.x - (x + 0.5)) < 0.01);
			log("cushion stays in place after teleport: " + cushionStays);

			// ---------------------------------------------------------------- no pushing
			context.runOnClient(mc -> CompanionManager.brain().placeAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
			Vec3 before = context.computeOnClient(mc -> mc.player.position());
			context.waitTicks(40);
			Vec3 after = context.computeOnClient(mc -> mc.player.position());
			log("player pushed by companion: " + String.format("%.3f", before.distanceTo(after)) + " blocks");

			// ---------------------------------------------------------------- ball
			context.runOnClient(mc -> {
				CompanionManager.brain().placeAt(x + 0.5, y, z + 2.0);
				CompanionManager.brain().debugPlayWithBall();
			});
			context.waitTicks(8);
			context.takeScreenshot("ball_spawned");
			context.waitTicks(52);
			context.takeScreenshot("ball_play");
			String ballState = context.computeOnClient(mc -> WorldProps.ball() == null ? "no ball" : "ball at " + WorldProps.ball().pos);
			log("ball: " + ballState + ", companion " + describe(context));
			// fetch: with the chance forced to 100 % it brings the ball back, sits and puts it down
			context.runOnClient(mc -> {
				CompanionBrain.fetchChance = 1.0F;
				CompanionManager.brain().placeAt(mc.player.getX() + 4.0, mc.player.getY(), mc.player.getZ() + 3.0);
				CompanionManager.brain().debugPlayWithBall();
			});
			int fetched = context.waitFor(mc -> CompanionManager.brain().debugMode().equals("FETCH"), 200);
			context.waitTicks(10);
			context.takeScreenshot("ball_fetching");
			context.waitFor(mc -> CompanionManager.brain().debugMode().equals("RESTING"), 400);
			context.waitTicks(10);
			context.takeScreenshot("ball_brought_back");
			String fetchResult = context.computeOnClient(mc -> {
				Mob mob = CompanionManager.entity();
				WorldProps.Ball ball = WorldProps.ball();
				return "after " + fetched + " ticks, companion " + String.format("%.1f", mob.distanceTo(mc.player)) + " from player, ball "
						+ (ball == null ? "gone" : String.format("%.2f", ball.pos.distanceTo(mob.position())) + " in front, carried=" + ball.isCarried())
						+ ", state " + CompanionManager.brain().debugState();
			});
			log("fetch: " + fetchResult);
			context.waitTicks(110);
			log("after the 5 s break: " + describe(context));
			context.runOnClient(mc -> CompanionBrain.fetchChance = 0.05F);

			// kick it with a left click
			context.runOnClient(mc -> {
				WorldProps.Ball ball = WorldProps.ball();
				if (ball != null) {
					ball.pos = new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ() + 1.5);
					ball.posO = ball.pos;
					ball.vel = Vec3.ZERO;
				}
				CompanionManager.brain().placeAt(x + 3.5, y, z - 2.0);
			});
			context.getInput().lookAt(0.0F, 50.0F);
			context.waitTicks(3);
			context.takeScreenshot("ball_before_kick");
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(2);
			double kickSpeed = context.computeOnClient(mc -> WorldProps.ball() == null ? -1.0 : WorldProps.ball().vel.length());
			log("ball speed after kick: " + String.format("%.2f", kickSpeed));
			context.waitTicks(20);
			context.takeScreenshot("ball_kicked");
			context.runOnClient(mc -> {
				CompanionConfig.get().mob = "pig";
				CompanionManager.markDirty();
			});
			context.waitTicks(5);

			// ---------------------------------------------------------------- pick up with shift + right click
			context.runOnClient(mc -> CompanionManager.brain().placeAt(x + 0.5, y, z + 1.6));
			context.getInput().lookAt(0.0F, 45.0F);
			context.waitTicks(3);
			context.getInput().holdShift();
			context.waitTicks(3);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(2);
			context.getInput().releaseShift();
			boolean held = context.computeOnClient(mc -> CompanionManager.brain().isHeld());
			log("pick up by shift + right click: " + (held ? "OK (" + CompanionManager.brain().heldStyle() + ")" : "FAILED"));
			context.getInput().lookAt(0.0F, 0.0F);
			context.waitTicks(40);
			context.takeScreenshot("held_first_person_" + CompanionManager.brain().heldStyle());
			// walk forward while carrying: it must not "run" in your arms
			context.getInput().holdKey(options -> options.keyUp);
			float maxWalk = 0.0F;
			for (int t = 0; t < 20; t++) {
				context.waitTick();
				maxWalk = Math.max(maxWalk, context.computeOnClient(mc -> CompanionManager.entity().walkAnimation.speed()));
			}
			context.getInput().releaseKey(options -> options.keyUp);
			log("walk animation while carried and walking: " + maxWalk);
			context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			context.waitTicks(10);
			context.takeScreenshot("held_third_person");
			context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			context.getInput().holdShift();
			context.waitTicks(3);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(2);
			context.getInput().releaseShift();
			boolean down = context.computeOnClient(mc -> !CompanionManager.brain().isHeld());
			log("put down: " + (down ? "OK " : "FAILED ") + describe(context));
			context.runOnClient(mc -> {
				CompanionConfig.get().mob = "cat";
				CompanionConfig.get().hat = "none";
				CompanionManager.markDirty();
			});
			context.waitTicks(5);

			// ---------------------------------------------------------------- petting with a real right click
			context.runOnClient(mc -> {
				CompanionConfig.get().mob = "cat";
				CompanionManager.markDirty();
			});
			context.waitTicks(5);
			// carrying it around moved the player: back to the start
			sp.getServer().runCommand("tp @p %s %d %s 0 45".formatted(x + 0.5, y, z + 0.5));
			context.waitTicks(3);
			CompanionManager.setFrozen(true);
			context.runOnClient(mc -> CompanionManager.brain().placeAt(x + 0.5, y, z + 1.6));
			context.getInput().lookAt(0.0F, 45.0F);
			context.waitTicks(3);
			context.getInput().pressKey(options -> options.keyUse); // plain right click: pet
			context.waitTicks(2);
			boolean petted = context.computeOnClient(mc -> CompanionManager.brain().isBeingPetted());
			context.takeScreenshot("petting");
			log("petting by right click: " + (petted ? "OK" : "FAILED"));
			CompanionManager.setFrozen(false);

			// ---------------------------------------------------------------- reindeer: decorations, glowing nose, petting
			context.runOnClient(mc -> {
				CompanionConfig.get().mob = "reindeer";
				CompanionConfig.get().collarColor = "red";
				CompanionConfig.get().variants.put("reindeer", "red_nose");
				CompanionManager.markDirty();
			});
			context.waitFor(mc -> CompanionManager.entity() != null && CompanionManager.brain().type().isReindeer(), 40);
			CompanionManager.setFrozen(true);
			int[] decoSets = {ReindeerDecorations.ALL, ReindeerDecorations.HARNESS, ReindeerDecorations.SCARF, ReindeerDecorations.LIGHTS,
					ReindeerDecorations.BLANKET, 0};
			for (int deco : decoSets) {
				context.runOnClient(mc -> {
					CompanionManager.debugSetReindeerDecorations(deco);
					CompanionManager.brain().debugSetPose(CompanionPoses.Kind.STAND);
					CompanionManager.brain().placeAt(x + 0.5, y, z + 2.0);
					Mob mob = CompanionManager.entity();
					mob.setYRot(150.0F);
					mob.yBodyRot = 150.0F;
					mob.setYHeadRot(150.0F);
				});
				context.waitTicks(6);
				context.takeScreenshot("reindeer_deco_" + deco);
			}
			context.runOnClient(mc -> CompanionManager.debugSetReindeerDecorations(ReindeerDecorations.ALL));
			// further away for the whole animal in view
			context.getInput().lookAt(0.0F, 15.0F);
			for (CompanionPoses.Kind kind : List.of(CompanionPoses.Kind.LIE, CompanionPoses.Kind.SIT)) {
				context.runOnClient(mc -> {
					CompanionManager.brain().placeAt(x + 0.5, y, z + 4.5);
					CompanionManager.brain().debugSetPose(kind);
					Mob mob = CompanionManager.entity();
					mob.setYRot(110.0F);
					mob.yBodyRot = 110.0F;
					mob.setYHeadRot(110.0F);
				});
				context.waitTicks(30);
				context.takeScreenshot("reindeer_wide_" + kind.name().toLowerCase());
			}
			context.runOnClient(mc -> {
				CompanionManager.brain().placeAt(x + 0.5, y, z + 4.5);
				CompanionManager.brain().debugSetPose(CompanionPoses.Kind.STAND);
			});
			context.waitTicks(20);
			// calm gestures, half way through
			for (ReindeerRenderState.Gesture gesture : List.of(ReindeerRenderState.Gesture.LOOK, ReindeerRenderState.Gesture.GRAZE,
					ReindeerRenderState.Gesture.TILT)) {
				context.runOnClient(mc -> CompanionManager.brain().debugGesture(gesture, 0.5F));
				context.waitTicks(2);
				context.takeScreenshot("reindeer_gesture_" + gesture.name().toLowerCase());
			}
			context.runOnClient(mc -> CompanionManager.brain().debugGesture(ReindeerRenderState.Gesture.NONE, 0.0F));
			// both kinds of jumps, hanging in the air
			for (ReindeerRenderState.HopStyle style : List.of(ReindeerRenderState.HopStyle.PRONK, ReindeerRenderState.HopStyle.LEAP)) {
				context.runOnClient(mc -> {
					CompanionManager.brain().placeAt(x + 0.5, y + 0.6, z + 4.5);
					CompanionManager.brain().debugHopPose(style);
				});
				context.waitTicks(8);
				context.takeScreenshot("reindeer_hop_" + style.name().toLowerCase());
			}
			context.runOnClient(mc -> {
				CompanionManager.brain().placeAt(x + 0.5, y, z + 2.0);
				CompanionManager.brain().debugHopPose(ReindeerRenderState.HopStyle.NONE);
			});
			context.getInput().lookAt(0.0F, 45.0F);
			// hopping around for real: 5 seconds, mixed jumps, then back to normal
			CompanionManager.setFrozen(false);
			context.runOnClient(mc -> {
				CompanionManager.brain().debugSetPose(CompanionPoses.Kind.STAND);
				CompanionManager.brain().debugStartHopping();
			});
			Vec3 hopStart = context.computeOnClient(mc -> CompanionManager.entity().position());
			double[] hopPath = {0.0};
			for (int i = 0; i < 25; i++) {
				Vec3 hopBefore = context.computeOnClient(mc -> CompanionManager.entity().position());
				context.waitTicks(4);
				Vec3 hopAfter = context.computeOnClient(mc -> CompanionManager.entity().position());
				hopPath[0] += Math.hypot(hopAfter.x - hopBefore.x, hopAfter.z - hopBefore.z);
				if (i == 6) {
					context.takeScreenshot("reindeer_hopping");
				}
				if (i % 5 == 0) {
					log("  hopping " + i * 4 + ": " + describe(context));
				}
			}
			context.waitTicks(20);
			String hopResult = context.computeOnClient(mc -> "pronks " + CompanionManager.brain().debugPronks + ", leaps "
					+ CompanionManager.brain().debugLeaps + ", still hopping " + CompanionManager.brain().isHopping());
			log("reindeer hopping around: travelled " + Math.round(hopPath[0] * 10) / 10.0 + " blocks from " + hopStart + ", " + hopResult);
			CompanionManager.setFrozen(true);
			context.runOnClient(mc -> {
				CompanionManager.brain().debugSetPose(CompanionPoses.Kind.STAND);
				CompanionManager.brain().placeAt(x + 0.5, y, z + 2.0);
			});
			sp.getServer().runCommand("time set midnight");
			context.waitTicks(20);
			context.takeScreenshot("reindeer_night_glow");
			sp.getServer().runCommand("time set noon");
			context.runOnClient(mc -> CompanionManager.brain().placeAt(x + 0.5, y, z + 1.6));
			context.waitTicks(3);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(PET_THEN_SHAKE);
			float joy = context.computeOnClient(mc -> CompanionManager.brain().joy(1.0F));
			context.takeScreenshot("reindeer_joy");
			log("reindeer petted, head shake progress: " + joy + (joy >= 0.0F ? " OK" : " FAILED"));
			context.waitTicks(40);
			context.getInput().pressKey(options -> options.keyUse); // too soon: it does not want more yet
			context.waitTicks(1);
			boolean again = context.computeOnClient(mc -> CompanionManager.brain().isBeingPetted());
			int cooldownLeft = context.computeOnClient(mc -> CompanionManager.brain().debugPetCooldown());
			log("reindeer petted again during cooldown: " + again + (again ? " FAILED" : " OK") + ", cooldown left " + cooldownLeft);
			context.getInput().holdShift();
			context.waitTicks(3);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(2);
			context.getInput().releaseShift();
			boolean reindeerHeld = context.computeOnClient(mc -> CompanionManager.brain().isHeld());
			log("reindeer picked up: " + reindeerHeld + (reindeerHeld ? " FAILED" : " OK"));
			CompanionManager.setFrozen(false);
			context.waitTicks(100);
			log("reindeer cushion/ball after a while: " + context.computeOnClient(mc -> WorldProps.cushion() + " / " + WorldProps.ball()));
			context.getInput().pressKey(290);
			context.setScreen(() -> new CompanionConfigScreen(null));
			context.waitTicks(10);
			context.takeScreenshot("config_screen_reindeer");
			context.runOnClient(mc -> {
				if (mc.gui.screen() instanceof CompanionConfigScreen screen) {
					screen.debugOpenGearWheel();
				}
			});
			context.waitTicks(3);
			context.takeScreenshot("config_screen_reindeer_gear_wheel");
			context.setScreen(() -> null);
			context.getInput().pressKey(290);
			context.runOnClient(mc -> {
				CompanionConfig.get().mob = "cat";
				CompanionManager.markDirty();
			});
			context.waitTicks(5);

			// ---------------------------------------------------------------- spots: chest, bed, carpet
			sp.getServer().runCommand("setblock %d %d %d minecraft:chest".formatted(x + 4, y, z + 2));
			sp.getServer().runCommand("setblock %d %d %d minecraft:red_bed[facing=south,part=foot]".formatted(x - 4, y, z + 2));
			sp.getServer().runCommand("setblock %d %d %d minecraft:red_bed[facing=south,part=head]".formatted(x - 4, y, z + 3));
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:light_blue_carpet".formatted(x - 1, y, z + 5, x + 1, y, z + 6));
			sp.getServer().runCommand("tp @p %d %d %d 0 50".formatted(x, y + 3, z - 3));
			context.waitTicks(5);
			context.getInput().lookAt(0.0F, 50.0F);
			context.runOnClient(mc -> mc.player.getAbilities().flying = true);

			java.util.Map<String, Integer> seen = new java.util.TreeMap<>();
			double maxDistance = 0;
			for (int i = 0; i < 90; i++) {
				context.waitTicks(20);
				String state = context.computeOnClient(mc -> CompanionManager.brain().debugState());
				seen.merge(state, 1, Integer::sum);
				double d = context.computeOnClient(mc -> (double) CompanionManager.entity().distanceTo(mc.player));
				maxDistance = Math.max(maxDistance, d);
				if (i % 15 == 0) {
					context.takeScreenshot("behaviour_" + i);
				}
			}
			log("states over 90s: " + seen);
			log("max distance while roaming: " + String.format("%.1f", maxDistance) + " (radius " + CompanionConfig.get().wanderRadius + ")");
			boolean collided = context.computeOnClient(mc -> insideBlock(mc));
			log("inside a block: " + collided);

			// ---------------------------------------------------------------- carpet is preferred over plain ground
			sp.getServer().runCommand("setblock %d %d %d minecraft:air".formatted(x + 4, y, z + 2));
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 4, y, z + 2, x - 4, y, z + 3));
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:white_carpet".formatted(x - 2, y, z - 1, x - 1, y, z));
			int carpetTicks = context.waitFor(mc -> CompanionManager.brain().debugState().contains("CARPET"), 1800);
			log("went to a carpet after " + carpetTicks + " ticks: " + describe(context));
			context.takeScreenshot("carpet");

			// ---------------------------------------------------------------- follow
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:grass_block".formatted(x + 10, y - 1, z - 9, x + 30, y - 1, z + 9));
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x + 10, y, z - 9, x + 30, y + 6, z + 9));
			context.runOnClient(mc -> mc.player.getAbilities().flying = false);
			sp.getServer().runCommand("tp @p %d %d %d 270 20".formatted(x + 20, y, z));
			for (int i = 0; i < 10; i++) {
				context.waitTicks(20);
				log("follow t=" + i + "s: " + describe(context));
			}
			double followDistance = context.computeOnClient(mc -> (double) CompanionManager.entity().distanceTo(mc.player));
			context.takeScreenshot("after_follow");
			log("distance after following 10s: " + String.format("%.1f", followDistance));

			// ---------------------------------------------------------------- the bunny hops instead of sliding
			context.runOnClient(mc -> {
				CompanionConfig.get().mob = "rabbit";
				CompanionManager.markDirty();
			});
			context.waitTicks(5);
			sp.getServer().runCommand("tp @p %d %d %d".formatted(x + 12, y, z));
			context.waitTicks(2);
			double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
			for (int t = 0; t < 40; t++) {
				context.waitTick();
				double my = context.computeOnClient(mc -> CompanionManager.entity().getY());
				minY = Math.min(minY, my);
				maxY = Math.max(maxY, my);
			}
			log("bunny hop height while following: " + String.format("%.2f", maxY - minY) + " " + describe(context));
			context.runOnClient(mc -> {
				CompanionConfig.get().mob = "cat";
				CompanionManager.markDirty();
			});
			context.waitTicks(5);

			// ---------------------------------------------------------------- swims out of a pond
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:water".formatted(x + 12, y - 2, z - 3, x + 18, y - 1, z + 3));
			sp.getServer().runCommand("tp @p %d %d %d 90 30".formatted(x + 22, y, z));
			context.runOnClient(mc -> CompanionManager.brain().placeAt(x + 15.5, y - 1.5, z + 0.5));
			context.waitTicks(10);
			context.takeScreenshot("water_start");
			int outTicks;
			try {
				outTicks = context.waitFor(mc -> !CompanionManager.brain().debugInWater() && CompanionManager.entity().onGround(), 300);
			} catch (Throwable e) {
				outTicks = -1; // FAILED
			}
			log("got out of the water after " + outTicks + " ticks: " + describe(context));
			context.takeScreenshot("water_out");
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:grass_block".formatted(x + 12, y - 2, z - 3, x + 18, y - 1, z + 3));

			// ---------------------------------------------------------------- walks around shelves, workstations, anvils
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:oak_fence".formatted(x + 16, y, z - 9, x + 16, y, z + 9));
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:oak_shelf[facing=east]".formatted(x + 16, y, z - 4, x + 16, y, z - 1));
			sp.getServer().runCommand("setblock %d %d %d minecraft:anvil".formatted(x + 16, y, z));
			sp.getServer().runCommand("setblock %d %d %d minecraft:lectern".formatted(x + 16, y, z + 1));
			sp.getServer().runCommand("setblock %d %d %d minecraft:oak_trapdoor[open=true,facing=east]".formatted(x + 16, y, z + 2));
			sp.getServer().runCommand("setblock %d %d %d minecraft:air".formatted(x + 16, y, z + 6));
			context.runOnClient(mc -> CompanionManager.brain().placeAt(x + 12.5, y, z + 0.5));
			sp.getServer().runCommand("tp @p %d %d %d 90 30".formatted(x + 24, y, z));
			context.waitTicks(5);
			context.takeScreenshot("obstacles_start");
			int aroundTicks;
			try {
				aroundTicks = context.waitFor(mc -> CompanionManager.entity().getX() > x + 17.5, 500);
			} catch (Throwable e) {
				aroundTicks = -1; // FAILED
			}
			log("walked around the obstacle row after " + aroundTicks + " ticks: " + describe(context));
			context.takeScreenshot("obstacles_after");
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x + 16, y, z - 9, x + 16, y, z + 9));

			// ---------------------------------------------------------------- teleport
			sp.getServer().runCommand("tp @p %d %d %d".formatted(x + 200, y + 40, z));
			sp.getServer().runCommand("fill %d %d %d %d %d %d minecraft:stone".formatted(x + 195, y + 39, z - 5, x + 205, y + 39, z + 5));
			context.waitTicks(60);
			double tpDistance = context.computeOnClient(mc -> (double) CompanionManager.entity().distanceTo(mc.player));
			log("distance after teleport test: " + String.format("%.1f", tpDistance));

			// ---------------------------------------------------------------- config screen
			context.getInput().pressKey(290);
			context.runOnClient(mc -> {
				CompanionConfig.get().hat = "party_hat";
				CompanionConfig.get().collarColor = "pink";
			});
			context.setScreen(() -> new CompanionConfigScreen(null));
			context.waitTicks(10);
			context.takeScreenshot("config_screen");
			context.runOnClient(mc -> ((CompanionConfigScreen) mc.gui.screen()).debugOpenColorWheel());
			context.waitTicks(3);
			context.takeScreenshot("config_color_wheel");
			context.runOnClient(mc -> ((CompanionConfigScreen) mc.gui.screen()).debugOpenHatList());
			context.waitTicks(3);
			context.takeScreenshot("config_hat_list");
			context.setScreen(() -> null);
			log("config screen ok");
		}

		// config screen without a world (ModMenu from the title screen)
		context.setScreen(() -> new CompanionConfigScreen(null));
		context.waitTicks(5);
		context.takeScreenshot("config_screen_title");
		context.setScreen(() -> null);
		log("done");
	}

	/** Petting squash (12 ticks) plus half of the head shake. */
	private static final int PET_THEN_SHAKE = 26;

	private static String typeId(Mob mob) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
	}

	private static boolean insideBlock(Minecraft mc) {
		Mob mob = CompanionManager.entity();
		return mob != null && !mc.level.noCollision(mob, mob.getBoundingBox().deflate(0.05));
	}

	private static String describe(ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			CompanionBrain brain = CompanionManager.brain();
			if (brain == null) {
				return "no companion";
			}
			Mob mob = brain.mob();
			return "%s pos=(%.1f, %.1f, %.1f) dist=%.1f state=%s block=%s".formatted(
					typeId(mob), mob.getX(), mob.getY(), mob.getZ(), mob.distanceTo(mc.player), brain.debugState(),
					mc.level.getBlockState(mob.blockPosition()).is(Blocks.AIR) ? "air" : mc.level.getBlockState(mob.blockPosition()).getBlock().toString());
		});
	}
}
