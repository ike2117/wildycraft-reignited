package io.github.ike2117.wildycraft.world;

import java.util.List;
import java.util.stream.Stream;

/**
 * A footpath with its branches, on its own in the land: no other one is joined to it.
 *
 * @param rank     of two that come close to each other, the one with the lower number goes on and the other ends
 * @param anchor   the position on the main line from which it was planned both ways, and which stays whatever is cut off
 * @param main     the path itself. Of the ways from Lumbridge Castle this is one to the west
 * @param branches the ways off it
 * @param lines    all of these lines, the main one first
 */
record Footpath(long rank, double anchor, FootpathLine main, List<Branch> branches, List<FootpathLine> lines) {
    /** A way off the main line at a position on that or, with {@code isApart}, one that begins elsewhere: at the far bank of Lumbridge. */
    record Branch(FootpathLine line, double position, boolean isApart) {
    }

    static Footpath of(long rank, double anchor, FootpathLine main, List<Branch> branches) {
        return new Footpath(rank, anchor, main, List.copyOf(branches), Stream.concat(Stream.of(main), branches.stream().map(Branch::line)).toList());
    }
}
