package de.nohand.gametest;

import de.nohand.Settings;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.lwjgl.glfw.GLFW;

/** Prüft die Mod im echten Minecraft und macht dabei Bilder. */
@SuppressWarnings("UnstableApiUsage")
public final class InGameTest implements FabricClientGameTest {
    private static final int LEFT = GLFW.GLFW_MOUSE_BUTTON_LEFT;
    private static final int RIGHT = GLFW.GLFW_MOUSE_BUTTON_RIGHT;
    private static final int WIDTH = 1280;
    private static final int HEIGHT = 720;

    /** Höhe der Füße in der flachen Testwelt. */
    private static final int Y = -60;
    /** Auf diesen Block schaut die Figur, wenn sie geradeaus blickt. */
    private static final BlockPos TARGET = new BlockPos(0, Y + 1, 3);

    /** Der Punkt auf dem Bildschirm, auf den die Hand zu schrumpft: Abstand von der Mitte und Höhe in Pixeln. */
    private static final double SCALE = HEIGHT / 2.0 / Math.tan(Math.toRadians(35)) / 0.72;
    private static final double ANCHOR_X = 0.56 * SCALE;
    private static final double ANCHOR_Y = HEIGHT / 2.0 + 0.52 * SCALE;

    private ClientGameTestContext context;
    private TestSingleplayerContext world;
    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext testContext) {
        context = testContext;
        test("standard", this::defaults);
        context.getInput().resizeWindow(WIDTH, HEIGHT);
        context.runOnClient(mc -> {
            mc.options.guiScale().set(1);
            mc.resizeDisplay();
        });
        try (TestSingleplayerContext w = context.worldBuilder().create()) {
            world = w;
            w.getClientWorld().waitForChunksRender();
            command("time set noon");
            test("arm", () -> oneHand("arm", "air", "air", 1));
            test("spitzhacke", () -> oneHand("spitzhacke", "iron_pickaxe", "air", 1));
            test("block", () -> oneHand("block", "stone", "air", 1));
            test("zweithand", () -> oneHand("zweithand", "air", "torch", -1));
            test("karte_und_fackel", () -> oneHand("karte_und_fackel", "filled_map[map_id=0]", "torch", 1));
            test("karte", this::mapInBothHands);
            test("linkshaender", this::leftHanded);
            test("abbauen", this::mining);
            test("abbauen_mit_animation", this::miningWithAnimation);
            test("abbauen_kreativ", this::miningInCreative);
            test("abbauen_andere_mod", this::miningByOtherMod);
            test("schlagen", this::hitting);
            test("platzieren", this::placing);
            test("risse", this::cracks);
            test("vergleich", this::pictures);
        }
        if (!failures.isEmpty()) {
            throw new AssertionError(String.join("\n", failures));
        }
    }

    // ---------------------------------------------------------------- Hilfen

    private void test(String name, Runnable body) {
        try {
            if (world != null) {
                reset("creative", 0);
            }
            body.run();
            log("ok: " + name);
        } catch (RuntimeException | AssertionError e) {
            failures.add(name + ": " + e);
            log("FEHLER: " + name + ": " + e);
            if (world != null) {
                picture("fehler_" + name);
            }
        }
    }

    private static void log(String text) {
        System.out.println("[NoHand-Test] " + text);
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }

    private void command(String text) {
        world.getServer().runCommand(text);
    }

    /** Räumt auf und stellt die Figur zurück an den Anfang. */
    private void reset(String mode, int pitch) {
        context.getInput().releaseMouse(LEFT);
        context.getInput().releaseMouse(RIGHT);
        settings(false, 0.5F, true);
        command("gamemode " + mode + " @a");
        command("clear @a");
        command("fill -8 " + Y + " -8 8 " + (Y + 8) + " 8 air");
        command("fill -8 " + (Y - 1) + " -8 8 " + (Y - 1) + " 8 grass_block");
        command("kill @e[type=!player]");
        command("tp @a 0.5 " + Y + " 0.5 0 " + pitch);
        context.waitTicks(15);
    }

    private void settings(boolean miningAnimation, float handSize, boolean cracks) {
        context.runOnClient(mc -> {
            Settings.miningAnimation = miningAnimation;
            Settings.handSize = handSize;
            Settings.cracks = cracks;
        });
    }

    private void hold(String main, String off) {
        command("item replace entity @a weapon.mainhand with " + main);
        command("item replace entity @a weapon.offhand with " + off);
        // Der Name über der Leiste und die Meldungen im Chat sollen auf den Bildern nicht stören.
        context.waitTicks(60);
        context.runOnClient(mc -> mc.gui.getChat().clearMessages(false));
    }

    private boolean gone(BlockPos pos) {
        return context.computeOnClient(mc -> mc.level.getBlockState(pos).isAir());
    }

    /** Wie weit die Hand gerade geschwungen ist: 0 heißt, sie ist in Ruhe. */
    private float swing() {
        return context.computeOnClient(mc -> mc.player.swinging ? Math.max(0.01F, mc.player.getAttackAnim(1)) : 0F);
    }

    private boolean swingsOnServer() {
        return world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().swinging);
    }

    /** Macht ein Bild und legt es als kleine JPEG-Datei ab. */
    private BufferedImage picture(String name) {
        Path file = context.takeScreenshot(name);
        try {
            BufferedImage png = ImageIO.read(file.toFile());
            BufferedImage rgb = new BufferedImage(png.getWidth(), png.getHeight(), BufferedImage.TYPE_INT_RGB);
            rgb.getGraphics().drawImage(png, 0, 0, null);
            ImageIO.write(rgb, "jpg", file.resolveSibling(file.getFileName().toString().replace(".png", ".jpg")).toFile());
            Files.delete(file);
            return rgb;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private BufferedImage picture(String name, float handSize) {
        settings(false, handSize, true);
        return picture(name);
    }

    private record Box(int left, int top, int right, int bottom) {
        @Override
        public String toString() {
            return (right - left) + "x" + (bottom - top) + " bei " + left + "," + top;
        }
    }

    /** Das kleinste Rechteck um alles, worin sich zwei Bilder zwischen zwei Spalten unterscheiden. */
    private static Box difference(BufferedImage a, BufferedImage b, int from, int to, int rows) {
        int left = to;
        int right = from;
        int top = rows;
        int bottom = 0;
        for (int y = 0; y < rows; y++) {
            for (int x = from; x < to; x++) {
                // Oben rechts zeigt das Spiel Hinweise auf neue Rezepte.
                boolean hint = x >= WIDTH - 170 && y < 170;
                if (!hint && differs(a.getRGB(x, y), b.getRGB(x, y))) {
                    left = Math.min(left, x);
                    right = Math.max(right, x + 1);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y + 1);
                }
            }
        }
        return new Box(left, top, right, bottom);
    }

    private static boolean differs(int a, int b) {
        return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255))
                + Math.abs((a & 255) - (b & 255)) > 12;
    }

    // ---------------------------------------------------------------- Größe der Hand

    /** Prüft die Hand auf einer Seite des Bildschirms: 1 ist rechts, -1 ist links. */
    private void oneHand(String name, String main, String off, int side) {
        hold(main, off);
        compareSizes(name, side > 0 ? WIDTH / 2 : 0, side > 0 ? WIDTH : WIDTH / 2, WIDTH / 2.0 + side * ANCHOR_X);
    }

    private void mapInBothHands() {
        reset("creative", 60);
        hold("filled_map[map_id=0]", "air");
        compareSizes("karte", 0, WIDTH, WIDTH / 2.0);
    }

    private void leftHanded() {
        try {
            context.runOnClient(mc -> {
                mc.options.mainHand().set(HumanoidArm.LEFT);
                mc.options.broadcastOptions();
            });
            context.waitFor(mc -> mc.player.getMainArm() == HumanoidArm.LEFT, 100);
            oneHand("linkshaender", "iron_pickaxe", "air", -1);
        } finally {
            context.runOnClient(mc -> {
                mc.options.mainHand().set(HumanoidArm.RIGHT);
                mc.options.broadcastOptions();
            });
        }
    }

    /** Bei Größe 0,5 muss die Hand genau halb so breit und hoch sein und am selben Punkt ansetzen. */
    private void compareSizes(String name, int from, int to, double anchorX) {
        // Die kleine Hand reicht unten einen Hauch weiter aus dem Bild. So viele Zeilen der normalen zeigt sie:
        int rows = (int) Math.round(ANCHOR_Y - 2 * (ANCHOR_Y - HEIGHT));
        BufferedImage none = picture(name + "_0", 0);
        Box normal = difference(none, picture(name + "_1", 1), from, to, rows);
        Box half = difference(none, picture(name + "_0.5", 0.5F), from, to, HEIGHT);
        log(name + ": normal " + normal + ", halb " + half);
        check(normal.right > normal.left && half.right > half.left, "keine Hand zu sehen");
        check(normal.bottom == rows && half.bottom == HEIGHT, "die Hand reicht nicht bis zum Bildrand");
        near("oben", half.top, ANCHOR_Y + (normal.top - ANCHOR_Y) / 2);
        if (normal.left > from) {
            near("links", half.left, anchorX + (normal.left - anchorX) / 2);
        }
        if (normal.right < to) {
            near("rechts", half.right, anchorX + (normal.right - anchorX) / 2);
        }
    }

    private static void near(String what, double is, double expected) {
        check(Math.abs(is - expected) <= 3, what + ": " + is + " statt " + expected);
    }

    // ---------------------------------------------------------------- Animation

    /** Baut mit gehaltener Maustaste einen Block ab. Ergebnis: der weiteste Schwung der Hand und ob der Server ihn sieht. */
    private float mine(String shot) {
        command("setblock 0 " + (Y + 1) + " 3 iron_block");
        hold("iron_pickaxe", "air");
        check(context.computeOnClient(mc -> mc.mouseHandler.isMouseGrabbed()), "die Maus ist nicht im Spiel");
        float furthest = 0;
        boolean server = false;
        int ticks = 0;
        context.getInput().holdMouse(LEFT);
        while (!gone(TARGET) && ticks < 200) {
            context.waitTick();
            ticks++;
            furthest = Math.max(furthest, swing());
            server |= swingsOnServer();
            if (ticks == 14) {
                picture(shot);
            }
        }
        context.getInput().releaseMouse(LEFT);
        log(shot + ": abgebaut nach " + ticks + " Ticks, weitester Schwung " + furthest + ", auf dem Server " + server);
        check(gone(TARGET), "der Block ist noch da");
        check(server, "der Server bekommt den Schwung nicht mehr gemeldet");
        return furthest;
    }

    private void mining() {
        command("gamemode survival @a");
        check(mine("abbauen") == 0, "die Hand schwingt beim Abbauen");
    }

    private void miningWithAnimation() {
        command("gamemode survival @a");
        settings(true, 1, true);
        check(mine("abbauen_mit_animation") > 0.5, "die Hand schwingt nicht, obwohl die Animation an ist");
    }

    /** Im Kreativmodus geht jeder Block sofort kaputt. */
    private void miningInCreative() {
        command("fill 0 " + (Y + 1) + " 2 0 " + (Y + 1) + " 4 stone");
        context.waitTicks(10);
        float furthest = 0;
        context.getInput().holdMouse(LEFT);
        for (int i = 0; i < 40; i++) {
            context.waitTick();
            furthest = Math.max(furthest, swing());
        }
        context.getInput().releaseMouse(LEFT);
        for (int z = 2; z <= 4; z++) {
            check(gone(new BlockPos(0, Y + 1, z)), "Block " + z + " ist noch da");
        }
        check(furthest == 0, "die Hand schwingt beim Abbauen");
    }

    /** So baut zum Beispiel BlockMakro ab, ganz ohne Maus. */
    private void miningByOtherMod() {
        command("gamemode survival @a");
        command("setblock 0 " + (Y + 1) + " 3 stone");
        context.waitTicks(10);
        for (int i = 0; i < 10; i++) {
            context.runOnClient(mc -> {
                if (mc.gameMode.continueDestroyBlock(TARGET, Direction.NORTH)) {
                    mc.player.swing(InteractionHand.MAIN_HAND);
                }
            });
            check(swing() == 0, "die Hand schwingt beim Abbauen");
            context.waitTick();
        }
        check(swingsOnServer(), "der Server bekommt den Schwung nicht mehr gemeldet");
        context.runOnClient(mc -> mc.gameMode.stopDestroyBlock());
    }

    /** Schlagen und Platzieren sind kein Abbauen, dabei schwingt die Hand weiterhin. */
    private void hitting() {
        command("gamemode survival @a");
        context.waitTicks(10);
        context.getInput().holdMouseFor(LEFT, 2);
        check(swing() > 0, "kein Schwung beim Schlag in die Luft");
        context.waitTicks(20);
        check(swing() == 0, "der Schwung hört nicht auf");
        command("summon armor_stand 0.5 " + Y + " 2.5");
        context.waitTicks(10);
        context.getInput().holdMouseFor(LEFT, 2);
        check(swing() > 0, "kein Schwung beim Schlag auf eine Figur");
    }

    private void placing() {
        reset("survival", 60);
        hold("stone", "air");
        context.getInput().holdMouseFor(RIGHT, 2);
        check(swing() > 0, "kein Schwung beim Platzieren");
    }

    // ---------------------------------------------------------------- Rest

    private void defaults() {
        check(!Settings.miningAnimation && Settings.handSize == 0.5F && Settings.cracks, "falsche Standardwerte");
        try {
            String file = Files.readString(FabricLoader.getInstance().getConfigDir().resolve("nohand.properties"));
            check(file.contains("abbau-animation=aus") && file.contains("handgroesse=0.5"), "Einstellungen: " + file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void cracks() {
        command("setblock 0 " + (Y + 1) + " 3 white_concrete");
        context.waitTicks(20);
        // Von den Prüfungen davor kann noch ein Riss übrig sein.
        crack(-1);
        BufferedImage whole = picture("risse_ohne");
        crack(7);
        Box on = difference(whole, picture("risse_an"), WIDTH / 2 - 60, WIDTH / 2 + 60, HEIGHT);
        crack(-1);
        settings(false, 0.5F, false);
        crack(7);
        Box off = difference(whole, picture("risse_aus"), WIDTH / 2 - 60, WIDTH / 2 + 60, HEIGHT);
        log("Risse: an " + on + ", aus " + off);
        check(on.right > on.left, "keine Risse zu sehen");
        check(off.right < off.left, "trotz der Einstellung sind Risse zu sehen");
    }

    private void crack(int stage) {
        context.runOnClient(mc -> mc.level.destroyBlockProgress(mc.player.getId(), TARGET, stage));
        context.waitTicks(2);
    }

    /** Zwei Bilder vom selben Moment beim Abbauen, einmal ohne und einmal mit der Mod. */
    private void pictures() {
        for (boolean mod : new boolean[] {false, true}) {
            reset("survival", 5);
            command("fill -8 " + Y + " 4 8 " + (Y + 7) + " 4 stone");
            command("setblock 0 " + (Y + 1) + " 4 iron_ore");
            command("setblock 1 " + (Y + 1) + " 4 iron_ore");
            command("setblock -2 " + (Y + 2) + " 4 coal_ore");
            command("setblock -2 " + (Y + 1) + " 4 coal_ore");
            command("setblock 3 " + Y + " 4 diamond_ore");
            hold("iron_pickaxe", "air");
            settings(!mod, mod ? 0.5F : 1, true);
            context.getInput().holdMouse(LEFT);
            context.waitTicks(7);
            if (!mod) {
                context.waitFor(mc -> mc.player.getAttackAnim(1) > 0.2F && mc.player.getAttackAnim(1) < 0.6F, 40);
            }
            picture(mod ? "vergleich_mit_mod" : "vergleich_ohne_mod");
            context.getInput().releaseMouse(LEFT);
        }
    }
}
