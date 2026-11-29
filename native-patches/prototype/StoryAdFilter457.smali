# SPDX-License-Identifier: GPL-3.0-only
.class public final Ldev/niranjan/reelblocker/prototype/StoryAdFilter457;
.super Ljava/lang/Object;

# EiT is the native ADS_REEL type check, separate from NETEGO_REEL.
.method public static shouldHide(LX/04ot;)Z
    .locals 1
    invoke-static {}, Ldev/niranjan/reelblocker/prototype/ReeliefPreferences;->hideStoryAds()Z
    move-result v0
    if-eqz v0, :keep
    if-eqz p0, :keep
    invoke-virtual {p0}, LX/04ot;->EiT()Z
    move-result v0
    return v0

    :keep
    const/4 v0, 0x0
    return v0
.end method
