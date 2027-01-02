package com.westerosblocks.definition;

/**
 * The {@code options} object of a definition. Each block type reads only some of these.
 * A {@code null} field means the definition did not set it, which for {@code unconnect}
 * differs from {@code false}.
 */
public final class BlockOptions {
    Boolean unconnect;
    Boolean connectstate;
    Boolean noUvlock;
    Boolean barsModel;
    Boolean legacyModel;
    Boolean noDecay;
    Boolean betterFoliage;
    Boolean overlay;
    Boolean allowUnsupported;
    String mountedSlabDefault;
    Boolean noParticle;
    Boolean locked;
    Boolean alwaysOn;
    Boolean noInWeb;
    Boolean hangingLayer;
    Boolean noClimb;
    Boolean toggleOnUse;
    Boolean layerSensitive;
    Boolean softLayer;
    Boolean trapdoor;
    Boolean symmetrical;
    Boolean allowHalfBreak;
    Boolean hasClimb;
    Boolean hasDown;
    String wallSize;
    String wallModel;
    String bedType;
    Boolean rotateRandom;

    BlockOptions() {
    }

    /** A copy of {@code other}, or empty options when it is {@code null}. */
    BlockOptions(BlockOptions other) {
        if (other == null) {
            return;
        }
        unconnect = other.unconnect;
        connectstate = other.connectstate;
        noUvlock = other.noUvlock;
        barsModel = other.barsModel;
        legacyModel = other.legacyModel;
        noDecay = other.noDecay;
        betterFoliage = other.betterFoliage;
        overlay = other.overlay;
        allowUnsupported = other.allowUnsupported;
        mountedSlabDefault = other.mountedSlabDefault;
        noParticle = other.noParticle;
        locked = other.locked;
        alwaysOn = other.alwaysOn;
        noInWeb = other.noInWeb;
        hangingLayer = other.hangingLayer;
        noClimb = other.noClimb;
        toggleOnUse = other.toggleOnUse;
        layerSensitive = other.layerSensitive;
        softLayer = other.softLayer;
        trapdoor = other.trapdoor;
        symmetrical = other.symmetrical;
        allowHalfBreak = other.allowHalfBreak;
        hasClimb = other.hasClimb;
        hasDown = other.hasDown;
        wallSize = other.wallSize;
        wallModel = other.wallModel;
        bedType = other.bedType;
        rotateRandom = other.rotateRandom;
    }

    private static boolean on(Boolean value) {
        return Boolean.TRUE.equals(value);
    }

    /** Whether the block has the {@code unconnect} property at all. */
    public boolean hasUnconnect() { return unconnect != null; }
    /** The default value of the {@code unconnect} property. */
    public boolean unconnectDefault() { return on(unconnect); }
    public boolean connectstate() { return on(connectstate); }
    public boolean noUvlock() { return on(noUvlock); }
    public boolean barsModel() { return on(barsModel); }
    public boolean legacyModel() { return on(legacyModel); }
    public boolean noDecay() { return on(noDecay); }
    public boolean betterFoliage() { return on(betterFoliage); }
    public boolean overlay() { return on(overlay); }
    public boolean allowUnsupported() { return on(allowUnsupported); }
    public boolean mountedSlabDefaultTop() { return "top".equalsIgnoreCase(mountedSlabDefault); }
    public boolean noParticle() { return on(noParticle); }
    public boolean locked() { return on(locked); }
    public boolean alwaysOn() { return on(alwaysOn); }
    public boolean noInWeb() { return on(noInWeb); }
    public boolean hangingLayer() { return on(hangingLayer); }
    public boolean noClimb() { return on(noClimb); }
    public boolean toggleOnUse() { return on(toggleOnUse); }
    public boolean layerSensitive() { return on(layerSensitive); }
    public boolean softLayer() { return on(softLayer); }
    public boolean trapdoor() { return on(trapdoor); }
    public boolean symmetrical() { return on(symmetrical); }
    public boolean allowHalfBreak() { return on(allowHalfBreak); }
    public boolean hasClimb() { return on(hasClimb); }
    public boolean hasDown() { return on(hasDown); }
    public String wallSize() { return wallSize != null ? wallSize : "normal"; }
    public String wallModel() { return wallModel != null ? wallModel : "normal"; }
    public String bedType() { return bedType; }
    public boolean rotateRandom() { return on(rotateRandom); }
}
