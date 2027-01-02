package com.westerosblocks.data;

import com.google.gson.annotations.SerializedName;

/**
 * Represents options-specific properties for blocks.
 * Uses a structured object format that supports typed properties.
 *
 * Example JSON:
 * <pre>
 * {"options": {"unconnect": false, "noUvlock": true}}
 * {"options": {"barsModel": true, "legacyModel": true}}
 * </pre>
 */
public class OptionsProperties {

    public OptionsProperties() {}

    public OptionsProperties(OptionsProperties other) {
        if (other == null) return;
        this.unconnect = other.unconnect;
        this.connectstate = other.connectstate;
        this.noUvlock = other.noUvlock;
        this.barsModel = other.barsModel;
        this.legacyModel = other.legacyModel;
        this.noDecay = other.noDecay;
        this.betterFoliage = other.betterFoliage;
        this.overlay = other.overlay;
        this.allowUnsupported = other.allowUnsupported;
        this.mountedSlabDefault = other.mountedSlabDefault;
        this.noParticle = other.noParticle;
        this.locked = other.locked;
        this.alwaysOn = other.alwaysOn;
        this.noInWeb = other.noInWeb;
        this.hangingLayer = other.hangingLayer;
        this.noClimb = other.noClimb;
        this.toggleOnUse = other.toggleOnUse;
        this.layerSensitive = other.layerSensitive;
        this.softLayer = other.softLayer;
        this.trapdoor = other.trapdoor;
        this.symmetrical = other.symmetrical;
        this.allowHalfBreak = other.allowHalfBreak;
        this.hasClimb = other.hasClimb;
        this.hasDown = other.hasDown;
        this.wallSize = other.wallSize;
        this.wallModel = other.wallModel;
        this.bedType = other.bedType;
        this.rotateRandom = other.rotateRandom;
    }

    // Stair/Wall/Fence/Pane connection properties
    @SerializedName("unconnect")
    private Boolean unconnect;

    @SerializedName("connectstate")
    private Boolean connectstate;

    @SerializedName("noUvlock")
    private Boolean noUvlock;

    // Pane model properties
    @SerializedName("barsModel")
    private Boolean barsModel;

    @SerializedName("legacyModel")
    private Boolean legacyModel;

    // Leaves properties
    @SerializedName("noDecay")
    private Boolean noDecay;

    @SerializedName("betterFoliage")
    private Boolean betterFoliage;

    @SerializedName("overlay")
    private Boolean overlay;

    // Torch/Ladder properties
    @SerializedName("allowUnsupported")
    private Boolean allowUnsupported;

    // Mounted slab properties: which HALF a freshly-loaded/default block uses ("top" or "bottom")
    @SerializedName("mountedSlabDefault")
    private String mountedSlabDefault;

    @SerializedName("noParticle")
    private Boolean noParticle;

    // Door/Gate properties
    @SerializedName("locked")
    private Boolean locked;

    // Furnace properties
    @SerializedName("alwaysOn")
    private Boolean alwaysOn;

    // Web properties
    @SerializedName("noInWeb")
    private Boolean noInWeb;

    @SerializedName("hangingLayer")
    private Boolean hangingLayer;

    // Vines properties
    @SerializedName("noClimb")
    private Boolean noClimb;

    // Common properties
    @SerializedName("toggleOnUse")
    private Boolean toggleOnUse;

    @SerializedName("layerSensitive")
    private Boolean layerSensitive;

    // Layer block: plants/snow placed on top sink into the layer (soft surface)
    @SerializedName("softLayer")
    private Boolean softLayer;

    // Flat cuboid that is placed, opened and closed like a trapdoor (adds the "half" and "open" properties)
    @SerializedName("trapdoor")
    private Boolean trapdoor;

    @SerializedName("symmetrical")
    private Boolean symmetrical;

    // Stack block properties (cuboid-nsew-stack)
    @SerializedName("allowHalfBreak")
    private Boolean allowHalfBreak;

    // Vines properties (additional)
    @SerializedName("hasClimb")
    private Boolean hasClimb;

    @SerializedName("hasDown")
    private Boolean hasDown;

    // Wall properties
    @SerializedName("wallSize")
    private String wallSize;

    @SerializedName("wallModel")
    private String wallModel;

    // Bed properties
    @SerializedName("bedType")
    private String bedType;

    // Render properties
    @SerializedName("rotateRandom")
    private Boolean rotateRandom;

    // Getters
    public Boolean getUnconnect() {
        return unconnect;
    }

    public Boolean getConnectstate() {
        return connectstate;
    }

    public Boolean getNoUvlock() {
        return noUvlock;
    }

