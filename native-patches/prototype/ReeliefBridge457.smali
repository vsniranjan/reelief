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

# Stop the gesture before either peek controller schedules its long-press timer.
# Photo and carousel previews keep their native behavior; the five-minute pause
# uses the same policy as the regular reel launch guards.
.method public static blockReelPeek(Lcom/instagram/common/session/UserSession;Ljava/lang/String;)Z
    .locals 2
    invoke-static {}, Ldev/niranjan/reelblocker/prototype/ReeliefPreferences;->limitReels()Z
    move-result v0
    if-eqz v0, :allow
    if-eqz p1, :allow
    invoke-static {p0}, Lcom/instagram/feed/media/MediaCache;->A01(Lcom/instagram/common/session/UserSession;)Lcom/instagram/feed/media/MediaCache;
    move-result-object v0
    invoke-virtual {v0, p1}, Lcom/instagram/feed/media/MediaCache;->A07(Ljava/lang/String;)Lcom/instagram/feed/media/Media;
    move-result-object v0
    if-eqz v0, :allow
    invoke-virtual {v0}, Lcom/instagram/feed/media/Media;->A7r()Ljava/lang/String;
    move-result-object v0
    const-string v1, "clips"
    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
    move-result v0
    return v0
    :allow
    const/4 v0, 0x0
    return v0
.end method
