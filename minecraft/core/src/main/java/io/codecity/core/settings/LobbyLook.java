package io.codecity.core.settings;

/**
 * How the lobby is laid out, in blocks.
 *
 * @param street how wide its street is
 * @param first how far down the street the first gates are
 * @param apart from the middle of one gate to the next on the same side
 * @param deep how long the way behind each gate is
 * @param least how wide the narrowest gate is
 * @param doorHigh how high the way through is under a gate that is open at the top
 * @param frame the block around the way back to the lobby
 */
public record LobbyLook(
    int street, int first, int apart, int deep, int least, int doorHigh, String frame) {}