    public Boolean getBarsModel() {
        return barsModel;
    }

    public Boolean getLegacyModel() {
        return legacyModel;
    }

    public Boolean getNoDecay() {
        return noDecay;
    }

    public Boolean getBetterFoliage() {
        return betterFoliage;
    }

    public Boolean getOverlay() {
        return overlay;
    }

    public Boolean getAllowUnsupported() {
        return allowUnsupported;
    }

    public String getMountedSlabDefault() {
        return mountedSlabDefault;
    }

    public Boolean getNoParticle() {
        return noParticle;
    }

    public Boolean getLocked() {
        return locked;
    }

    public Boolean getAlwaysOn() {
        return alwaysOn;
    }

    public Boolean getNoInWeb() {
        return noInWeb;
    }

    public Boolean getHangingLayer() {
        return hangingLayer;
    }

    public Boolean getNoClimb() {
        return noClimb;
    }

    public Boolean getToggleOnUse() {
        return toggleOnUse;
    }

    public Boolean getLayerSensitive() {
        return layerSensitive;
    }

    public Boolean getSoftLayer() {
        return softLayer;
    }

    public Boolean getTrapdoor() {
        return trapdoor;
    }

    public Boolean getSymmetrical() {
        return symmetrical;
    }

    public Boolean getAllowHalfBreak() {
        return allowHalfBreak;
    }

    public Boolean getHasClimb() {
        return hasClimb;
    }

    public Boolean getHasDown() {
        return hasDown;
    }

    public String getWallSize() {
        return wallSize;
    }

    public String getWallModel() {
        return wallModel;
    }

    public String getBedType() {
        return bedType;
    }

    public Boolean getRotateRandom() {
        return rotateRandom;
    }

    // Setters (needed for deserializer and BlockSetExpander)
    public void setUnconnect(Boolean unconnect) {
        this.unconnect = unconnect;
    }

    public void setConnectstate(Boolean connectstate) {
        this.connectstate = connectstate;
    }

    public void setNoUvlock(Boolean noUvlock) {
        this.noUvlock = noUvlock;
    }

    public void setBarsModel(Boolean barsModel) {
        this.barsModel = barsModel;
    }

    public void setLegacyModel(Boolean legacyModel) {
        this.legacyModel = legacyModel;
    }

    public void setNoDecay(Boolean noDecay) {
        this.noDecay = noDecay;
    }

    public void setBetterFoliage(Boolean betterFoliage) {
        this.betterFoliage = betterFoliage;
    }

    public void setOverlay(Boolean overlay) {
        this.overlay = overlay;
    }

    public void setAllowUnsupported(Boolean allowUnsupported) {
        this.allowUnsupported = allowUnsupported;
    }

    public void setMountedSlabDefault(String mountedSlabDefault) {
        this.mountedSlabDefault = mountedSlabDefault;
    }

    public void setNoParticle(Boolean noParticle) {
        this.noParticle = noParticle;
    }

    public void setLocked(Boolean locked) {
        this.locked = locked;
    }

    public void setAlwaysOn(Boolean alwaysOn) {
        this.alwaysOn = alwaysOn;
    }

    public void setNoInWeb(Boolean noInWeb) {
        this.noInWeb = noInWeb;
    }

    public void setHangingLayer(Boolean hangingLayer) {
        this.hangingLayer = hangingLayer;
    }

    public void setNoClimb(Boolean noClimb) {
        this.noClimb = noClimb;
    }

    public void setToggleOnUse(Boolean toggleOnUse) {
        this.toggleOnUse = toggleOnUse;
    }

    public void setLayerSensitive(Boolean layerSensitive) {
        this.layerSensitive = layerSensitive;
    }

    public void setSoftLayer(Boolean softLayer) {
        this.softLayer = softLayer;
    }

    public void setTrapdoor(Boolean trapdoor) {
        this.trapdoor = trapdoor;
    }

    public void setSymmetrical(Boolean symmetrical) {
        this.symmetrical = symmetrical;
    }

    public void setAllowHalfBreak(Boolean allowHalfBreak) {
        this.allowHalfBreak = allowHalfBreak;
    }

    public void setHasClimb(Boolean hasClimb) {
        this.hasClimb = hasClimb;
    }

    public void setHasDown(Boolean hasDown) {
        this.hasDown = hasDown;
    }

    public void setWallSize(String wallSize) {
        this.wallSize = wallSize;
    }

    public void setWallModel(String wallModel) {
        this.wallModel = wallModel;
    }

    public void setBedType(String bedType) {
        this.bedType = bedType;
    }

    public void setRotateRandom(Boolean rotateRandom) {
        this.rotateRandom = rotateRandom;
    }
}
