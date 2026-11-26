# SPDX-License-Identifier: GPL-3.0-only
.class public final Ldev/niranjan/reelblocker/prototype/ReeliefBridge457;
.super Ljava/lang/Object;

.method public static selectFeed(LX/03cv;)LX/03cv;
    .locals 1
    invoke-static {}, Ldev/niranjan/reelblocker/prototype/ReeliefPreferences;->followingOnly()Z
    move-result v0
    if-eqz v0, :native
    sget-object p0, LX/03cv;->A0E:LX/03cv;
    :native
    return-object p0
.end method
