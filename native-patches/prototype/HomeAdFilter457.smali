# SPDX-License-Identifier: GPL-3.0-only
.class public final Ldev/niranjan/reelblocker/prototype/HomeAdFilter457;
.super Ljava/lang/Object;

# The Home feed parser already skips null items. Classify the completed item
# using the fields populated by Instagram's own feed-unit deserializer.
.method public static keepOrganic(LX/02AP;)LX/02AP;
    .locals 1
    invoke-static {}, Ldev/niranjan/reelblocker/prototype/ReeliefPreferences;->hideAds()Z
    move-result v0
    if-eqz v0, :keep
    if-eqz p0, :keep

    # ad4ad, intent_aware_ad_pivot, stand_alone_multi_ad_pivot.
    iget-object v0, p0, LX/02AP;->A13:Lcom/instagram/model/reels/netego/Ad4adDictImpl;
    if-nez v0, :drop
    iget-object v0, p0, LX/02AP;->A0p:LX/0OgQ;
    if-nez v0, :drop
    iget-object v0, p0, LX/02AP;->A10:Lcom/instagram/feed/media/Media;
    if-nez v0, :drop

    # media_or_ad wraps both organic posts and injected sponsored posts.
    iget-object v0, p0, LX/02AP;->A0y:Lcom/instagram/feed/media/Media;
    if-eqz v0, :keep
    invoke-virtual {v0}, Lcom/instagram/feed/media/Media;->A38()LX/05vO;
    move-result-object v0
    if-nez v0, :drop

    :keep
    return-object p0

    :drop
    const/4 v0, 0x0
    return-object v0
.end method
