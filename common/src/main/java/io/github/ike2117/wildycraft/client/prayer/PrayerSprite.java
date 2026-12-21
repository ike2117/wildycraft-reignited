package io.github.ike2117.wildycraft.client.prayer;

//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/**
 * A Prayer GUI sprite: its id (a GUI atlas sprite from 1.21; the PNG's texture path on 1.20.1, which has no GUI
 * atlas), its size in pixels, and the nine-slice border its .mcmeta declares (0 when it stretches).
 */
//? if >=26.1 {
public record PrayerSprite(Identifier id, int width, int height, int border) {
//?} else {
/*public record PrayerSprite(ResourceLocation id, int width, int height, int border) {
*///?}
}
